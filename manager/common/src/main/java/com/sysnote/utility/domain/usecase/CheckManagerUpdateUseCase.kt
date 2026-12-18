package com.sysnote.utility.domain.usecase

import com.sysnote.utility.data.update.ManagerUpdateRepository
import com.sysnote.utility.domain.model.ManagerUpdateChannel
import com.sysnote.utility.domain.model.ManagerUpdateInfo

class CheckManagerUpdateUseCase(
    private val repository: ManagerUpdateRepository,
) {
    suspend operator fun invoke(channel: ManagerUpdateChannel): ManagerUpdateInfo? = when (channel) {
        ManagerUpdateChannel.STABLE -> repository.checkStableUpdate()
        ManagerUpdateChannel.BETA -> repository.checkBetaUpdate()
    }
}
