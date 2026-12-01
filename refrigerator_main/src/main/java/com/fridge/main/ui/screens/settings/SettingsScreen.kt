package com.fridge.main.ui.screens.settings

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.fridge.core.R as CoreR
import com.fridge.core.permission.NotificationPermissions
import com.fridge.main.R
import com.fridge.main.data.settings.AppSettings
import com.fridge.main.notification.ExpiryNotifications
import com.fridge.main.ui.common.ScreenStateContent
import com.fridge.main.ui.common.UiState
import com.fridge.main.ui.components.SectionCard

/**
 * 设置页。
 *
 * 页面只负责展示与收集用户操作，配置读取/写入、WorkManager 重排都在 ViewModel 中完成。
 * 通知权限属于系统状态，进入页面和从系统设置返回时重新检查，避免展示过期状态。
 */
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onRetry: () -> Unit,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onAboutClick: () -> Unit,
    onConsumeMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.message) {
        val message = uiState.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onConsumeMessage()
    }

    Box(modifier = modifier.fillMaxSize()) {
        ScreenStateContent(
            state = uiState.content,
            onRetry = onRetry,
            emptyTitle = stringResource(R.string.settings_empty_title),
            emptyMessage = stringResource(R.string.settings_empty_message),
            modifier = Modifier.fillMaxSize(),
        ) { settings ->
            SettingsContent(
                settings = settings,
                isSaving = uiState.isSaving,
                onUpdate = onUpdate,
                onAboutClick = onAboutClick,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(dimensionResource(CoreR.dimen.fridge_screen_padding)),
        )
    }
}

@Composable
private fun SettingsContent(
    settings: AppSettings,
    isSaving: Boolean,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onAboutClick: () -> Unit,
) {
    val context = LocalContext.current
    fun hasNotificationAccess(): Boolean =
        NotificationPermissions.hasAccess(context, ExpiryNotifications.CHANNEL_ID)

    val canPostNotifications = remember(context) { hasNotificationAccess() }
    var notificationAccess by remember { mutableStateOf(canPostNotifications) }

    // 从系统设置返回后刷新；用户可能在设置里刚打开/关闭了通知。
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationAccess = hasNotificationAccess()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(dimensionResource(CoreR.dimen.fridge_screen_padding)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_12)),
    ) {
        item {
            NotificationAccessCard(
                granted = notificationAccess,
                onOpenSettings = { NotificationPermissions.openSettings(context) },
            )
        }

        item {
            SectionCard(title = stringResource(R.string.settings_section_reminder)) {
                ReminderDaysRow(settings = settings, isSaving = isSaving, onUpdate = onUpdate)
                ReminderTimeRow(settings = settings, isSaving = isSaving, onUpdate = onUpdate)
                Text(
                    text = stringResource(R.string.settings_reminder_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SectionCard(title = stringResource(R.string.settings_section_notification)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(
                        dimensionResource(CoreR.dimen.fridge_space_12),
                    ),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.settings_notification_toggle),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(R.string.settings_notification_toggle_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdate { it.copy(notificationsEnabled = enabled) }
                        },
                        enabled = !isSaving,
                    )
                }
            }
        }

        item {
            SectionCard(title = stringResource(CoreR.string.common_about)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onAboutClick)
                        .padding(vertical = dimensionResource(CoreR.dimen.fridge_space_4)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.settings_about_entry),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(R.string.settings_about_entry_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        stringResource(R.string.settings_about_view),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.settings_datastore_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = dimensionResource(CoreR.dimen.fridge_space_4),
                    vertical = dimensionResource(CoreR.dimen.fridge_space_8),
                ),
            )
        }
    }
}

@Composable
private fun NotificationAccessCard(
    granted: Boolean,
    onOpenSettings: () -> Unit,
) {
    SectionCard(title = stringResource(R.string.settings_section_permission)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (granted) R.string.settings_permission_granted
                        else R.string.settings_permission_denied,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (granted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
                Text(
                    text = stringResource(
                        if (granted) R.string.settings_permission_granted_note
                        else R.string.settings_permission_denied_note,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!granted) {
                TextButton(onClick = onOpenSettings) {
                    Text(stringResource(CoreR.string.common_go_settings))
                }
            }
        }
    }
}

@Composable
private fun ReminderDaysRow(
    settings: AppSettings,
    isSaving: Boolean,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.settings_reminder_days_title),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(
                    R.string.settings_reminder_days_range,
                    AppSettings.MIN_REMINDER_DAYS,
                    AppSettings.MAX_REMINDER_DAYS,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = {
                    onUpdate { it.copy(reminderDays = it.reminderDays - 1) }
                },
                enabled = !isSaving && settings.reminderDays > AppSettings.MIN_REMINDER_DAYS,
            ) {
                Text(stringResource(R.string.settings_decrease))
            }
            Text(
                text = stringResource(R.string.settings_reminder_days_value, settings.reminderDays),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            TextButton(
                onClick = {
                    onUpdate { it.copy(reminderDays = it.reminderDays + 1) }
                },
                enabled = !isSaving && settings.reminderDays < AppSettings.MAX_REMINDER_DAYS,
            ) {
                Text(stringResource(R.string.settings_increase))
            }
        }
    }
}

@Composable
private fun ReminderTimeRow(
    settings: AppSettings,
    isSaving: Boolean,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
) {
    val context = LocalContext.current
    val label = "%02d:%02d".format(settings.reminderHour, settings.reminderMinute)

    fun showTimePicker() {
        TimePickerDialog(
            context,
            { _, hour, minute ->
                onUpdate { it.copy(reminderHour = hour, reminderMinute = minute) }
            },
            settings.reminderHour,
            settings.reminderMinute,
            DateFormat.is24HourFormat(context),
        ).show()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isSaving) { showTimePicker() }
            .padding(vertical = dimensionResource(CoreR.dimen.fridge_space_4)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.settings_reminder_time_title),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.settings_reminder_time_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
