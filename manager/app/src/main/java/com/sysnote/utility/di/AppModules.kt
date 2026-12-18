package com.sysnote.utility.di

import coil.ImageLoader
import com.sysnote.utility.BuildConfig
import com.sysnote.utility.data.AppSettingsRepository
import com.sysnote.utility.data.application.ApplicationControlRepository
import com.sysnote.utility.data.application.DynamicManagerRepository
import com.sysnote.utility.data.count.CountRepository
import com.sysnote.utility.data.download.DownloadRepository
import com.sysnote.utility.data.file.ModuleFileRepository
import com.sysnote.utility.data.flash.FlashRepository
import com.sysnote.utility.data.kernel.KernelRepository
import com.sysnote.utility.data.kernel.UmountRepository
import com.sysnote.utility.data.logging.BugreportRepository
import com.sysnote.utility.data.logging.SulogRepository
import com.sysnote.utility.data.module.ModuleActionRepository
import com.sysnote.utility.data.module.ModuleCatalogRepository
import com.sysnote.utility.data.module.ModuleIconRepository
import com.sysnote.utility.data.module.ModulePreferencesRepository
import com.sysnote.utility.data.module.ModuleReleaseRepository
import com.sysnote.utility.data.module.ModuleRepository
import com.sysnote.utility.data.module.RepositorySourceStore
import com.sysnote.utility.data.module.registry.KernelSuRegistryRepository
import com.sysnote.utility.data.network.NetworkRequestRepository
import com.sysnote.utility.data.network.NetworkStatusRepository
import com.sysnote.utility.data.network.WebResourceRepository
import com.sysnote.utility.data.packageinfo.AppIconDataSource
import com.sysnote.utility.data.packageinfo.InstalledPackageCache
import com.sysnote.utility.data.packageinfo.InstalledPackageRepository
import com.sysnote.utility.data.packageinfo.RootServiceRepository
import com.sysnote.utility.data.packageinfo.SuperUserRepository
import com.sysnote.utility.data.profile.ProfileRepository
import com.sysnote.utility.data.profile.ProfileTemplateRepository
import com.sysnote.utility.data.script.ScriptRepository
import com.sysnote.utility.data.settings.LocaleHelper
import com.sysnote.utility.data.settings.LocaleRepository
import com.sysnote.utility.data.settings.SettingsPlatformRepository
import com.sysnote.utility.data.shell.KsuCliRepository
import com.sysnote.utility.data.shell.ShortcutRepository
import com.sysnote.utility.data.startup.ApplicationInitializationRepository
import com.sysnote.utility.data.startup.StartupRepository
import com.sysnote.utility.data.susfs.SuSFSConfigHelper
import com.sysnote.utility.data.susfs.SuSFSRepository
import com.sysnote.utility.data.system.HomeRuntimeRepository
import com.sysnote.utility.data.system.HomeStateRepository
import com.sysnote.utility.data.text.HanziToPinyin
import com.sysnote.utility.data.theme.MonetCompatColorSource
import com.sysnote.utility.data.theme.ThemeRepository
import com.sysnote.utility.data.tools.SystemToolsRepository
import com.sysnote.utility.data.update.ManagerUpdateRepository
import com.sysnote.utility.data.webui.WebUiRepository
import com.sysnote.utility.domain.text.TextTransliterator
import com.sysnote.utility.domain.usecase.AddModuleRepositoryUseCase
import com.sysnote.utility.domain.usecase.AddUmountPathUseCase
import com.sysnote.utility.domain.usecase.ApplyLanguageUseCase
import com.sysnote.utility.domain.usecase.BackupAllowlistUseCase
import com.sysnote.utility.domain.usecase.CalculateInstalledModuleSizeUseCase
import com.sysnote.utility.domain.usecase.CheckFlashModuleMountUseCase
import com.sysnote.utility.domain.usecase.CheckManagerUpdateUseCase
import com.sysnote.utility.domain.usecase.CleanSulogUseCase
import com.sysnote.utility.domain.usecase.ClearDynamicManagerUseCase
import com.sysnote.utility.domain.usecase.ConfigureSuLogUseCase
import com.sysnote.utility.domain.usecase.ControlAppUseCase
import com.sysnote.utility.domain.usecase.DeleteProfileTemplateUseCase
import com.sysnote.utility.domain.usecase.EnableSulogUseCase
import com.sysnote.utility.domain.usecase.EnqueueDownloadUseCase
import com.sysnote.utility.domain.usecase.EnqueueManagerUpdateUseCase
import com.sysnote.utility.domain.usecase.EnsureManagerInstalledUseCase
import com.sysnote.utility.domain.usecase.ExecuteFlashOperationUseCase
import com.sysnote.utility.domain.usecase.ExecuteModuleActionUseCase
import com.sysnote.utility.domain.usecase.ExportProfileTemplatesUseCase
import com.sysnote.utility.domain.usecase.ExtractModuleIdUseCase
import com.sysnote.utility.domain.usecase.ExtractModuleNameUseCase
import com.sysnote.utility.domain.usecase.FetchRemoteTextUseCase
import com.sysnote.utility.domain.usecase.GenerateBugreportUseCase
import com.sysnote.utility.domain.usecase.GetAppProfileUseCase
import com.sysnote.utility.domain.usecase.GetAppSepolicyUseCase
import com.sysnote.utility.domain.usecase.GetBooleanPreferenceUseCase
import com.sysnote.utility.domain.usecase.GetCatalogModuleUseCase
import com.sysnote.utility.domain.usecase.GetDefaultUmountModulesUseCase
import com.sysnote.utility.domain.usecase.GetHomeBasicInfoUseCase
import com.sysnote.utility.domain.usecase.GetInstallEnvironmentUseCase
import com.sysnote.utility.domain.usecase.GetKernelFeatureSettingsUseCase
import com.sysnote.utility.domain.usecase.GetKernelStatusUseCase
import com.sysnote.utility.domain.usecase.GetLastScriptRunUseCase
import com.sysnote.utility.domain.usecase.GetManagerRuntimeInfoUseCase
import com.sysnote.utility.domain.usecase.GetModuleReadmeUseCase
import com.sysnote.utility.domain.usecase.GetModuleReleaseDetailsUseCase
import com.sysnote.utility.domain.usecase.GetModuleUpdateChangelogUseCase
import com.sysnote.utility.domain.usecase.GetPlatformFeatureStatusUseCase
import com.sysnote.utility.domain.usecase.GetProfileTemplateUseCase
import com.sysnote.utility.domain.usecase.GetStringPreferenceUseCase
import com.sysnote.utility.domain.usecase.GetStringSetPreferenceUseCase
import com.sysnote.utility.domain.usecase.GetSuSFSStatusUseCase
import com.sysnote.utility.domain.usecase.GetSuperUserAppGroupUseCase
import com.sysnote.utility.domain.usecase.ImportAllowlistUseCase
import com.sysnote.utility.domain.usecase.ImportProfileTemplatesUseCase
import com.sysnote.utility.domain.usecase.InitializeApplicationUseCase
import com.sysnote.utility.domain.usecase.IsCatalogModuleCurrentUseCase
import com.sysnote.utility.domain.usecase.IsLateLoadModeUseCase
import com.sysnote.utility.domain.usecase.IsModuleUriAccessibleUseCase
import com.sysnote.utility.domain.usecase.IsNetworkAvailableUseCase
import com.sysnote.utility.domain.usecase.IsSoftRebootPreferredUseCase
import com.sysnote.utility.domain.usecase.IsSystemLanguageSettingsUseCase
import com.sysnote.utility.domain.usecase.LaunchSystemLanguageSettingsUseCase
import com.sysnote.utility.domain.usecase.LoadModuleIconUseCase
import com.sysnote.utility.domain.usecase.LoadSettingsPlatformUseCase
import com.sysnote.utility.domain.usecase.ObserveAssetDownloadUseCase
import com.sysnote.utility.domain.usecase.ObserveCatalogModulesUseCase
import com.sysnote.utility.domain.usecase.ObserveDownloadUseCase
import com.sysnote.utility.domain.usecase.ObserveDynamicManagerStateUseCase
import com.sysnote.utility.domain.usecase.ObserveInstalledModulesUseCase
import com.sysnote.utility.domain.usecase.ObserveKernelFlashUseCase
import com.sysnote.utility.domain.usecase.ObserveModuleCatalogRefreshingUseCase
import com.sysnote.utility.domain.usecase.ObserveProfileTemplateOfflineUseCase
import com.sysnote.utility.domain.usecase.ObserveProfileTemplateRefreshingUseCase
import com.sysnote.utility.domain.usecase.ObserveProfileTemplatesUseCase
import com.sysnote.utility.domain.usecase.ObserveRepositorySourcesUseCase
import com.sysnote.utility.domain.usecase.ObserveStartupStateUseCase
import com.sysnote.utility.domain.usecase.ObserveSulogStateUseCase
import com.sysnote.utility.domain.usecase.ObserveSuperUserStateUseCase
import com.sysnote.utility.domain.usecase.ObserveUmountStateUseCase
import com.sysnote.utility.domain.usecase.PeekOneshotScriptUseCase
import com.sysnote.utility.domain.usecase.PrepareScriptUseCase
import com.sysnote.utility.domain.usecase.RebootUseCase
import com.sysnote.utility.domain.usecase.RefreshDynamicManagerUseCase
import com.sysnote.utility.domain.usecase.RefreshInstalledModulesUseCase
import com.sysnote.utility.domain.usecase.RefreshModuleCatalogUseCase
import com.sysnote.utility.domain.usecase.RefreshProfileTemplatesUseCase
import com.sysnote.utility.domain.usecase.RefreshSulogUseCase
import com.sysnote.utility.domain.usecase.RefreshSuperUsersUseCase
import com.sysnote.utility.domain.usecase.RefreshUmountPathsUseCase
import com.sysnote.utility.domain.usecase.ReleaseScriptUseCase
import com.sysnote.utility.domain.usecase.RemoveModuleRepositoryUseCase
import com.sysnote.utility.domain.usecase.RemovePreferenceUseCase
import com.sysnote.utility.domain.usecase.RemoveUmountPathUseCase
import com.sysnote.utility.domain.usecase.RenameModuleRepositoryUseCase
import com.sysnote.utility.domain.usecase.ResolveModuleUpdateUseCase
import com.sysnote.utility.domain.usecase.RunScriptUseCase
import com.sysnote.utility.domain.usecase.SaveModuleActionLogUseCase
import com.sysnote.utility.domain.usecase.SaveProfileTemplateUseCase
import com.sysnote.utility.domain.usecase.SelectDynamicManagerUseCase
import com.sysnote.utility.domain.usecase.SetAppProfileUseCase
import com.sysnote.utility.domain.usecase.SetAppSepolicyUseCase
import com.sysnote.utility.domain.usecase.SetBooleanPreferenceUseCase
import com.sysnote.utility.domain.usecase.SetDefaultUmountModulesUseCase
import com.sysnote.utility.domain.usecase.SetKernelUmountEnabledUseCase
import com.sysnote.utility.domain.usecase.SetManualDynamicManagerUseCase
import com.sysnote.utility.domain.usecase.SetModuleEnabledUseCase
import com.sysnote.utility.domain.usecase.SetModuleRemovedUseCase
import com.sysnote.utility.domain.usecase.SetSelinuxHideEnabledUseCase
import com.sysnote.utility.domain.usecase.SetShellSuAdbOnlyEnabledUseCase
import com.sysnote.utility.domain.usecase.SetStringPreferenceUseCase
import com.sysnote.utility.domain.usecase.SetStringSetPreferenceUseCase
import com.sysnote.utility.domain.usecase.SetSuEnabledUseCase
import com.sysnote.utility.domain.usecase.StartKernelFlashUseCase
import com.sysnote.utility.domain.usecase.SuSFSConfigUseCase
import com.sysnote.utility.domain.usecase.TakeModuleUriPermissionUseCase
import com.sysnote.utility.domain.usecase.TransliterateTextUseCase
import com.sysnote.utility.domain.usecase.UpdateAppearanceUseCase
import com.sysnote.utility.domain.usecase.UpdateCachedModuleEnabledUseCase
import com.sysnote.utility.domain.usecase.UpdatePlatformSettingUseCase
import com.sysnote.utility.domain.usecase.ValidateSepolicyUseCase
import com.sysnote.utility.ui.activity.util.ThemeUtils
import com.sysnote.utility.ui.component.ZipFileDetector
import com.sysnote.utility.ui.theme.BackgroundManager
import com.sysnote.utility.ui.theme.CardConfig
import com.sysnote.utility.ui.theme.ThemeConfig
import com.sysnote.utility.ui.util.Shortcut
import com.sysnote.utility.ui.viewmodel.AppProfileViewModel
import com.sysnote.utility.ui.viewmodel.DynamicManagerViewModel
import com.sysnote.utility.ui.viewmodel.ExecuteModuleActionViewModel
import com.sysnote.utility.ui.viewmodel.FlashViewModel
import com.sysnote.utility.ui.viewmodel.HomeViewModel
import com.sysnote.utility.ui.viewmodel.InstallViewModel
import com.sysnote.utility.ui.viewmodel.KernelFlashViewModel
import com.sysnote.utility.ui.viewmodel.MainIntentViewModel
import com.sysnote.utility.ui.viewmodel.ModuleDetailViewModel
import com.sysnote.utility.ui.viewmodel.ModuleRepoViewModel
import com.sysnote.utility.ui.viewmodel.ModuleViewModel
import com.sysnote.utility.ui.viewmodel.RepositorySourcesViewModel
import com.sysnote.utility.ui.viewmodel.ScriptRunViewModel
import com.sysnote.utility.ui.viewmodel.SettingsViewModel
import com.sysnote.utility.ui.viewmodel.SuSFSViewModel
import com.sysnote.utility.ui.viewmodel.SulogViewModel
import com.sysnote.utility.ui.viewmodel.SuperUserViewModel
import com.sysnote.utility.ui.viewmodel.TemplateEditorViewModel
import com.sysnote.utility.ui.viewmodel.TemplateViewModel
import com.sysnote.utility.ui.viewmodel.UmountManagerScreenViewModel
import com.sysnote.utility.ui.webui.MonetColorsProvider
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import me.zhanghai.android.appiconloader.coil.AppIconFetcher
import me.zhanghai.android.appiconloader.coil.AppIconKeyer
import okhttp3.Cache
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidApplication
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

