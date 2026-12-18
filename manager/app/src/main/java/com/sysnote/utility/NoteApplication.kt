package com.sysnote.utility

import android.app.Application
import android.os.Build
import com.sysnote.utility.di.appModules
import com.sysnote.utility.domain.usecase.InitializeApplicationUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class NoteApplication : Application() {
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
            androidContext(this@NoteApplication)
            modules(appModules)
        }.koin
        runBlocking(Dispatchers.IO) {
            koin.get<InitializeApplicationUseCase>()()
        }
    }
}
