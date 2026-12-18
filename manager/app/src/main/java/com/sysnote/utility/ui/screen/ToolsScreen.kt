package com.sysnote.utility.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Backup
import androidx.compose.material.icons.twotone.BugReport
import androidx.compose.material.icons.twotone.Code
import androidx.compose.material.icons.twotone.DeleteSweep
import androidx.compose.material.icons.twotone.DeveloperMode
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.Memory
import androidx.compose.material.icons.twotone.RestartAlt
import androidx.compose.material.icons.twotone.Security
import androidx.compose.material.icons.twotone.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sysnote.utility.R
import com.sysnote.utility.data.AppSettingsRepository
import com.sysnote.utility.data.tools.PreinitStatusSnapshot
import com.sysnote.utility.data.tools.SystemToolsRepository
import com.sysnote.utility.domain.usecase.RebootUseCase
import com.sysnote.utility.ui.component.AppTopAppBar
import com.sysnote.utility.ui.component.ConfirmResult
import com.sysnote.utility.ui.component.SwipeableSnackbarHost
import com.sysnote.utility.ui.component.rememberConfirmDialog
import com.sysnote.utility.ui.component.rememberLoadingDialog
import com.sysnote.utility.ui.component.settings.AppBackButton
import com.sysnote.utility.ui.component.settings.SegmentedColumn
import com.sysnote.utility.ui.component.settings.SettingsBaseWidget
import com.sysnote.utility.ui.component.settings.SettingsJumpPageWidget
import com.sysnote.utility.ui.component.settings.SettingsSwitchWidget
import com.sysnote.utility.ui.navigation.LocalNavigator
import com.sysnote.utility.ui.navigation.Route
import com.sysnote.utility.ui.theme.blurSource
import com.sysnote.utility.ui.theme.monospaceFontFamily
import com.sysnote.utility.ui.util.LocalSnackbarHost
import com.sysnote.utility.ui.util.adaptiveScaffoldWindowInsets
import com.sysnote.utility.ui.util.showReplacingSnackbar
import com.sysnote.utility.ui.viewmodel.HomeViewModel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ToolsScreen() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackBarHost = LocalSnackbarHost.current
    val loadingDialog = rememberLoadingDialog()
    val confirmDialog = rememberConfirmDialog()

    val toolsRepository = koinInject<SystemToolsRepository>()
    val settingsRepository = koinInject<AppSettingsRepository>()
    val rebootUseCase = koinInject<RebootUseCase>()
    val homeState by koinViewModel<HomeViewModel>().uiState.collectAsStateWithLifecycle()

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val pullToRefreshState = rememberPullToRefreshState()

    var isRefreshing by remember { mutableStateOf(false) }
    var selinuxState by remember { mutableStateOf("...") }
    var preinitStatus by remember { mutableStateOf<PreinitStatusSnapshot?>(null) }
    var selfSignInfo by remember { mutableStateOf<Pair<Int, String>?>(null) }

    var enableDeveloperOptions by remember {
        mutableStateOf(settingsRepository.getBoolean("enable_developer_options", false))
    }
    var enableWebDebugging by remember {
        mutableStateOf(settingsRepository.getBoolean("enable_web_debugging", false))
    }
    var autoSoftRebootFlash by remember {
        mutableStateOf(settingsRepository.getBoolean("auto_soft_reboot_flash", false))
    }

    var dmesgDialogText by remember { mutableStateOf<String?>(null) }
    var preinitDialogText by remember { mutableStateOf<String?>(null) }

    val confirmText = stringResource(R.string.confirm)
    val cancelText = stringResource(R.string.cancel)
    val operationFailed = stringResource(R.string.operation_failed)
    val dmesgSavedMsg = stringResource(R.string.tools_dmesg_saved)
    val selinuxPermissiveTitle = stringResource(R.string.tools_selinux_permissive_title)
    val selinuxPermissiveMsg = stringResource(R.string.tools_selinux_permissive_msg)
    val selfEnrollTitle = stringResource(R.string.tools_self_enroll_title)
    val selfEnrollConfirm = stringResource(R.string.tools_self_enroll_confirm)
    val dynamicManagerSetSuccess = stringResource(R.string.dynamic_manager_set_success)
    val clearLogsDoneMsg = stringResource(R.string.tools_clear_logs_done)
    val softRebootTitle = stringResource(R.string.reboot_soft)
    val softRebootConfirm = stringResource(R.string.tools_soft_reboot_confirm)

    suspend fun refreshToolsState() {
        selinuxState = toolsRepository.readSelinuxState()
        preinitStatus = toolsRepository.readPreinitAndMetaStatus()
        selfSignInfo = toolsRepository.readSelfSignature().getOrNull()
    }

    LaunchedEffect(Unit) {
        refreshToolsState()
    }

    val saveDmesgLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri: Uri? ->
        val content = dmesgDialogText ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val out = context.contentResolver.openOutputStream(uri) ?: error("Unable to open URI")
                out.use { it.write(content.toByteArray()) }
            }.onSuccess {
                snackBarHost.showReplacingSnackbar(dmesgSavedMsg)
            }.onFailure { err ->
                snackBarHost.showReplacingSnackbar("$operationFailed: ${err.message}")
            }
        }
    }

    dmesgDialogText?.let { logText ->
        AlertDialog(
            onDismissRequest = { dmesgDialogText = null },
            title = { Text(stringResource(R.string.tools_dmesg_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState()),
                ) {
                    SelectionContainer {
                        Text(
                            text = logText,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = monospaceFontFamily(),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm"))
                        saveDmesgLauncher.launch("SysNote_dmesg_$stamp.txt")
                    },
                ) {
                    Text(stringResource(R.string.save_log))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("dmesg", logText))
                        dmesgDialogText = null
                    },
                ) {
                    Text(stringResource(android.R.string.copy))
                }
            },
        )
    }

    preinitDialogText?.let { statusBody ->
        AlertDialog(
            onDismissRequest = { preinitDialogText = null },
            title = { Text(stringResource(R.string.tools_preinit_status_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    SelectionContainer {
                        Text(
                            text = statusBody,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = monospaceFontFamily(),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { preinitDialogText = null }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        )
    }

    Scaffold(
        contentWindowInsets = adaptiveScaffoldWindowInsets(),
        topBar = {
            AppTopAppBar(
                title = {
                    Text(stringResource(R.string.tools_developer_title))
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
        PullToRefreshBox(
            state = pullToRefreshState,
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    try {
                        refreshToolsState()
                    } finally {
                        isRefreshing = false
                    }
                }
            },
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullToRefreshState,
                    isRefreshing = isRefreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = paddingValues.calculateTopPadding()),
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .blurSource(),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    top = paddingValues.calculateTopPadding() + 5.dp,
                    start = 0.dp,
                    end = 0.dp,
                    bottom = paddingValues.calculateBottomPadding() + 16.dp,
                ),
            ) {
                item {
                    val isEnforcing = selinuxState.equals("Enforcing", ignoreCase = true)
                    val isKnownSelinux = selinuxState.equals("Enforcing", ignoreCase = true) ||
                        selinuxState.equals("Permissive", ignoreCase = true)
                    SegmentedColumn(
                        title = stringResource(R.string.tools_security_section),
                        content = {
                            item {
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.Shield,
                                    title = stringResource(R.string.tools_selinux_title),
                                    description = stringResource(R.string.tools_selinux_summary, selinuxState),
                                    enabled = isKnownSelinux,
                                    checked = isEnforcing,
                                    onCheckedChange = { wantEnforcing ->
                                        scope.launch {
                                            if (!wantEnforcing) {
                                                val confirm = confirmDialog.awaitConfirm(
                                                    title = selinuxPermissiveTitle,
                                                    content = selinuxPermissiveMsg,
                                                    confirm = confirmText,
                                                    dismiss = cancelText,
                                                )
                                                if (confirm != ConfirmResult.Confirmed) return@launch
                                            }
                                            val result = loadingDialog.withLoading {
                                                toolsRepository.setSelinuxEnforcing(wantEnforcing)
                                            }
                                            result.onSuccess { updated ->
                                                selinuxState = updated
                                            }.onFailure { err ->
                                                snackBarHost.showReplacingSnackbar("$operationFailed: ${err.message}")
                                            }
                                        }
                                    },
                                )
                            }
                            item {
                                SettingsJumpPageWidget(
                                    icon = Icons.TwoTone.Memory,
                                    title = stringResource(R.string.kernel_modules_title),
                                    description = stringResource(R.string.kernel_modules_summary),
                                    onClick = { navigator.push(Route.KernelModules) },
                                )
                            }
                            item {
                                SettingsJumpPageWidget(
                                    icon = Icons.TwoTone.Backup,
                                    title = stringResource(R.string.backup_restore_title),
                                    description = stringResource(R.string.backup_restore_summary),
                                    onClick = { navigator.push(Route.BackupRestore) },
                                )
                            }
                        },
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }

                item {
                    val snap = preinitStatus
                    val metaDescription = if (snap?.metaModuleId != null) {
                        "${snap.metaModuleName ?: snap.metaModuleId} (${snap.metaModuleVersion.orEmpty()})"
                    } else {
                        stringResource(R.string.tools_metamodule_none)
                    }
                    val signDesc = selfSignInfo?.let { (size, hash) ->
                        "size=0x${size.toString(16)} (${hash.take(16)}...)"
                    } ?: stringResource(R.string.tools_self_enroll_summary)

                    SegmentedColumn(
                        title = stringResource(R.string.tools_diagnostics_section),
                        content = {
                            item {
                                SettingsBaseWidget(
                                    icon = Icons.TwoTone.Info,
                                    title = stringResource(R.string.tools_preinit_status_title),
                                    description = "$metaDescription | ${snap?.preinitDir ?: "preinit: n/a"}",
                                    onClick = {
                                        val details = buildString {
                                            appendLine("MetaModule: $metaDescription")
                                            appendLine("Preinit Dir: ${snap?.preinitDir ?: "None"}")
                                            appendLine()
                                            appendLine("--- preinit_status ---")
                                            append(snap?.preinitStatusText ?: "(empty)")
                                        }
                                        preinitDialogText = details
                                    },
                                )
                            }
                            item(visible = homeState.systemStatus.isFullFeatured) {
                                SettingsBaseWidget(
                                    icon = Icons.TwoTone.Security,
                                    title = stringResource(R.string.tools_self_enroll_title),
                                    description = signDesc,
                                    onClick = {
                                        scope.launch {
                                            val confirm = confirmDialog.awaitConfirm(
                                                title = selfEnrollTitle,
                                                content = selfEnrollConfirm,
                                                confirm = confirmText,
                                                dismiss = cancelText,
                                            )
                                            if (confirm != ConfirmResult.Confirmed) return@launch
                                            val res = loadingDialog.withLoading {
                                                toolsRepository.enrollSelfAsDynamicManager()
                                            }
                                            val msg = res.fold(
                                                onSuccess = { dynamicManagerSetSuccess },
                                                onFailure = { err -> "$operationFailed: ${err.message}" },
                                            )
                                            snackBarHost.showReplacingSnackbar(msg, duration = SnackbarDuration.Long)
                                        }
                                    },
                                )
                            }
                            item {
                                SettingsBaseWidget(
                                    icon = Icons.TwoTone.BugReport,
                                    title = stringResource(R.string.tools_dmesg_title),
                                    description = stringResource(R.string.tools_dmesg_summary),
                                    onClick = {
                                        scope.launch {
                                            val res = loadingDialog.withLoading {
                                                toolsRepository.readDmesg(250)
                                            }
                                            res.onSuccess { text ->
                                                dmesgDialogText = text
                                            }.onFailure { err ->
                                                snackBarHost.showReplacingSnackbar("$operationFailed: ${err.message}")
                                            }
                                        }
                                    },
                                )
                            }
                            item {
                                SettingsBaseWidget(
                                    icon = Icons.TwoTone.DeleteSweep,
                                    title = stringResource(R.string.tools_clear_logs_title),
                                    description = stringResource(R.string.tools_clear_logs_summary),
                                    onClick = {
                                        scope.launch {
                                            val res = loadingDialog.withLoading {
                                                toolsRepository.cleanKsuLogs()
                                            }
                                            val msg = res.fold(
                                                onSuccess = { clearLogsDoneMsg },
                                                onFailure = { err -> "$operationFailed: ${err.message}" },
                                            )
                                            snackBarHost.showReplacingSnackbar(msg)
                                        }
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
                        title = stringResource(R.string.tools_developer_section),
                        content = {
                            item {
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.DeveloperMode,
                                    title = stringResource(R.string.tools_dev_options_title),
                                    description = stringResource(R.string.tools_dev_options_summary),
                                    checked = enableDeveloperOptions,
                                    onCheckedChange = { checked ->
                                        enableDeveloperOptions = checked
                                        settingsRepository.putBoolean("enable_developer_options", checked)
                                    },
                                )
                            }
                            item(visible = enableDeveloperOptions) {
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.Code,
                                    title = stringResource(R.string.tools_web_debugging_title),
                                    description = stringResource(R.string.tools_web_debugging_summary),
                                    checked = enableWebDebugging,
                                    onCheckedChange = { checked ->
                                        enableWebDebugging = checked
                                        settingsRepository.putBoolean("enable_web_debugging", checked)
                                    },
                                )
                            }
                            item {
                                SettingsSwitchWidget(
                                    icon = Icons.TwoTone.RestartAlt,
                                    title = stringResource(R.string.tools_auto_soft_reboot_flash_title),
                                    description = stringResource(R.string.tools_auto_soft_reboot_flash_summary),
                                    checked = autoSoftRebootFlash,
                                    onCheckedChange = { checked ->
                                        autoSoftRebootFlash = checked
                                        settingsRepository.putBoolean("auto_soft_reboot_flash", checked)
                                    },
                                )
                            }
                            item(visible = homeState.systemStatus.isFullFeatured) {
                                SettingsBaseWidget(
                                    icon = Icons.TwoTone.RestartAlt,
                                    title = stringResource(R.string.reboot_soft),
                                    description = stringResource(R.string.tools_soft_reboot_now_summary),
                                    onClick = {
                                        scope.launch {
                                            val confirm = confirmDialog.awaitConfirm(
                                                title = softRebootTitle,
                                                content = softRebootConfirm,
                                                confirm = confirmText,
                                                dismiss = cancelText,
                                            )
                                            if (confirm == ConfirmResult.Confirmed) {
                                                rebootUseCase("soft_reboot")
                                            }
                                        }
                                    },
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}
