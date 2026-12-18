package com.sysnote.utility.ui.component

import androidx.compose.runtime.Composable
import com.sysnote.utility.domain.model.KernelStatus

@Composable
inline fun KsuIsValid(
    status: KernelStatus,
    content: @Composable () -> Unit,
) {
    if (status.isFullFeatured) {
        content()
    }
}
