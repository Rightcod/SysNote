package com.sysnote.utility.domain.usecase

import com.sysnote.utility.data.flash.FlashRepository
import com.sysnote.utility.domain.model.FlashOperation

class ExecuteFlashOperationUseCase(private val repository: FlashRepository) {
    operator fun invoke(operation: FlashOperation) = repository.execute(operation)
}
