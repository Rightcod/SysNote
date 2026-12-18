package com.sysnote.utility.ui.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Backup
import androidx.compose.material.icons.twotone.Restore
import androidx.compose.material.icons.twotone.Save
import androidx.compose.material.icons.twotone.SettingsBackupRestore
import androidx.compose.material.icons.twotone.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sysnote.utility.R
import com.sysnote.utility.data.tools.SystemToolsRepository
import com.sysnote.utility.domain.model.AllowlistOperationResult
import com.sysnote.utility.domain.usecase.BackupAllowlistUseCase
import com.sysnote.utility.domain.usecase.ImportAllowlistUseCase
import com.sysnote.utility.domain.usecase.RebootUseCase
import com.sysnote.utility.ui.component.AppTopAppBar
import com.sysnote.utility.ui.component.ConfirmResult
import com.sysnote.utility.ui.component.SwipeableSnackbarHost
import com.sysnote.utility.ui.component.WarningCard
import com.sysnote.utility.ui.component.rememberConfirmDialog
import com.sysnote.utility.ui.component.rememberLoadingDialog
import com.sysnote.utility.ui.component.settings.AppBackButton
import com.sysnote.utility.ui.component.settings.SegmentedColumn
import com.sysnote.utility.ui.component.settings.SettingsBaseWidget
import com.sysnote.utility.ui.navigation.LocalNavigator
import com.sysnote.utility.ui.theme.ScreenEdgePadding
import com.sysnote.utility.ui.theme.blurSource
import com.sysnote.utility.ui.util.LocalSnackbarHost
import com.sysnote.utility.ui.util.adaptiveScaffoldWindowInsets
import com.sysnote.utility.ui.util.showReplacingSnackbar
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen() {
    val navigator = LocalNavigator.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackBarHost = LocalSnackbarHost.current
    val loadingDialog = rememberLoadingDialog()
    val confirmDialog = rememberConfirmDialog()

    val toolsRepository = koinInject<SystemToolsRepository>()
    val backupAllowlist = koinInject<BackupAllowlistUseCase>()
    val importAllowlist = koinInject<ImportAllowlistUseCase>()
    val rebootUseCase = koinInject<RebootUseCase>()

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    val confirmText = stringResource(R.string.confirm)
    val cancelText = stringResource(R.string.cancel)
    val rebootPromptTitle = stringResource(R.string.backup_restore_reboot_title)
    val rebootPromptBody = stringResource(R.string.backup_restore_reboot_message)
    val rebootNowText = stringResource(R.string.reboot_soft)
    val modulesRestoreTitle = stringResource(R.string.restore_modules_confirm_title)
    val modulesRestoreBody = stringResource(R.string.restore_modules_confirm_message)
    val modulesRestoreSuccess = stringResource(R.string.restore_modules_success)
    val configRestoreTitle = stringResource(R.string.restore_config_confirm_title)
    val configRestoreBody = stringResource(R.string.restore_config_confirm_message)
    val configRestoreSuccess = stringResource(R.string.restore_config_success)
    val allowlistRestoreTitle = stringResource(R.string.allowlist_restore_confirm_title)
    val allowlistRestoreBody = stringResource(R.string.allowlist_restore_confirm_message)
    val allowlistBackupSuccess = stringResource(R.string.allowlist_backup_success)
    val allowlistRestoreSuccess = stringResource(R.string.allowlist_restore_success)
    val allowlistBackupFailedFmt = stringResource(R.string.allowlist_backup_failed, "%s")
    val allowlistRestoreFailedFmt = stringResource(R.string.allowlist_restore_failed, "%s")
    val operationFailed = stringResource(R.string.operation_failed)

    fun currentStamp(): String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm"))

    suspend fun maybePromptSoftReboot() {
        val result = confirmDialog.awaitConfirm(
            title = rebootPromptTitle,
            content = rebootPromptBody,
            confirm = rebootNowText,
            dismiss = cancelText,
        )
        if (result == ConfirmResult.Confirmed) {
            rebootUseCase("soft_reboot")
        }
    }

    val backupModulesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/x-tar"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val res = loadingDialog.withLoading { toolsRepository.backupModulesTar(uri) }
            val msg = res.fold(
                onSuccess = { count ->
                    resources.getString(R.string.backup_modules_success, count)
                },
                onFailure = { err ->
                    "$operationFailed: ${err.message ?: "error"}"
                },
            )
            snackBarHost.showReplacingSnackbar(msg, duration = SnackbarDuration.Long)
        }
    }

    val restoreModulesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val confirm = confirmDialog.awaitConfirm(
                title = modulesRestoreTitle,
                content = modulesRestoreBody,
                confirm = confirmText,
                dismiss = cancelText,
            )
            if (confirm != ConfirmResult.Confirmed) return@launch
            val res = loadingDialog.withLoading { toolsRepository.restoreModulesTar(uri) }
            res.onSuccess {
                snackBarHost.showReplacingSnackbar(modulesRestoreSuccess)
                maybePromptSoftReboot()
            }.onFailure { err ->
                snackBarHost.showReplacingSnackbar(
                    "$operationFailed: ${err.message ?: "error"}",
                    duration = SnackbarDuration.Long,
                )
            }
        }
    }

    val backupConfigLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/x-tar"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val res = loadingDialog.withLoading { toolsRepository.backupConfigBundleTar(uri) }
            val msg = res.fold(
                onSuccess = { count ->
                    resources.getString(R.string.backup_config_success, count)
                },
                onFailure = { err ->
                    "$operationFailed: ${err.message ?: "error"}"
                },
            )
            snackBarHost.showReplacingSnackbar(msg, duration = SnackbarDuration.Long)
        }
    }

    val restoreConfigLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val confirm = confirmDialog.awaitConfirm(
                title = configRestoreTitle,
                content = configRestoreBody,
                confirm = confirmText,
                dismiss = cancelText,
            )
            if (confirm != ConfirmResult.Confirmed) return@launch
            val res = loadingDialog.withLoading { toolsRepository.restoreConfigBundleTar(uri) }
            res.onSuccess {
                snackBarHost.showReplacingSnackbar(configRestoreSuccess)
                maybePromptSoftReboot()
            }.onFailure { err ->
                snackBarHost.showReplacingSnackbar(
                    "$operationFailed: ${err.message ?: "error"}",
                    duration = SnackbarDuration.Long,
                )
            }
        }
    }

    val backupAllowlistLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = loadingDialog.withLoading { backupAllowlist(uri.toString()) }
            val msg = when (result) {
                AllowlistOperationResult.Success -> allowlistBackupSuccess
                else -> allowlistBackupFailedFmt.format("I/O error")
            }
            snackBarHost.showReplacingSnackbar(msg)
        }
    }

    val restoreAllowlistLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val confirm = confirmDialog.awaitConfirm(
                title = allowlistRestoreTitle,
                content = allowlistRestoreBody,
                confirm = confirmText,
                dismiss = cancelText,
            )
            if (confirm != ConfirmResult.Confirmed) return@launch
            val result = loadingDialog.withLoading { importAllowlist(uri.toString()) }
            val msg = when (result) {
                AllowlistOperationResult.Success -> allowlistRestoreSuccess

                AllowlistOperationResult.InvalidFile -> allowlistRestoreFailedFmt.format("Invalid file")

                AllowlistOperationResult.UnsupportedVersion ->
                    allowlistRestoreFailedFmt.format("Unsupported version")

                is AllowlistOperationResult.ProfileUpdateFailed ->
                    allowlistRestoreFailedFmt.format("UID ${result.uid}")

                is AllowlistOperationResult.Failed ->
                    allowlistRestoreFailedFmt.format(result.cause?.message ?: "error")
            }
            snackBarHost.showReplacingSnackbar(msg)
        }
    }

    Scaffold(
        contentWindowInsets = adaptiveScaffoldWindowInsets(),
        topBar = {
            AppTopAppBar(
                title = {
                    Text(stringResource(R.string.backup_restore_title))
                },
                navigationIcon = {
                    AppBackButton(onClick = { navigator.pop() })
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SwipeableSnackbarHost(hostState = snackBarHost) },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .blurSource(),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 5.dp,
                start = 0.dp,
                end = 0.dp,
                bottom = paddingValues.calculateBottomPadding() + 16.dp,
            ),
        ) {
            item {
                WarningCard(
                    modifier = Modifier.padding(horizontal = ScreenEdgePadding),
                    message = stringResource(R.string.backup_restore_banner),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            item {
                SegmentedColumn(
                    title = stringResource(R.string.backup_modules_section),
                    content = {
                        item {
                            SettingsBaseWidget(
                                icon = Icons.TwoTone.Backup,
                                title = stringResource(R.string.backup_modules_title),
                                description = stringResource(R.string.backup_modules_summary),
                                onClick = {
                                    backupModulesLauncher.launch("SysNote_modules_${currentStamp()}.tar")
                                },
                            )
                        }
                        item {
                            SettingsBaseWidget(
                                icon = Icons.TwoTone.Restore,
                                title = stringResource(R.string.restore_modules_title),
                                description = stringResource(R.string.restore_modules_summary),
                                onClick = {
                                    restoreModulesLauncher.launch(
                                        arrayOf("application/x-tar", "application/octet-stream", "*/*"),
                                    )
                                },
                            )
                        }
                    },
                )
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }

            item {
                SegmentedColumn(
                    title = stringResource(R.string.backup_config_section),
                    content = {
                        item {
                            SettingsBaseWidget(
                                icon = Icons.TwoTone.Save,
                                title = stringResource(R.string.backup_config_title),
                                description = stringResource(R.string.backup_config_summary),
                                onClick = {
                                    backupConfigLauncher.launch("SysNote_config_${currentStamp()}.tar")
                                },
                            )
                        }
                        item {
                            SettingsBaseWidget(
                                icon = Icons.TwoTone.SettingsBackupRestore,
                                title = stringResource(R.string.restore_config_title),
                                description = stringResource(R.string.restore_config_summary),
                                onClick = {
                                    restoreConfigLauncher.launch(
                                        arrayOf("application/x-tar", "application/octet-stream", "*/*"),
                                    )
                                },
                            )
                        }
                        item {
                            SettingsBaseWidget(
                                icon = Icons.TwoTone.VerifiedUser,
                                title = stringResource(R.string.backup_allowlist),
                                description = stringResource(R.string.backup_allowlist_summary),
                                onClick = {
                                    backupAllowlistLauncher.launch("SysNote_allowlist_${currentStamp()}.bin")
                                },
                            )
                        }
                        item {
                            SettingsBaseWidget(
                                icon = Icons.TwoTone.Restore,
                                title = stringResource(R.string.restore_allowlist),
                                description = stringResource(R.string.restore_allowlist_summary),
                                onClick = {
                                    restoreAllowlistLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                },
                            )
                        }
                    },
                )
            }
        }
    }
}
