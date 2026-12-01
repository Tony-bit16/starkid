package com.fridge.dashboard.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fridge.core.R as CoreR
import com.fridge.core.io.DownloadFiles
import com.fridge.core.permission.NotificationPermissions
import com.fridge.dashboard.R
import com.fridge.dashboard.ui.model.DashboardExportResult
import com.fridge.dashboard.ui.screens.DashboardExportScreen
import com.fridge.dashboard.ui.screens.DashboardHomeScreen
import com.fridge.dashboard.ui.screens.DashboardHomeViewModel

/** 看板内部两个页面；本轮只有主页与导出页，不需要引入 Navigation 组件。 */
private enum class DashboardScreen {
    HOME,
    EXPORT,
}

/** 旧版 Android 存储权限被拒绝后的弹窗状态。 */
private data class StoragePermissionIssue(
    val canAskAgain: Boolean,
)

/**
 * 伴生看板 App 的内容骨架。
 *
 * 与主 App 完全独立：不共享代码、不共享进程，只通过 ContentProvider 数据契约通信。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardApp() {
    var screen by rememberSaveable { mutableStateOf(DashboardScreen.HOME) }
    var permissionIssue by remember { mutableStateOf<StoragePermissionIssue?>(null) }
    var openError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val activity = remember(context) { NotificationPermissions.findActivity(context) }
    val homeViewModel: DashboardHomeViewModel = viewModel(
        factory = DashboardHomeViewModel.factory(context),
    )
    val homeState by homeViewModel.state.collectAsStateWithLifecycle()
    val isRefreshing by homeViewModel.isRefreshing.collectAsStateWithLifecycle()
    val exportState by homeViewModel.exportState.collectAsStateWithLifecycle()

    // 打开导出文件统一走 core 工具：先探测查看器，没有则返回 false 由页面降级提示。
    val openCsv: (String) -> Boolean = { uriString ->
        DownloadFiles.openContentUri(
            context = context,
            uriString = uriString,
            mimeType = DownloadFiles.MIME_CSV,
            chooserTitle = context.getString(R.string.dashboard_open_csv),
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            homeViewModel.exportCsv()
        } else {
            val canAskAgain = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(
                    it,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                )
            } ?: false
            permissionIssue = StoragePermissionIssue(canAskAgain = canAskAgain)
        }
    }

    val requestExport = {
        val needsLegacyPermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED

        if (needsLegacyPermission) {
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            homeViewModel.exportCsv()
        }
    }

    // 导出页不是一级页面，系统返回键应回到看板主页。
    BackHandler(enabled = screen == DashboardScreen.EXPORT) {
        screen = DashboardScreen.HOME
    }

    val isHome = screen == DashboardScreen.HOME

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (isHome) R.string.dashboard_home_title else R.string.dashboard_export_title,
                        ),
                    )
                },
                navigationIcon = {
                    if (!isHome) {
                        TextButton(
                            onClick = { screen = DashboardScreen.HOME },
                            modifier = Modifier.padding(
                                start = dimensionResource(CoreR.dimen.fridge_space_4),
                            ),
                        ) {
                            Text(stringResource(R.string.dashboard_back))
                        }
                    }
                },
                actions = {
                    if (isHome) {
                        TextButton(
                            onClick = homeViewModel::refresh,
                            enabled = !isRefreshing,
                        ) {
                            Text(
                                if (isRefreshing) {
                                    stringResource(R.string.dashboard_refreshing)
                                } else {
                                    stringResource(R.string.dashboard_refresh)
                                },
                            )
                        }
                        TextButton(
                            onClick = { requestExport() },
                            enabled = !exportState.isExporting,
                        ) {
                            Text(
                                if (exportState.isExporting) {
                                    stringResource(R.string.dashboard_exporting)
                                } else {
                                    stringResource(R.string.dashboard_export)
                                },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { innerPadding ->
        when (screen) {
            DashboardScreen.HOME -> DashboardHomeScreen(
                state = homeState,
                onRetry = homeViewModel::retry,
                isRefreshing = isRefreshing,
                isExporting = exportState.isExporting,
                onExportClick = { requestExport() },
                onOpenExportPage = { screen = DashboardScreen.EXPORT },
                modifier = Modifier.padding(innerPadding),
            )

            DashboardScreen.EXPORT -> DashboardExportScreen(
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    permissionIssue?.let { issue ->
        AlertDialog(
            onDismissRequest = { permissionIssue = null },
            title = { Text(stringResource(R.string.dashboard_storage_title)) },
            text = {
                Text(
                    stringResource(
                        if (issue.canAskAgain) {
                            R.string.dashboard_storage_rationale
                        } else {
                            R.string.dashboard_storage_denied
                        },
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        permissionIssue = null
                        if (issue.canAskAgain) {
                            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        } else {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:${context.packageName}"),
                                ),
                            )
                        }
                    },
                ) {
                    Text(
                        stringResource(
                            if (issue.canAskAgain) {
                                R.string.dashboard_reapply
                            } else {
                                CoreR.string.common_go_settings
                            },
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { permissionIssue = null }) {
                    Text(stringResource(CoreR.string.common_cancel))
                }
            },
        )
    }

    exportState.result?.let { result ->
        when (result) {
            is DashboardExportResult.Success -> AlertDialog(
                onDismissRequest = { homeViewModel.clearExportResult() },
                title = { Text(stringResource(R.string.dashboard_export_success_title)) },
                text = { Text(stringResource(R.string.dashboard_saved_to, result.displayPath)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val opened = openCsv(result.contentUri)
                            homeViewModel.clearExportResult()
                            if (!opened) {
                                openError = context.getString(R.string.dashboard_open_failed_message)
                            }
                        },
                    ) {
                        Text(stringResource(R.string.dashboard_open_file))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { homeViewModel.clearExportResult() }) {
                        Text(stringResource(CoreR.string.common_close))
                    }
                },
            )

            is DashboardExportResult.Failure -> AlertDialog(
                onDismissRequest = { homeViewModel.clearExportResult() },
                title = { Text(stringResource(R.string.dashboard_export_failed_title)) },
                text = { Text(stringResource(result.messageRes)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            homeViewModel.clearExportResult()
                            requestExport()
                        },
                    ) {
                        Text(stringResource(CoreR.string.common_retry))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { homeViewModel.clearExportResult() }) {
                        Text(stringResource(CoreR.string.common_close))
                    }
                },
            )
        }
    }

    openError?.let { message ->
        AlertDialog(
            onDismissRequest = { openError = null },
            title = { Text(stringResource(R.string.dashboard_open_failed_title)) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { openError = null }) {
                    Text(stringResource(CoreR.string.common_got_it))
                }
            },
        )
    }
}
