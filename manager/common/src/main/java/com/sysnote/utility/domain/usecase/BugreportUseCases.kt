package com.sysnote.utility.domain.usecase

import android.net.Uri
import com.sysnote.utility.data.logging.BugreportRepository
import java.io.File

class GenerateBugreportUseCase(
    private val repository: BugreportRepository,
) {
    operator fun invoke(): File = repository.create()

    suspend fun exportTo(uri: Uri) = repository.export(uri)
}
