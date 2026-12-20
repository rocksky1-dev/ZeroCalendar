package com.zerocalendar.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zerocalendar.app.data.model.Categories
import com.zerocalendar.app.data.model.EventColors
import com.zerocalendar.app.data.model.EventEntity
import com.zerocalendar.app.data.model.RepeatRule
import com.zerocalendar.app.ui.components.ColorPickerRow
import com.zerocalendar.app.ui.components.GlassChip
import com.zerocalendar.app.ui.theme.LocalGlassTokens
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEventSheet(
    initialEvent: EventEntity?,
    defaultDate: LocalDate,
    defaultReminderMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (EventEntity) -> Unit,
    onDelete: ((EventEntity) -> Unit)? = null
) {
    val g = LocalGlassTokens.current
    val zone = ZoneId.systemDefault()
    val initStart = initialEvent?.let { Instant.ofEpochMilli(it.startEpochMillis).atZone(zone) }
    val initEnd = initialEvent?.let { Instant.ofEpochMilli(it.endEpochMillis).atZone(zone) }

    var title by remember { mutableStateOf(initialEvent?.title ?: "") }
    var description by remember { mutableStateOf(initialEvent?.description ?: "") }
    var location by remember { mutableStateOf(initialEvent?.location ?: "") }
    var isAllDay by remember { mutableStateOf(initialEvent?.isAllDay ?: false) }
    var date by remember { mutableStateOf(initStart?.toLocalDate() ?: defaultDate) }
    var startHour by remember { mutableIntStateOf(initStart?.hour ?: 9) }
    var startMinute by remember { mutableIntStateOf(initStart?.minute ?: 0) }
    var endHour by remember { mutableIntStateOf(initEnd?.hour ?: 10) }
    var endMinute by remember { mutableIntStateOf(initEnd?.minute ?: 0) }
    var colorHex by remember { mutableLongStateOf(initialEvent?.colorHex ?: EventColors.palette.first()) }
    var category by remember { mutableStateOf(initialEvent?.category ?: Categories.events.first()) }
    var repeatRule by remember {
        mutableStateOf(
            runCatching { RepeatRule.valueOf(initialEvent?.repeatRule ?: RepeatRule.NONE.name) }
                .getOrDefault(RepeatRule.NONE)
        )
    }
    var reminderMinutes by remember {
        mutableIntStateOf(initialEvent?.reminderMinutesBefore ?: defaultReminderMinutes)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val reminderOptions = listOf(-1 to "None", 0 to "At time", 10 to "10m", 15 to "15m", 30 to "30m", 60 to "1h")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = g.surfaceGlassStrong
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (initialEvent == null) "New Event" else "Edit Event",
                    style = MaterialTheme.typography.headlineSmall,
                    color = g.textPrimary
                )
                if (initialEvent != null && onDelete != null) {
                    IconButton(onClick = { onDelete(initialEvent); onDismiss() }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete event",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Location") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Date", style = MaterialTheme.typography.titleSmall, color = g.textPrimary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { date = date.minusDays(1) }) { Text("Prev") }
                    Text(
                        text = date.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
                        style = MaterialTheme.typography.bodyMedium,
                        color = g.accent
                    )
                    TextButton(onClick = { date = date.plusDays(1) }) { Text("Next") }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("All-day event", style = MaterialTheme.typography.bodyMedium, color = g.textPrimary)
                Switch(checked = isAllDay, onCheckedChange = { isAllDay = it })
            }

            if (!isAllDay) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Start", style = MaterialTheme.typography.labelSmall, color = g.textSecondary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = {
                                val t = LocalTime.of(startHour, startMinute).minusMinutes(30)
                                startHour = t.hour; startMinute = t.minute
                            }) { Text("-") }
                            Text(
                                text = "%02d:%02d".format(startHour, startMinute),
                                style = MaterialTheme.typography.titleSmall,
                                color = g.textPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            OutlinedButton(onClick = {
                                val t = LocalTime.of(startHour, startMinute).plusMinutes(30)
                                startHour = t.hour; startMinute = t.minute
                            }) { Text("+") }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("End", style = MaterialTheme.typography.labelSmall, color = g.textSecondary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = {
                                val t = LocalTime.of(endHour, endMinute).minusMinutes(30)
                                endHour = t.hour; endMinute = t.minute
                            }) { Text("-") }
                            Text(
                                text = "%02d:%02d".format(endHour, endMinute),
                                style = MaterialTheme.typography.titleSmall,
                                color = g.textPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            OutlinedButton(onClick = {
                                val t = LocalTime.of(endHour, endMinute).plusMinutes(30)
                                endHour = t.hour; endMinute = t.minute
                            }) { Text("+") }
                        }
                    }
                }
            }

            Text("Color", style = MaterialTheme.typography.titleSmall, color = g.textPrimary)
            ColorPickerRow(
                colors = EventColors.palette,
                selectedColor = colorHex,
                onSelect = { colorHex = it }
            )

            Text("Category", style = MaterialTheme.typography.titleSmall, color = g.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Categories.events.take(4).forEach { cat ->
                    GlassChip(label = cat, selected = category == cat, onClick = { category = cat })
                }
            }

            Text("Repeat", style = MaterialTheme.typography.titleSmall, color = g.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(RepeatRule.NONE, RepeatRule.DAILY, RepeatRule.WEEKLY, RepeatRule.MONTHLY).forEach { rule ->
                    GlassChip(
                        label = if (rule == RepeatRule.NONE) "Never" else rule.label,
                        selected = repeatRule == rule,
                        onClick = { repeatRule = rule }
                    )
                }
            }
            if (repeatRule == RepeatRule.YEARLY || repeatRule == RepeatRule.NONE) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassChip(
                        label = RepeatRule.YEARLY.label,
                        selected = repeatRule == RepeatRule.YEARLY,
                        onClick = { repeatRule = RepeatRule.YEARLY }
                    )
                }
            }

            Text("Reminder", style = MaterialTheme.typography.titleSmall, color = g.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                reminderOptions.take(4).forEach { (mins, label) ->
                    GlassChip(label = label, selected = reminderMinutes == mins, onClick = { reminderMinutes = mins })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                reminderOptions.drop(4).forEach { (mins, label) ->
                    GlassChip(label = label, selected = reminderMinutes == mins, onClick = { reminderMinutes = mins })
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isEmpty()) return@Button
                    val startMillis = if (isAllDay) {
                        date.atStartOfDay(zone).toInstant().toEpochMilli()
                    } else {
                        date.atTime(startHour, startMinute).atZone(zone).toInstant().toEpochMilli()
                    }
                    val endMillis = if (isAllDay) {
                        date.atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
                    } else {
                        val candidate = date.atTime(endHour, endMinute).atZone(zone).toInstant().toEpochMilli()
                        if (candidate <= startMillis) startMillis + 3600_000L else candidate
                    }
                    onSave(
                        EventEntity(
                            id = initialEvent?.id ?: 0L,
                            title = trimmed,
                            description = description.trim(),
                            startEpochMillis = startMillis,
                            endEpochMillis = endMillis,
                            isAllDay = isAllDay,
                            location = location.trim(),
                            colorHex = colorHex,
                            category = category,
                            repeatRule = repeatRule.name,
                            reminderMinutesBefore = reminderMinutes
                        )
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (initialEvent == null) "Save Event" else "Update Event")
            }
        }
    }
}
