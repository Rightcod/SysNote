package com.sysnote.utility.domain.usecase

import com.sysnote.utility.data.settings.AnimationScaleRepository
import com.sysnote.utility.data.settings.SettingsPlatformRepository
import com.sysnote.utility.domain.model.AppearanceSetting
import com.sysnote.utility.domain.model.PlatformSetting

class ObserveAnimationScaleUseCase(private val repository: AnimationScaleRepository) {
    operator fun invoke() = repository.scale
}

class LoadSettingsPlatformUseCase(private val repository: SettingsPlatformRepository) {
    operator fun invoke() = repository.load()
}

class UpdateAppearanceUseCase(private val repository: SettingsPlatformRepository) {
    suspend operator fun invoke(setting: AppearanceSetting) = repository.updateAppearance(setting)
}

class UpdatePlatformSettingUseCase(private val repository: SettingsPlatformRepository) {
    suspend operator fun invoke(setting: PlatformSetting) = repository.updatePlatform(setting)
}

class GetPlatformFeatureStatusUseCase(private val repository: SettingsPlatformRepository) {
    suspend operator fun invoke() = repository.getFeatureStatus()
}

class IsSoftRebootPreferredUseCase(private val repository: SettingsPlatformRepository) {
    operator fun invoke() = repository.isSoftRebootPreferred()
}
