package com.sysnote.utility.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sysnote.utility.domain.model.ModuleReadme
import com.sysnote.utility.domain.usecase.GetModuleUpdateChangelogUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ModuleChangelogUiState(
    val loading: Boolean = false,
    val document: ModuleReadme? = null,
    val error: String? = null,
)

class ModuleChangelogViewModel(
    private val url: String,
    private val configuredSource: String,
    private val getChangelog: GetModuleUpdateChangelogUseCase,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ModuleChangelogUiState())
    val state = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        if (url.isBlank() || mutableState.value.loading) return
        mutableState.value = ModuleChangelogUiState(loading = true)
        viewModelScope.launch {
            mutableState.value = getChangelog(url, configuredSource).fold(
                onSuccess = { ModuleChangelogUiState(document = it) },
                onFailure = { ModuleChangelogUiState(error = it.message.orEmpty()) },
            )
        }
    }
}
