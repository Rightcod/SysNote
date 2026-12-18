package com.sysnote.utility.ui.util

import android.content.Context
import com.sysnote.utility.R
import com.sysnote.utility.domain.model.AllowlistOperationResult
import com.sysnote.utility.ui.viewmodel.SuperUserUiEvent

fun Context.allowlistOperationMessage(event: SuperUserUiEvent.AllowlistOperationFinished): String {
    val reason = when (val result = event.result) {
        AllowlistOperationResult.Success -> return getString(
            if (event.restore) R.string.allowlist_restore_success else R.string.allowlist_backup_success,
        )

        AllowlistOperationResult.InvalidFile -> getString(R.string.unknown_file)

        AllowlistOperationResult.UnsupportedVersion -> getString(R.string.home_unsupported)

        is AllowlistOperationResult.ProfileUpdateFailed -> getString(R.string.failed_to_update_app_profile, result.uid.toString())

        is AllowlistOperationResult.Failed -> result.cause?.localizedMessage ?: getString(R.string.unknown)
    }
    return getString(if (event.restore) R.string.allowlist_restore_failed else R.string.allowlist_backup_failed, reason)
}
