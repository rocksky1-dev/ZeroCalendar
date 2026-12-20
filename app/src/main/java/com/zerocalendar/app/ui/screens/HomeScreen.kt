package com.zerocalendar.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.zerocalendar.app.data.model.EventEntity
import com.zerocalendar.app.data.model.FocusSessionEntity
import com.zerocalendar.app.data.model.TaskEntity
import com.zerocalendar.app.ui.components.EmptyStateCard
import com.zerocalendar.app.ui.components.EventColorDot
import com.zerocalendar.app.ui.components.GlassCard
import com.zerocalendar.app.ui.components.MiniMonthCalendar
import com.zerocalendar.app.ui.components.SectionHeader
import com.zerocalendar.app.ui.theme.LocalGlassTokens
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    events: List<EventEntity>,
    tasks: List<TaskEntity>,
    focusSessions: List<FocusSessionEntity>,
    selectedDate: LocalDate,
    weekStartDay: DayOfWeek,
    onSelectDate: (LocalDate) -> Unit,
    onQuickAddEvent: () -> Unit,
    onEditEvent: (EventEntity) -> Unit,
    onOpenAgenda: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenTasks: () -> Unit,
    expandEvents: (LocalDate, LocalDate) -> List<com.zerocalendar.app.data.model.EventOccurrence>
) {
    val g = LocalGlassTokens.current
    val today = LocalDate.now()
    val hour = LocalTime.now().hour
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }

    val month = YearMonth.from(today)
    val monthOccurrences = remember(events, month) {
        expandEvents(month.atDay(1), month.atEndOfMonth())
    }
    val eventDots = remember(monthOccurrences) {
        monthOccurrences.groupBy({ it.date }, { it.event.colorHex })
    }
    val todayEvents = remember(monthOccurrences, today) {
        monthOccurrences.filter { it.date == today }
    }
    val upcomingEvents = remember(events, today) {
        expandEvents(today.plusDays(1), today.plusDays(14)).take(5)
    }

    val totalTasks = tasks.size
    val completedTasks = tasks.count { it.isCompleted }
    val taskProgress = if (totalTasks == 0) 0f else completedTasks.toFloat() / totalTasks.toFloat()

    val zone = ZoneId.systemDefault()
    val todayFocusMinutes = remember(focusSessions, today) {
        focusSessions.filter {
            !it.isBreak && Instant.ofEpochMilli(it.completedAtEpochMillis).atZone(zone).toLocalDate() == today
        }.sumOf { it.durationMinutes }
    }

    val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = g.textSecondary
                    )
                    Text(
                        text = today.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                        style = MaterialTheme.typography.displaySmall,
                        color = g.textPrimary
                    )
                }
                Button(onClick = onQuickAddEvent) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Event")
                }
            }
        }

        // Daily Productivity Summary
        item {
            GlassCard(strong = true) {
                Text(
                    text = "Daily Summary",
                    style = MaterialTheme.typography.labelMedium,
                    color = g.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SummaryStat("Events", todayEvents.size.toString())
                    SummaryStat("Tasks Done", "$completedTasks/$totalTasks")
                    SummaryStat("Focus", "${todayFocusMinutes}m")
                }
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { taskProgress },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = g.accent,
                    trackColor = g.divider,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        // Quick Module Shortcuts: Agenda, Focus, Analytics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShortcutCard("Agenda", Icons.Rounded.ViewAgenda, Modifier.weight(1f), onOpenAgenda)
                ShortcutCard("Focus", Icons.Rounded.Timer, Modifier.weight(1f), onOpenFocus)
                ShortcutCard("Analytics", Icons.Rounded.BarChart, Modifier.weight(1f), onOpenAnalytics)
            }
        }

        // Mini Monthly Calendar
        item {
            GlassCard {
                Text(
                    text = month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                    style = MaterialTheme.typography.titleMedium,
                    color = g.textPrimary
                )
                Spacer(Modifier.height(10.dp))
                MiniMonthCalendar(
                    yearMonth = month,
                    selectedDate = selectedDate,
                    eventDates = eventDots,
                    weekStartDay = weekStartDay,
                    onSelectDate = onSelectDate
                )
            }
        }

        // Today's Events
        item {
            SectionHeader(
                title = "Today's Events",
                actionText = "Tasks",
                onAction = onOpenTasks
            )
        }
        if (todayEvents.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Clear schedule today",
                    subtitle = "Tap + Event to plan your day."
                )
            }
        } else {
            items(todayEvents) { occ ->
                GlassCard(onClick = { onEditEvent(occ.event) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EventColorDot(occ.event.colorHex, size = 12.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = occ.event.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = g.textPrimary
                            )
                            Text(
                                text = if (occ.event.isAllDay) "All day"
                                else "${occ.startTime.format(timeFmt)} – ${occ.endTime.format(timeFmt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = g.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Upcoming Timeline
        item {
            SectionHeader(
                title = "Upcoming",
                actionText = "See all",
                onAction = onOpenAgenda
            )
        }
        if (upcomingEvents.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No upcoming events",
                    subtitle = "Events scheduled in the next 14 days appear here."
                )
            }
        } else {
            items(upcomingEvents) { occ ->
                GlassCard(onClick = { onEditEvent(occ.event) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EventColorDot(occ.event.colorHex)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = occ.event.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = g.textPrimary
                            )
                            Text(
                                text = "${occ.date.format(DateTimeFormatter.ofPattern("EEE, MMM d"))} • " +
                                    if (occ.event.isAllDay) "All day" else occ.startTime.format(timeFmt),
                                style = MaterialTheme.typography.bodySmall,
                                color = g.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String) {
    val g = LocalGlassTokens.current
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = g.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = g.textSecondary
        )
    }
}

@Composable
private fun ShortcutCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val g = LocalGlassTokens.current
    GlassCard(modifier = modifier, cornerRadius = 20.dp, onClick = onClick) {
        Icon(icon, contentDescription = title, tint = g.accent)
        Spacer(Modifier.height(6.dp))
        Text(title, style = MaterialTheme.typography.labelMedium, color = g.textPrimary)
    }
}