val applicationScopeQualifier = named("applicationScope")

val coreModule = module {
    single<CoroutineScope>(applicationScopeQualifier) {
        CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
    single {
        OkHttpClient.Builder()
            .cache(Cache(File(androidApplication().cacheDir, "okhttp"), 10L * 1024L * 1024L))
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", "SysNote/${BuildConfig.VERSION_CODE}")
                        .header("Accept-Language", Locale.getDefault().toLanguageTag())
                        .build(),
                )
            }
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build()
    }
    single {
        val application = androidApplication()
        val iconSize = application.resources.getDimensionPixelSize(android.R.dimen.app_icon_size)
        ImageLoader.Builder(application)
            .components {
                add(AppIconKeyer())
                add(AppIconFetcher.Factory(iconSize, false, application))
            }
            .build()
    }
}

val repositoryModule = module {
    single { KsuCliRepository(androidApplication()) }
    singleOf(::CountRepository)
    singleOf(::InstalledPackageCache)
    singleOf(::AppIconDataSource)
    singleOf(::RootServiceRepository)
    singleOf(::InstalledPackageRepository)
    single {
        SuperUserRepository(
            application = get(),
            cache = get(),
            installedPackageRepository = get(),
            profileRepository = get(),
            applicationScope = get(applicationScopeQualifier),
        )
    }
    single {
        AppSettingsRepository(
            context = androidApplication(),
            applicationScope = get(applicationScopeQualifier),
        )
    }
    singleOf(::StartupRepository)
    single {
        ApplicationInitializationRepository(
            application = get(),
            imageLoader = get(),
            applicationScope = get(applicationScopeQualifier),
            flashRepository = get(),
            ksuCliRepository = get(),
        )
    }
    singleOf(::ManagerUpdateRepository)
    singleOf(::ApplicationControlRepository)
    singleOf(::DownloadRepository)
    single { FlashRepository(get(), get(applicationScopeQualifier), get(), get()) }
    singleOf(::KernelRepository)
    singleOf(::HomeRuntimeRepository)
    singleOf(::HomeStateRepository)
    singleOf(::NetworkStatusRepository)
    singleOf(::NetworkRequestRepository)
    singleOf(::DynamicManagerRepository)
    singleOf(::SystemToolsRepository)
    singleOf(::SulogRepository)
    singleOf(::BugreportRepository)
    singleOf(::UmountRepository)
    singleOf(::ModuleCatalogRepository)
    single { ModuleReleaseRepository(get(), get(applicationScopeQualifier)) }
    singleOf(::ModuleIconRepository)
    single { KernelSuRegistryRepository(get(), get(), get(), get()) }
    singleOf(::RepositorySourceStore)
    singleOf(::ModuleRepository)
    singleOf(::ModulePreferencesRepository)
    singleOf(::ModuleActionRepository)
    single { ScriptRepository(androidApplication(), get(), get(applicationScopeQualifier)) }
    singleOf(::WebResourceRepository)
    singleOf(::WebUiRepository)
    singleOf(::ModuleFileRepository)
    singleOf(::ProfileRepository)
    singleOf(::ProfileTemplateRepository)
    singleOf(::SuSFSConfigHelper)
    singleOf(::SuSFSRepository)
    singleOf(::MonetCompatColorSource)
    singleOf(::ThemeRepository)
    single {
        val themeRepository = get<ThemeRepository>()
        ThemeConfig(themeRepository::defaultSeedColor)
    }
    singleOf(::CardConfig)
    singleOf(::BackgroundManager)
    singleOf(::ThemeUtils)
    singleOf(::LocaleHelper)
    singleOf(::LocaleRepository)
    singleOf(::SettingsPlatformRepository)
    singleOf(::ShortcutRepository)
    singleOf(::Shortcut)
    singleOf(::MonetColorsProvider)
    singleOf(::ZipFileDetector)
    single { HanziToPinyin.create() } bind TextTransliterator::class
}

