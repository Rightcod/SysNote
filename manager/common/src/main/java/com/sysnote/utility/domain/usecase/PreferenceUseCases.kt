package com.sysnote.utility.domain.usecase

import com.sysnote.utility.data.AppSettingsRepository
import com.sysnote.utility.domain.model.AppPreferences

class GetAppPreferencesUseCase(private val repository: AppSettingsRepository) {
    operator fun invoke(): AppPreferences = repository.app.value
}

class UpdateAppPreferencesUseCase(private val repository: AppSettingsRepository) {
    operator fun invoke(transform: (AppPreferences) -> AppPreferences): AppPreferences = repository.app.update(transform)
}
