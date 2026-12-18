package com.sysnote.utility.di

import com.sysnote.utility.data.companion.BridgeIntents
import com.sysnote.utility.data.companion.MobileBridgeIntents
import com.sysnote.utility.data.settings.CardAppearanceSettings
import com.sysnote.utility.data.settings.MobileCardAppearanceSettings
import com.sysnote.utility.data.theme.MonetCompatColorSource
import com.sysnote.utility.data.theme.ThemeRepository
import com.sysnote.utility.domain.model.ManagerDevice
import com.sysnote.utility.ui.activity.util.ThemeUtils
import com.sysnote.utility.ui.theme.BackgroundManager
import com.sysnote.utility.ui.theme.CardConfig
import com.sysnote.utility.ui.theme.SharedThemeConfig
import com.sysnote.utility.ui.theme.ThemeConfig
import com.sysnote.utility.ui.util.Shortcut
import com.sysnote.utility.ui.viewmodel.CompanionBridgeViewModel
import com.sysnote.utility.ui.viewmodel.ScriptRunViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module

private val platformCoreModule = module {
    single { ManagerDevice.MOBILE }
    singleOf(::MobileBridgeIntents) bind BridgeIntents::class
}

private val platformRepositoryModule = module {
    singleOf(::MonetCompatColorSource)
    single { ThemeRepository(get(), get<MonetCompatColorSource>()::seedColor) }
    single { ThemeConfig(get<ThemeRepository>().defaultSeedColor) } bind SharedThemeConfig::class
    singleOf(::CardConfig)
    singleOf(::BackgroundManager)
    singleOf(::MobileCardAppearanceSettings) bind CardAppearanceSettings::class
    singleOf(::ThemeUtils)
    singleOf(::Shortcut)
}

private val platformViewModelModule = module {
    viewModelOf(::CompanionBridgeViewModel)
    viewModel { parameters -> ScriptRunViewModel(parameters[0], get(), get(), get(), get(), get()) }
}

val platformModules = listOf(platformCoreModule, platformRepositoryModule, platformViewModelModule)