val useCaseModule = module {
    factoryOf(::InitializeApplicationUseCase)
    factoryOf(::GetHomeBasicInfoUseCase)
    factoryOf(::IsNetworkAvailableUseCase)
    factoryOf(::LoadSettingsPlatformUseCase)
    factoryOf(::UpdateAppearanceUseCase)
    factoryOf(::UpdatePlatformSettingUseCase)
    factoryOf(::GetPlatformFeatureStatusUseCase)
    factoryOf(::IsSoftRebootPreferredUseCase)
    factoryOf(::CheckManagerUpdateUseCase)
    factoryOf(::EnsureManagerInstalledUseCase)
    factoryOf(::RebootUseCase)
    factoryOf(::EnqueueDownloadUseCase)
    factoryOf(::EnqueueManagerUpdateUseCase)
    factoryOf(::ObserveDownloadUseCase)
    factoryOf(::ObserveAssetDownloadUseCase)
    factoryOf(::GetKernelStatusUseCase)
    factoryOf(::GetInstallEnvironmentUseCase)
    factoryOf(::ExecuteFlashOperationUseCase)
    factoryOf(::CheckFlashModuleMountUseCase)
    factoryOf(::GetManagerRuntimeInfoUseCase)
    factoryOf(::GetKernelFeatureSettingsUseCase)
    factoryOf(::SetSuEnabledUseCase)
    factoryOf(::SetKernelUmountEnabledUseCase)
    factoryOf(::SetShellSuAdbOnlyEnabledUseCase)
    factoryOf(::ConfigureSuLogUseCase)
    factoryOf(::SetSelinuxHideEnabledUseCase)
    factoryOf(::SetDefaultUmountModulesUseCase)
    factoryOf(::IsLateLoadModeUseCase)
    factoryOf(::GetAppProfileUseCase)
    factoryOf(::SetAppProfileUseCase)
    factoryOf(::GetAppSepolicyUseCase)
    factoryOf(::SetAppSepolicyUseCase)
    factoryOf(::ControlAppUseCase)
    factoryOf(::ValidateSepolicyUseCase)
    factoryOf(::GetDefaultUmountModulesUseCase)
    factoryOf(::GetSuSFSStatusUseCase)
    factoryOf(::SuSFSConfigUseCase)
    factoryOf(::ApplyLanguageUseCase)
    factoryOf(::IsSystemLanguageSettingsUseCase)
    factoryOf(::LaunchSystemLanguageSettingsUseCase)
    factoryOf(::GenerateBugreportUseCase)
    factoryOf(::ObserveStartupStateUseCase)
    factoryOf(::GetSuperUserAppGroupUseCase)
    factoryOf(::ObserveCatalogModulesUseCase)
    factoryOf(::ObserveModuleCatalogRefreshingUseCase)
    factoryOf(::RefreshModuleCatalogUseCase)
    factoryOf(::GetCatalogModuleUseCase)
    factoryOf(::IsCatalogModuleCurrentUseCase)
    factoryOf(::GetModuleReadmeUseCase)
    factoryOf(::GetModuleReleaseDetailsUseCase)
    factoryOf(::LoadModuleIconUseCase)
    factoryOf(::ResolveModuleUpdateUseCase)
    factoryOf(::GetModuleUpdateChangelogUseCase)
    factoryOf(::ObserveRepositorySourcesUseCase)
    factoryOf(::AddModuleRepositoryUseCase)
    factoryOf(::RenameModuleRepositoryUseCase)
    factoryOf(::RemoveModuleRepositoryUseCase)
    factoryOf(::ObserveProfileTemplatesUseCase)
    factoryOf(::ObserveProfileTemplateRefreshingUseCase)
    factoryOf(::ObserveProfileTemplateOfflineUseCase)
    factoryOf(::RefreshProfileTemplatesUseCase)
    factoryOf(::GetProfileTemplateUseCase)
    factoryOf(::SaveProfileTemplateUseCase)
    factoryOf(::DeleteProfileTemplateUseCase)
    factoryOf(::ImportProfileTemplatesUseCase)
    factoryOf(::ExportProfileTemplatesUseCase)
    factoryOf(::GetBooleanPreferenceUseCase)
    factoryOf(::SetBooleanPreferenceUseCase)
    factoryOf(::GetStringPreferenceUseCase)
    factoryOf(::SetStringPreferenceUseCase)
    factoryOf(::GetStringSetPreferenceUseCase)
    factoryOf(::SetStringSetPreferenceUseCase)
    factoryOf(::ObserveDynamicManagerStateUseCase)
    factoryOf(::RefreshDynamicManagerUseCase)
    factoryOf(::SelectDynamicManagerUseCase)
    factoryOf(::SetManualDynamicManagerUseCase)
    factoryOf(::ClearDynamicManagerUseCase)
    factoryOf(::ObserveSulogStateUseCase)
    factoryOf(::RefreshSulogUseCase)
    factoryOf(::EnableSulogUseCase)
    factoryOf(::CleanSulogUseCase)
    factoryOf(::ObserveUmountStateUseCase)
    factoryOf(::RefreshUmountPathsUseCase)
    factoryOf(::AddUmountPathUseCase)
    factoryOf(::RemoveUmountPathUseCase)
    factoryOf(::ObserveKernelFlashUseCase)
    factoryOf(::StartKernelFlashUseCase)
    factoryOf(::RemovePreferenceUseCase)
    factoryOf(::ObserveSuperUserStateUseCase)
    factoryOf(::RefreshSuperUsersUseCase)
    factoryOf(::BackupAllowlistUseCase)
    factoryOf(::ImportAllowlistUseCase)
    factoryOf(::FetchRemoteTextUseCase)
    factoryOf(::IsModuleUriAccessibleUseCase)
    factoryOf(::TakeModuleUriPermissionUseCase)
    factoryOf(::ExtractModuleNameUseCase)
    factoryOf(::ExtractModuleIdUseCase)
    factoryOf(::ObserveInstalledModulesUseCase)
    factoryOf(::RefreshInstalledModulesUseCase)
    factoryOf(::CalculateInstalledModuleSizeUseCase)
    factoryOf(::UpdateCachedModuleEnabledUseCase)
    factoryOf(::ExecuteModuleActionUseCase)
    factoryOf(::PeekOneshotScriptUseCase)
    factoryOf(::PrepareScriptUseCase)
    factoryOf(::ReleaseScriptUseCase)
    factoryOf(::RunScriptUseCase)
    factoryOf(::GetLastScriptRunUseCase)
    factoryOf(::SaveModuleActionLogUseCase)
    factoryOf(::SetModuleEnabledUseCase)
    factoryOf(::SetModuleRemovedUseCase)
    factoryOf(::TransliterateTextUseCase)
}

