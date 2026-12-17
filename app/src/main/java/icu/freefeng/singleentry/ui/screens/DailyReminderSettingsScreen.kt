package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.plus
import icu.freefeng.singleentry.ui.ledgerPagePadding
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import icu.freefeng.singleentry.data.AppPreferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DailyReminderSettingsScreen(
    preferences: AppPreferences,
    exactAlarmsAvailable: Boolean,
    onRequestExactAlarms: () -> Unit,
    onPreferencesChanged: (AppPreferences) -> Unit,
    onBack: () -> Unit
) {
    var showTimePicker by remember { mutableStateOf(false) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { SettingsTopBar("记账提醒", onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = ledgerPagePadding(bottom = 120.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(SettingsGroupGap)
        ) {
            item {
                SettingsCard {
                    SettingsRowContent(
                        icon = Icons.Rounded.Notifications,
                        title = "开启提醒",
                        modifier = Modifier.semantics {
                            role = Role.Switch
                            toggleableState = ToggleableState(preferences.dailyReminderEnabled)
                        },
                        onClick = {
                            onPreferencesChanged(preferences.copy(dailyReminderEnabled = !preferences.dailyReminderEnabled))
                        }
                    ) {
                        Switch(checked = preferences.dailyReminderEnabled, onCheckedChange = null)
                    }
                    if (preferences.dailyReminderEnabled) {
                        SettingsDivider()
                        SettingsRowContent(
                            icon = Icons.Rounded.Schedule,
                            title = "每日提醒时间",
                            subtitle = "%02d:%02d".format(preferences.dailyReminderHour, preferences.dailyReminderMinute),
                            onClick = { showTimePicker = true }
                        )
                    }
                }
            }
            if (preferences.dailyReminderEnabled) {
                if (!exactAlarmsAvailable) {
                    item {
                        SettingsCard {
                            SettingsRowContent(
                                icon = Icons.Rounded.Alarm,
                                title = "允许准时提醒",
                                subtitle = "前往系统设置授权，减少省电策略造成的延迟。",
                                onClick = onRequestExactAlarms
                            )
                        }
                    }
                }
                item {
                    Text(
                        "应用启动、手机重启或系统时间变化后，提醒会自动恢复。",
                        modifier = Modifier.padding(horizontal = 12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(
            initialHour = preferences.dailyReminderHour,
            initialMinute = preferences.dailyReminderMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("每日提醒时间") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    onPreferencesChanged(preferences.copy(dailyReminderHour = state.hour, dailyReminderMinute = state.minute))
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("取消") } }
        )
    }
}
