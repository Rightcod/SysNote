package com.sysnote.utility.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sysnote.utility.domain.model.DownloadState
import com.sysnote.utility.domain.model.DownloadStatus
import com.sysnote.utility.domain.usecase.EnqueueDownloadUseCase
import com.sysnote.utility.domain.usecase.ObserveDownloadsUseCase
import com.sysnote.utility.domain.usecase.RemoveDownloadUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class DownloadsViewModel(
    observe: ObserveDownloadsUseCase,
    private val removeDownload: RemoveDownloadUseCase,
    private val enqueueDownload: EnqueueDownloadUseCase,
) : ViewModel() {
    val downloads = observe().map { tasks -> tasks.filter { it.fileName.endsWith(".zip", ignoreCase = true) }.sortedByDescending { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun retry(download: DownloadState): Int? = if (download.status == DownloadStatus.FAILED) enqueueDownload(download.url, download.fileName, download.expected, download.module) else null

    fun remove(id: Int) = removeDownload(id)

    fun clear() = downloads.value.forEach { removeDownload(it.id) }
}
