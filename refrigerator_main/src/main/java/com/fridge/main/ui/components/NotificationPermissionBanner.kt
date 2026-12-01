package com.fridge.main.ui.components

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.fridge.core.R as CoreR
import com.fridge.core.permission.NotificationPermissions
import com.fridge.main.R
import com.fridge.main.notification.ExpiryNotifications

/**
 * 通知权限的申请与降级入口。
 *
 * 交互顺序：
 * 1. Android 13+ 首次进入食材库时展示说明弹窗；用户同意后才触发系统权限框；
 * 2. 系统拒绝后在弹窗里说明“到期提醒不可用”，并提供重试/去设置；
 * 3. 永久拒绝时保留页面顶部提示条，随时可去系统设置，不阻断食材管理。
 *
 * 页面顶部提示条只在权限不可用时出现；它不影响列表的加载/空/错误态。
 */
@Composable
fun NotificationPermissionBanner(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = NotificationPermissions.findActivity(context)
    val prefs = remember(context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    var granted by remember {
        mutableStateOf(
            NotificationPermissions.hasAccess(context, ExpiryNotifications.CHANNEL_ID),
        )
    }
    var systemRequested by remember {
        mutableStateOf(prefs.getBoolean(KEY_SYSTEM_REQUESTED, false))
    }
    var introShown by remember {
        mutableStateOf(prefs.getBoolean(KEY_INTRO_SHOWN, false))
    }
    var showIntro by remember { mutableStateOf(false) }
    var showDenied by remember { mutableStateOf(false) }
    var canAskAgain by remember { mutableStateOf(true) }

    fun persist(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    fun refreshPermissionState() {
        granted = NotificationPermissions.hasAccess(
            context,
            ExpiryNotifications.CHANNEL_ID,
        )
    }

    fun canShowSystemPrompt(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        // 权限已授予但 App/渠道通知被关闭时，系统权限框不会再出现，只能引导去设置。
        val permissionGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (permissionGranted) return false
        if (!systemRequested) return true
        return activity?.shouldShowRequestPermissionRationale(
            Manifest.permission.POST_NOTIFICATIONS,
        ) == true
    }

    fun openNotificationSettings() {
        NotificationPermissions.openSettings(context)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        refreshPermissionState()
        if (!isGranted) {
            canAskAgain = activity?.shouldShowRequestPermissionRationale(
                Manifest.permission.POST_NOTIFICATIONS,
            ) == true
            showDenied = true
        }
    }

    fun requestSystemPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            openNotificationSettings()
            return
        }
        systemRequested = true
        persist(KEY_SYSTEM_REQUESTED, true)
        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    // 首次进入只弹一次说明；之后由顶部提示条提供入口，避免反复打扰。
    LaunchedEffect(Unit) {
        if (!granted && !introShown && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            showIntro = true
        }
    }

    // 从系统设置返回时刷新；用户可能在设置里刚刚开启通知。
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshPermissionState()
    }

    if (granted) return

    Column(modifier = modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = dimensionResource(CoreR.dimen.fridge_space_16),
                    vertical = dimensionResource(CoreR.dimen.fridge_space_8),
                ),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
            ),
        ) {
            Row(
                modifier = Modifier.padding(
                    start = dimensionResource(CoreR.dimen.fridge_shape_medium),
                    end = dimensionResource(CoreR.dimen.fridge_shape_extra_small),
                    top = dimensionResource(CoreR.dimen.fridge_space_10),
                    bottom = dimensionResource(CoreR.dimen.fridge_space_10),
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(
                    dimensionResource(CoreR.dimen.fridge_space_8),
                ),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.notification_banner_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(R.string.notification_banner_message),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val canAsk = canShowSystemPrompt()
                TextButton(
                    onClick = {
                        if (canAsk) {
                            requestSystemPermission()
                        } else {
                            openNotificationSettings()
                        }
                    },
                ) {
                    Text(
                        stringResource(
                            if (canAsk) R.string.notification_banner_enable
                            else CoreR.string.common_go_settings,
                        ),
                    )
                }
            }
        }

        if (showIntro) {
            AlertDialog(
                onDismissRequest = { showIntro = false },
                title = { Text(stringResource(R.string.notification_rationale_title)) },
                text = {
                    Text(stringResource(R.string.notification_rationale_message))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showIntro = false
                            introShown = true
                            persist(KEY_INTRO_SHOWN, true)
                            requestSystemPermission()
                        },
                    ) {
                        Text(stringResource(R.string.notification_rationale_enable))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showIntro = false
                            introShown = true
                            persist(KEY_INTRO_SHOWN, true)
                        },
                    ) {
                        Text(stringResource(R.string.notification_rationale_later))
                    }
                },
            )
        }

        if (showDenied) {
            AlertDialog(
                onDismissRequest = { showDenied = false },
                title = { Text(stringResource(R.string.notification_denied_title)) },
                text = {
                    Text(
                        stringResource(
                            if (canAskAgain) R.string.notification_denied_message_ask_again
                            else R.string.notification_denied_message_go_settings,
                        ),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDenied = false
                            if (canAskAgain) {
                                requestSystemPermission()
                            } else {
                                openNotificationSettings()
                            }
                        },
                    ) {
                        Text(
                            stringResource(
                                if (canAskAgain) R.string.notification_denied_ask_again
                                else CoreR.string.common_go_settings,
                            ),
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDenied = false }) {
                        Text(stringResource(R.string.notification_denied_later))
                    }
                },
            )
        }
    }
}

private const val PREFS_NAME = "notification_permission"
private const val KEY_INTRO_SHOWN = "intro_shown"
private const val KEY_SYSTEM_REQUESTED = "system_requested"