val viewModelModule = module {
    viewModel { parameters -> ScriptRunViewModel(parameters[0], get(), get(), get(), get(), get()) }
    viewModel { parameters ->
        AppProfileViewModel(
            uid = parameters[0],
            packageName = parameters[1],
            getAppGroup = get(),
            getProfile = get(),
            getDefaultUmountModules = get(),
            setProfile = get(),
            getSepolicy = get(),
            setSepolicy = get(),
            controlApp = get(),
            validateSepolicy = get(),
        )
    }
    viewModelOf(::HomeViewModel)
    viewModelOf(::InstallViewModel)
    viewModelOf(::MainIntentViewModel)
    viewModelOf(::KernelFlashViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::ModuleViewModel)
    viewModelOf(::SuperUserViewModel)
    viewModelOf(::SuSFSViewModel)
    viewModel { parameters -> ModuleRepoViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), parameters.getOrNull<String>()) }
    viewModel { parameters -> ModuleDetailViewModel(parameters[0], parameters[1], get(), get(), get(), get(), get(), get(), get()) }
    viewModelOf(::RepositorySourcesViewModel)
    viewModelOf(::TemplateViewModel)
    viewModel { parameters ->
        TemplateEditorViewModel(
            templateId = parameters[0],
            readOnly = parameters[1],
            isCreation = parameters[2],
            getTemplate = get(),
            saveTemplate = get(),
            deleteTemplate = get(),
        )
    }
    viewModelOf(::SulogViewModel)
    viewModelOf(::DynamicManagerViewModel)
    viewModelOf(::FlashViewModel)
    viewModelOf(::UmountManagerScreenViewModel)
    viewModel { parameters ->
        ExecuteModuleActionViewModel(
            moduleId = parameters[0],
            executeModuleAction = get(),
            saveModuleActionLog = get(),
        )
    }
}

val appModules = listOf(coreModule, repositoryModule, useCaseModule, viewModelModule)
