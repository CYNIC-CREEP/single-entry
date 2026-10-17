package icu.freefeng.singleentry.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import icu.freefeng.singleentry.ui.SettingsScaffold as Scaffold
import icu.freefeng.singleentry.ui.plus
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
        topBar = {
            TopAppBar(
                title = { Text("记账提醒", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, top = 8.dp, end = 18.dp, bottom = 120.dp) + padding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SettingsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AccessTime, null, tint = MaterialTheme.colorScheme.primary)
                        Text("开启提醒", modifier = Modifier.weight(1f).padding(horizontal = 11.dp), fontWeight = FontWeight.SemiBold)
                        Switch(
                            checked = preferences.dailyReminderEnabled,
                            onCheckedChange = { enabled ->
                                onPreferencesChanged(preferences.copy(dailyReminderEnabled = enabled))
                            }
                        )
                    }
                }
            }
            if (preferences.dailyReminderEnabled) {
                item {
                    SettingsCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("每日提醒时间", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = { showTimePicker = true }) {
                                Text("%02d:%02d".format(preferences.dailyReminderHour, preferences.dailyReminderMinute))
                            }
                        }
                    }
                }
                if (!exactAlarmsAvailable) {
                    item {
                        SettingsCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text("允许准时提醒", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "未授权时系统仍会安排提醒，但可能因省电策略延迟。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = onRequestExactAlarms) { Text("去开启") }
                            }
                        }
                    }
                }
                item {
                    Text(
                        "应用启动、手机重启或系统时间变化后都会自动恢复提醒；省电策略可能带来少量延迟。",
                        modifier = Modifier.padding(horizontal = 4.dp),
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
