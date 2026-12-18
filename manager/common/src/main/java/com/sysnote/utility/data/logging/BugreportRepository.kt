package com.sysnote.utility.data.logging

import android.app.Application
import android.net.Uri
import com.sysnote.utility.data.shell.KsuCliRepository
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BugreportRepository(
    private val application: Application,
    private val ksuCliRepository: KsuCliRepository,
) {
    fun create(): File = getBugreportFile(application, ksuCliRepository)

    suspend fun export(uri: Uri) = withContext(Dispatchers.IO) {
        val report = create()
        checkNotNull(application.contentResolver.openOutputStream(uri)).use { output ->
            report.inputStream().use { it.copyTo(output) }
        }
        Unit
    }
}
