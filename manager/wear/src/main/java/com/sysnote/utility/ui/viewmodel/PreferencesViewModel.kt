package com.sysnote.utility.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.sysnote.utility.domain.GetPreferencesUseCase
import com.sysnote.utility.domain.Preference
import com.sysnote.utility.domain.UpdatePreferenceUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * @author Hanhan_awa
 * @date 2026/10/1.
 */

class PreferencesViewModel(
    getPreferences: GetPreferencesUseCase,
    private val updatePreference: UpdatePreferenceUseCase,
) : ViewModel() {
    private val mutableState = MutableStateFlow(getPreferences())
    val state = mutableState.asStateFlow()

    fun set(preference: Preference, value: String) {
        mutableState.value = updatePreference(preference, value)
    }

    fun set(preference: Preference, enabled: Boolean) = set(preference, enabled.toString())
}
