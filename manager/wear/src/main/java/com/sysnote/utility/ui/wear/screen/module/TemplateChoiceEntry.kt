package com.sysnote.utility.ui.wear.screen.module

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.sysnote.utility.ui.viewmodel.TemplateUiAction
import com.sysnote.utility.ui.viewmodel.TemplateViewModel
import com.sysnote.utility.ui.wear.Navigator
import com.sysnote.utility.ui.wear.OperationsPage
import com.sysnote.utility.ui.wear.Route
import com.sysnote.utility.ui.wear.component.SearchPage
import com.sysnote.utility.ui.wear.rememberSearchSubmission
import com.sysnote.utility.wear.R as AppR
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinActivityViewModel

class TemplateChoiceLoading(private val scope: CoroutineScope, private val fetch: suspend () -> Unit) {
    var loading by mutableStateOf(true)
        private set
    var refreshing by mutableStateOf(false)
        private set

    suspend fun enter() {
        try {
            fetch()
        } finally {
            loading = false
        }
    }

    fun refresh() {
        if (loading || refreshing) return
        refreshing = true
        scope.launch {
            try {
                fetch()
            } finally {
                refreshing = false
            }
        }
    }
}

@Composable
fun rememberTemplateLoading(route: Route?): TemplateChoiceLoading {
    val viewModel = if (route != null) koinActivityViewModel<TemplateViewModel>() else null
    val scope = rememberCoroutineScope()
    var lastRoute by remember { mutableStateOf<Route?>(null) }
    var state by remember { mutableStateOf(TemplateChoiceLoading(scope) { viewModel?.fetchTemplates() }) }
    if (route != lastRoute) {
        lastRoute = route
        if (route != null) state = TemplateChoiceLoading(scope) { viewModel?.fetchTemplates() }
    }
    LaunchedEffect(route) { if (route != null) state.enter() }
    return state
}

fun Navigator.finishTemplateChoice(result: Route.AppProfileTemplateResults) {
    if (top != result) return
    val parent = Route.AppProfileMode(result.uid, result.packageName)
    if (parent !in backStack) return
    while (top != parent) back()
}

internal fun EntryProviderScope<NavKey>.templateEntries(navigator: Navigator, templateLoading: TemplateChoiceLoading) {
    entry<Route.Templates> {
        val templateViewModel = koinActivityViewModel<TemplateViewModel>()
        val templates by templateViewModel.uiState.collectAsStateWithLifecycle()
        TemplatePage(
            templates.copy(isLoading = templateLoading.loading, isRefreshing = templateLoading.refreshing),
            navigator::back,
            { navigator.open(Route.Operations(OperationsPage.Templates)) },
            { id, readOnly, creation -> navigator.open(Route.TemplateEditor(id, readOnly, creation)) },
            { templateViewModel.dispatch(TemplateUiAction.Delete(it)) },
            onRetry = templateLoading::refresh,
        )
    }
    entry<Route.TemplateSearch> {
        val templateViewModel = koinActivityViewModel<TemplateViewModel>()
        val templates by templateViewModel.uiState.collectAsStateWithLifecycle()
        key(navigator.searchInputVisit) {
            val submission = rememberSearchSubmission(navigator, Route.TemplateSearch)
            SearchPage(stringResource(AppR.string.wear_template_search), "profile-templates", templates.search, navigator::back) {
                submission.submit(Route.TemplateSearchResults, it) { query -> templateViewModel.dispatch(TemplateUiAction.Search(query)) }
            }
        }
    }
    entry<Route.TemplateSearchResults>(clazzContentKey = { it.toString() }) {
        val templateViewModel = koinActivityViewModel<TemplateViewModel>()
        val templates by templateViewModel.uiState.collectAsStateWithLifecycle()
        navigator.ClearSearchOnPop(Route.TemplateSearchResults) { templateViewModel.dispatch(TemplateUiAction.Search("")) }
        TemplatePage(
            templates.copy(isLoading = templateLoading.loading, isRefreshing = templateLoading.refreshing),
            navigator::back,
            null,
            { id, readOnly, creation -> navigator.open(Route.TemplateEditor(id, readOnly, creation)) },
            { templateViewModel.dispatch(TemplateUiAction.Delete(it)) },
            onRetry = templateLoading::refresh,
            searchResults = true,
            onEditSearch = { navigator.open(Route.TemplateSearch) },
        )
    }
}
