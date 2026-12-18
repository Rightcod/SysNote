package com.sysnote.utility.di

import android.content.Intent
import com.sysnote.utility.data.companion.BridgeIntents
import com.sysnote.utility.data.file.FileRepository
import com.sysnote.utility.data.network.LinkRepository
import com.sysnote.utility.data.settings.PreferencesRepository
import com.sysnote.utility.data.shortcut.ModuleShortcutRepository
import com.sysnote.utility.data.theme.ThemeRepository
import com.sysnote.utility.data.theme.resolveThemePrimaryColor
import com.sysnote.utility.domain.GetPreferencesUseCase
import com.sysnote.utility.domain.GetSearchHistoryUseCase
import com.sysnote.utility.domain.OpenExternalLinkUseCase
import com.sysnote.utility.domain.SaveSearchHistoryUseCase
import com.sysnote.utility.domain.UpdatePreferenceUseCase
import com.sysnote.utility.domain.model.ManagerDevice
import com.sysnote.utility.domain.usecase.FindModuleUpdateSourceUseCase
import com.sysnote.utility.domain.usecase.ResolveInstalledModuleIconUseCase
import com.sysnote.utility.ui.HomeActivity
import com.sysnote.utility.ui.theme.SharedThemeConfig
import com.sysnote.utility.ui.viewmodel.DownloadsViewModel
import com.sysnote.utility.ui.viewmodel.FileViewModel
import com.sysnote.utility.ui.viewmodel.LinkViewModel
import com.sysnote.utility.ui.viewmodel.ModuleChangelogViewModel
import com.sysnote.utility.ui.viewmodel.ModuleDownloadViewModel
import com.sysnote.utility.ui.viewmodel.PreferencesViewModel
import com.sysnote.utility.ui.viewmodel.SearchViewModel
import org.koin.android.ext.koin.androidApplication
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

private val platformCoreModule = module {
    single { ManagerDevice.WEAR }
    single { BridgeIntents { context -> Intent(context, HomeActivity::class.java) } }
}

private val platformRepositoryModule = module {
    single {
        val seedColor = androidApplication().resolveThemePrimaryColor()
        ThemeRepository(get()) { seedColor }
    }
    single { SharedThemeConfig(get<ThemeRepository>().defaultSeedColor) }
    singleOf(::ModuleShortcutRepository)
    singleOf(::FileRepository)
    singleOf(::LinkRepository)
    singleOf(::PreferencesRepository)
}

private val platformUseCaseModule = module {
    factoryOf(::FindModuleUpdateSourceUseCase)
    factoryOf(::OpenExternalLinkUseCase)
    factoryOf(::GetPreferencesUseCase)
    factoryOf(::UpdatePreferenceUseCase)
    factoryOf(::GetSearchHistoryUseCase)
    factoryOf(::SaveSearchHistoryUseCase)
    factoryOf(::ResolveInstalledModuleIconUseCase)
}

private val platformViewModelModule = module {
    viewModelOf(::DownloadsViewModel)
    viewModelOf(::FileViewModel)
    viewModelOf(::LinkViewModel)
    viewModelOf(::PreferencesViewModel)
    viewModelOf(::ModuleDownloadViewModel)
    viewModel { parameters -> SearchViewModel(parameters[0], get(), get()) }
    viewModel { parameters -> ModuleChangelogViewModel(parameters[0], parameters[1], get()) }
}

val platformModules = listOf(platformCoreModule, platformRepositoryModule, platformUseCaseModule, platformViewModelModule)
