package com.sysnote.utility.ui.wear

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.sysnote.utility.domain.model.StartupState
import com.sysnote.utility.domain.usecase.ApplyLanguageUseCase
import com.sysnote.utility.domain.usecase.EnsureManagerInstalledUseCase
import com.sysnote.utility.domain.usecase.ObserveStartupStateUseCase
import com.sysnote.utility.ui.viewmodel.HomeUiAction
import com.sysnote.utility.ui.viewmodel.HomeViewModel
import com.sysnote.utility.ui.viewmodel.ModuleUiAction
import com.sysnote.utility.ui.viewmodel.ModuleViewModel
import com.sysnote.utility.ui.viewmodel.SettingsUiAction
import com.sysnote.utility.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

open class ManagerActivity : BaseActivity() {
    private val homeViewModel: HomeViewModel by viewModel()
    private val settingsViewModel: SettingsViewModel by viewModel()
    private val moduleViewModel: ModuleViewModel by viewModel()
    private val observeStartupState: ObserveStartupStateUseCase by inject()
    private val ensureManagerInstalled: EnsureManagerInstalledUseCase by inject()
    private val applyLanguage: ApplyLanguageUseCase by inject()
    private val intentChannel = Channel<Intent>(capacity = Channel.BUFFERED)

    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(newBase?.let(applyLanguage::invoke))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        lifecycleScope.launch { ensureManagerInstalled() }
        homeViewModel.dispatch(HomeUiAction.Refresh(showIndicator = false))
        if (savedInstanceState == null) {
            intent?.let { intentChannel.trySend(it) }
        }
        val startupState = observeStartupState()
        setContent {
            ManagerTheme {
                when (val state = startupState.collectAsStateWithLifecycle().value) {
                    StartupState.Loading -> StartupStatus()
                    is StartupState.Failed -> StartupStatus(state.message)
                    StartupState.Ready -> ManagerScreen(intentChannel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        settingsViewModel.dispatch(SettingsUiAction.Initialize)
        moduleViewModel.dispatch(ModuleUiAction.ReloadSettings)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intentChannel.trySend(intent)
    }
}
