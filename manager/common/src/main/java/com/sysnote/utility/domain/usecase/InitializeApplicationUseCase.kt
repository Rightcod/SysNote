package com.sysnote.utility.domain.usecase

import com.sysnote.utility.data.AppSettingsRepository
import com.sysnote.utility.data.companion.CompanionBridgeRepository
import com.sysnote.utility.data.startup.ApplicationInitializationRepository
import com.sysnote.utility.data.startup.StartupRepository

class InitializeApplicationUseCase(
    private val settingsRepository: AppSettingsRepository,
    private val startupRepository: StartupRepository,
    private val initializationRepository: ApplicationInitializationRepository,
    private val companionBridgeRepository: CompanionBridgeRepository,
) {
    suspend operator fun invoke() {
        runCatching {
            settingsRepository.preload()
            // Register the bridge before the first Activity resumes, then load its saved peer.
            companionBridgeRepository.refresh()
            initializationRepository.initialize()
        }.onSuccess {
            startupRepository.markReady()
        }.onFailure { error ->
            startupRepository.markFailed(error)
        }
    }
}
