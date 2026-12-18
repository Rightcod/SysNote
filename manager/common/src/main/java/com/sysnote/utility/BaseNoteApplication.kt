package com.sysnote.utility

import android.app.Application
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.WindowRecomposerPolicy
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import com.sysnote.utility.di.appModules
import com.sysnote.utility.di.applicationScopeQualifier
import com.sysnote.utility.domain.usecase.InitializeApplicationUseCase
import com.sysnote.utility.domain.usecase.ObserveAnimationScaleUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.module.Module

abstract class BaseNoteApplication : Application() {
    protected abstract val platformModules: List<Module>

    @OptIn(InternalComposeUiApi::class)
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val processName = getProcessName()
            if (processName.endsWith("WorkerService")) {
                // avoid loading unnecessary thing when starting WorkerService
                return
            }
        }

        val koin = startKoin {
            androidLogger()
            androidContext(this@BaseNoteApplication)
            modules(appModules + platformModules)
        }.koin
        runBlocking(Dispatchers.IO) {
            koin.get<InitializeApplicationUseCase>()()
        }

        val scale = koin.get<ObserveAnimationScaleUseCase>()()
        val motionScale = object : MotionDurationScale {
            override var scaleFactor by mutableFloatStateOf(scale.value)
        }
        koin.get<CoroutineScope>(applicationScopeQualifier).launch(Dispatchers.Main.immediate) {
            scale.collect { motionScale.scaleFactor = it }
        }
        WindowRecomposerPolicy.setFactory { view ->
            view.createLifecycleAwareWindowRecomposer(motionScale)
        }
    }
}
