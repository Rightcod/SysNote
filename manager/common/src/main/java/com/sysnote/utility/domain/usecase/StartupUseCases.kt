package com.sysnote.utility.domain.usecase

import com.sysnote.utility.data.startup.StartupRepository

class ObserveStartupStateUseCase(
    private val repository: StartupRepository,
) {
    operator fun invoke() = repository.state
}
