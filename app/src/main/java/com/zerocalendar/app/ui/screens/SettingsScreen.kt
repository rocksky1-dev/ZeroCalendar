package com.zerocalendar.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.zerocalendar.app.data.model.ThemeMode
import com.zerocalendar.app.data.preferences.UserPrefs
import com.zerocalendar.app.ui.components.GlassCard
import com.zerocalendar.app.ui.components.GlassChip
import com.zerocalendar.app.ui.theme.LocalGlassTokens
import kotlinx.coroutines.launch
import java.time.DayOfWeek

@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetWeekStartDay: (DayOfWeek) -> Unit,
    onSetDefaultReminderMinutes: (Int) -> Unit,
    onExportBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onExportIcs: suspend () -> String
) {
    val g = LocalGlassTokens.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var restoreInput by remember { mutableStateOf("") }
    var showRestoreBox by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.displaySmall, color = g.textPrimary)
        }

        // Theme
        item {
            GlassCard {
                Text("Appearance", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        GlassChip(
                            label = mode.label,
                            selected = prefs.themeMode == mode,
                            onClick = { onSetThemeMode(mode) }
                        )
                    }
                }
            }
        }

        // Notifications
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notifications", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                        Text(
                            "Event, task, and focus reminders",
                            style = MaterialTheme.typography.bodySmall,
                            color = g.textSecondary
                        )
                    }
                    Switch(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = onSetNotificationsEnabled
                    )
                }
            }
        }

        // Week starting day
        item {
            GlassCard {
                Text("Week Starts On", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(DayOfWeek.MONDAY to "Monday", DayOfWeek.SUNDAY to "Sunday", DayOfWeek.SATURDAY to "Saturday")
                        .forEach { (day, label) ->
                            GlassChip(
                                label = label,
                                selected = prefs.weekStartDay == day,
                                onClick = { onSetWeekStartDay(day) }
                            )
                        }
                }
            }
        }

        // Default reminder
        item {
            GlassCard {
                Text("Default Reminder", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "At time", 10 to "10m", 15 to "15m", 30 to "30m", 60 to "1h").forEach { (mins, label) ->
                        GlassChip(
                            label = label,
                            selected = prefs.defaultReminderMinutes == mins,
                            onClick = { onSetDefaultReminderMinutes(mins) }
                        )
                    }
                }
            }
        }

        // Backup & Restore / Export
        item {
            GlassCard {
                Text("Data & Export", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                val json = onExportBackupJson()
                                clipboard.setText(AnnotatedString(json))
                                backupMessage = "JSON backup copied to clipboard"
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Backup JSON") }
                    OutlinedButton(
                        onClick = { showRestoreBox = !showRestoreBox },
                        modifier = Modifier.weight(1f)
                    ) { Text("Restore") }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val ics = onExportIcs()
                            clipboard.setText(AnnotatedString(ics))
                            backupMessage = "Calendar (.ics) copied to clipboard"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Export Calendar (.ics)") }

                backupMessage?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = g.accent)
                }

                if (showRestoreBox) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = restoreInput,
                        onValueChange = { restoreInput = it },
                        label = { Text("Paste JSON backup") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onRestoreBackupJson(restoreInput)
                            restoreInput = ""
                            showRestoreBox = false
                        },
                        enabled = restoreInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Apply Backup") }
                }
            }
        }

        // About
        item {
            GlassCard {
                Text("About Zero Calendar", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                Spacer(Modifier.height(6.dp))
                Text("Your Time. Your Control.", style = MaterialTheme.typography.bodyMedium, color = g.accent)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Version 1.0.0 • Offline-first private calendar, tasks, focus timer, and analytics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = g.textSecondary
                )
            }
        }
    }
}
