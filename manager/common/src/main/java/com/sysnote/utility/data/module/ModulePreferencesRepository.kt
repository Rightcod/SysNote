package com.sysnote.utility.data.module

import com.sysnote.utility.data.AppSettingsRepository
import com.sysnote.utility.domain.model.ModulePreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ModulePreferencesRepository(
    private val settings: AppSettingsRepository,
) {
    private val mutablePreferences = MutableStateFlow(settings.modules.value)
    val preferences: StateFlow<ModulePreferences> = mutablePreferences.asStateFlow()

    fun reload() {
        mutablePreferences.value = settings.modules.value
    }

    fun setSort(enabledFirst: Boolean, actionFirst: Boolean) {
        mutablePreferences.value = settings.modules.update {
            it.copy(sortEnabledFirst = enabledFirst, sortActionFirst = actionFirst)
        }
    }

    fun setShowMoreInfo(enabled: Boolean) {
        mutablePreferences.value = settings.modules.update { it.copy(showMoreModuleInfo = enabled) }
    }
}
