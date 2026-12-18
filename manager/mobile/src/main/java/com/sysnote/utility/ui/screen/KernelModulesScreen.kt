package com.sysnote.utility.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Block
import androidx.compose.material.icons.twotone.Delete
import androidx.compose.material.icons.twotone.Memory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sysnote.utility.R
import com.sysnote.utility.data.tools.KernelModuleEntry
import com.sysnote.utility.data.tools.KernelModulesSnapshot
import com.sysnote.utility.data.tools.SystemToolsRepository
import com.sysnote.utility.ui.component.ConfirmResult
import com.sysnote.utility.ui.component.SearchAppBar
import com.sysnote.utility.ui.component.SearchBar
import com.sysnote.utility.ui.component.SwipeableSnackbarHost
import com.sysnote.utility.ui.component.rememberCollapsedTopAppBarState
import com.sysnote.utility.ui.component.rememberConfirmDialog
import com.sysnote.utility.ui.component.rememberLoadingDialog
import com.sysnote.utility.ui.component.rememberSearchAppBarScrollBehavior
import com.sysnote.utility.ui.component.rememberSearchBarState
import com.sysnote.utility.ui.component.settings.SettingsBaseWidget
import com.sysnote.utility.ui.component.settings.lazySegmentColumn
import com.sysnote.utility.ui.navigation.LocalNavigator
import com.sysnote.utility.ui.theme.ScreenEdgePadding
import com.sysnote.utility.ui.theme.blurSource
import com.sysnote.utility.ui.util.LocalSnackbarHost
import com.sysnote.utility.ui.util.adaptiveScaffoldWindowInsets
import com.sysnote.utility.ui.util.showReplacingSnackbar
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private enum class KernelModuleFilter {
    ALL,
    LOADED,
    BLACKLISTED,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KernelModulesScreen() {
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val snackBarHost = LocalSnackbarHost.current
    val confirmDialog = rememberConfirmDialog()
    val loadingDialog = rememberLoadingDialog()
    val toolsRepository = koinInject<SystemToolsRepository>()

    val scrollBehavior = rememberSearchAppBarScrollBehavior(
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberCollapsedTopAppBarState()),
    )
    val pullToRefreshState = rememberPullToRefreshState()

    var snapshot by remember { mutableStateOf<KernelModulesSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(KernelModuleFilter.ALL) }
    var selectedModule by remember { mutableStateOf<KernelModuleEntry?>(null) }

    val operationFailed = stringResource(R.string.operation_failed)
    val confirmText = stringResource(R.string.confirm)
    val cancelText = stringResource(R.string.cancel)
    val unloadConfirmMsg = stringResource(R.string.kernel_module_unload_message)
    val unloadTitleFmt = stringResource(R.string.kernel_module_unload_title, "%s")
    val unloadSuccessFmt = stringResource(R.string.kernel_module_unload_success, "%s")

    suspend fun reload() {
        toolsRepository.loadKernelModules()
            .onSuccess { snapshot = it }
            .onFailure { err ->
                snackBarHost.showReplacingSnackbar("$operationFailed: ${err.message}")
            }
        isLoading = false
    }

    LaunchedEffect(Unit) {
        reload()
    }

    selectedModule?.let { entry ->
        AlertDialog(
            onDismissRequest = { selectedModule = null },
            title = { Text(entry.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(
                            R.string.kernel_module_state_line,
                            entry.state.ifBlank { "Unknown" },
                        ),
                    )
                    if (entry.isLoaded) {
                        Text(
                            text = stringResource(
                                R.string.kernel_module_size_refs_line,
                                entry.sizeBytes / 1024,
                                entry.refCount,
                            ),
                        )
                    }
                    if (entry.usedBy.isNotEmpty()) {
                        Text(
                            text = stringResource(
                                R.string.kernel_module_deps_line,
                                entry.usedBy.joinToString(", "),
                            ),
                        )
                    }
                    entry.sourceHint?.let { hint ->
                        Text(
                            text = stringResource(R.string.kernel_module_source_line, hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedModule = null }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                if (entry.isLoaded && entry.refCount == 0) {
                    TextButton(
                        onClick = {
                            selectedModule = null
                            scope.launch {
                                val confirmed = confirmDialog.awaitConfirm(
                                    title = unloadTitleFmt.format(entry.name),
                                    content = unloadConfirmMsg,
                                    confirm = confirmText,
                                    dismiss = cancelText,
                                )
                                if (confirmed != ConfirmResult.Confirmed) return@launch
                                val res = loadingDialog.withLoading {
                                    toolsRepository.unloadKernelModule(entry.name)
                                }
                                res.onSuccess {
                                    snackBarHost.showReplacingSnackbar(
                                        unloadSuccessFmt.format(entry.name),
                                    )
                                    reload()
                                }.onFailure { err ->
                                    snackBarHost.showReplacingSnackbar("$operationFailed: ${err.message}")
                                }
                            }
                        },
                    ) {
                        Text(stringResource(R.string.kernel_module_unload_action))
                    }
                }
            },
        )
    }

    val searchPlaceholder = stringResource(R.string.kernel_modules_search)
    val searchBarState = rememberSearchBarState(
        searchText = search,
        onSearchTextChange = { search = it },
        scrollBehavior = scrollBehavior,
    )

    val filteredEntries = remember(snapshot, search, filter) {
        val list = snapshot?.entries.orEmpty()
        list.filter { item ->
            val matchesFilter = when (filter) {
                KernelModuleFilter.ALL -> true
                KernelModuleFilter.LOADED -> item.isLoaded
                KernelModuleFilter.BLACKLISTED -> item.isBlacklisted
            }
            val matchesSearch = search.isBlank() ||
                item.name.contains(search, ignoreCase = true) ||
                item.sourceHint?.contains(search, ignoreCase = true) == true
            matchesFilter && matchesSearch
        }
    }

    Scaffold(
        contentWindowInsets = adaptiveScaffoldWindowInsets(),
        topBar = {
            Column {
                SearchAppBar(
                    title = stringResource(R.string.kernel_modules_title),
                    onBackClick = { navigator.pop() },
                    state = searchBarState,
                    searchBarPlaceholder = searchPlaceholder,
                )
                SearchBar(state = searchBarState, placeholder = searchPlaceholder)
            }
        },
        snackbarHost = { SwipeableSnackbarHost(hostState = snackBarHost) },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blurSource(),
        ) {
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator()
                }
            } else {
                PullToRefreshBox(
                    state = pullToRefreshState,
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        scope.launch {
                            isRefreshing = true
                            try {
                                reload()
                            } finally {
                                isRefreshing = false
                            }
                        }
                    },
                    indicator = {
                        PullToRefreshDefaults.LoadingIndicator(
                            state = pullToRefreshState,
                            isRefreshing = isRefreshing,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset { IntOffset(0, paddingValues.calculateTopPadding().roundToPx()) },
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        contentPadding = PaddingValues(
                            top = paddingValues.calculateTopPadding() + 5.dp,
                            start = 0.dp,
                            end = 0.dp,
                            bottom = paddingValues.calculateBottomPadding() + 16.dp,
                        ),
                    ) {
                        item {
                            val totalLoaded = snapshot?.loadedCount ?: 0
                            val totalBlocked = snapshot?.blacklistedCount ?: 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ScreenEdgePadding, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = filter == KernelModuleFilter.ALL,
                                    onClick = { filter = KernelModuleFilter.ALL },
                                    label = { Text(stringResource(R.string.kernel_modules_filter_all, totalLoaded + totalBlocked)) },
                                )
                                FilterChip(
                                    selected = filter == KernelModuleFilter.LOADED,
                                    onClick = { filter = KernelModuleFilter.LOADED },
                                    label = { Text(stringResource(R.string.kernel_modules_filter_loaded, totalLoaded)) },
                                )
                                FilterChip(
                                    selected = filter == KernelModuleFilter.BLACKLISTED,
                                    onClick = { filter = KernelModuleFilter.BLACKLISTED },
                                    label = { Text(stringResource(R.string.kernel_modules_filter_blocked, totalBlocked)) },
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        if (filteredEntries.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.kernel_modules_empty),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            lazySegmentColumn(
                                items = filteredEntries,
                                key = { _, item -> item.name },
                            ) { _, entry ->
                                val summary = if (entry.isLoaded) {
                                    val kb = entry.sizeBytes / 1024
                                    val deps = if (entry.usedBy.isEmpty()) "-" else entry.usedBy.joinToString(", ")
                                    stringResource(
                                        R.string.kernel_module_item_summary,
                                        kb,
                                        entry.refCount,
                                        deps,
                                    )
                                } else {
                                    stringResource(
                                        R.string.kernel_module_blocked_summary,
                                        entry.sourceHint.orEmpty(),
                                    )
                                }
                                SettingsBaseWidget(
                                    icon = if (entry.isBlacklisted) Icons.TwoTone.Block else Icons.TwoTone.Memory,
                                    title = entry.name,
                                    description = summary,
                                    isError = entry.isBlacklisted && !entry.isLoaded,
                                    foreContent = {
                                        if (entry.isBlacklisted) {
                                            Text(
                                                text = "BLOCKLIST",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.padding(start = 8.dp),
                                            )
                                        }
                                    },
                                    trailingContent = if (entry.isLoaded && entry.refCount == 0) {
                                        {
                                            IconButton(onClick = { selectedModule = entry }) {
                                                Icon(
                                                    imageVector = Icons.TwoTone.Delete,
                                                    contentDescription = stringResource(R.string.kernel_module_unload_action),
                                                )
                                            }
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = { selectedModule = entry },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
