package com.zerocalendar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.zerocalendar.app.data.model.EventEntity
import com.zerocalendar.app.data.model.FocusSessionEntity
import com.zerocalendar.app.data.model.TaskEntity
import com.zerocalendar.app.ui.components.GlassCard
import com.zerocalendar.app.ui.theme.LocalGlassTokens
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun AnalyticsScreen(
    events: List<EventEntity>,
    tasks: List<TaskEntity>,
    focusSessions: List<FocusSessionEntity>,
    onBack: () -> Unit
) {
    val g = LocalGlassTokens.current
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()

    val completedTasks = remember(tasks) { tasks.count { it.isCompleted } }
    val totalTasks = tasks.size
    val taskRate = if (totalTasks == 0) 0f else completedTasks.toFloat() / totalTasks.toFloat()
    val totalFocusMinutes = remember(focusSessions) {
        focusSessions.filter { !it.isBreak }.sumOf { it.durationMinutes }
    }

    val last7Days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
    val weeklyActivity = remember(last7Days, tasks, focusSessions, events) {
        last7Days.map { day ->
            val tCount = tasks.count {
                it.completedAt != null && Instant.ofEpochMilli(it.completedAt).atZone(zone).toLocalDate() == day
            }
            val eCount = events.count {
                Instant.ofEpochMilli(it.startEpochMillis).atZone(zone).toLocalDate() == day
            }
            val fCount = focusSessions.count {
                !it.isBreak && Instant.ofEpochMilli(it.completedAtEpochMillis).atZone(zone).toLocalDate() == day
            }
            day to (tCount + eCount + fCount)
        }
    }
    val maxBar = (weeklyActivity.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = g.textPrimary)
                }
                Text("Analytics", style = MaterialTheme.typography.headlineMedium, color = g.textPrimary)
            }
        }

        // Top KPI cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(modifier = Modifier.weight(1f), strong = true) {
                    Text("$completedTasks", style = MaterialTheme.typography.displaySmall, color = g.textPrimary)
                    Text("Tasks completed", style = MaterialTheme.typography.labelSmall, color = g.textSecondary)
                }
                GlassCard(modifier = Modifier.weight(1f), strong = true) {
                    Text("${totalFocusMinutes}m", style = MaterialTheme.typography.displaySmall, color = g.textPrimary)
                    Text("Total focus time", style = MaterialTheme.typography.labelSmall, color = g.textSecondary)
                }
            }
        }

        // Weekly productivity bar chart
        item {
            GlassCard {
                Text("Weekly Activity", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Events, completed tasks, and focus sessions",
                    style = MaterialTheme.typography.bodySmall,
                    color = g.textSecondary
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    weeklyActivity.forEach { (day, count) ->
                        val ratio = count.toFloat() / maxBar.toFloat()
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height((ratio * 84f).coerceAtLeast(6f).dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (count > 0) g.accent else g.divider)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(1),
                                style = MaterialTheme.typography.labelSmall,
                                color = g.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Daily progress
        item {
            GlassCard {
                Text("Task Completion Rate", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { taskRate },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = g.accent,
                    trackColor = g.divider,
                    strokeCap = StrokeCap.Round
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${(taskRate * 100).toInt()}% ($completedTasks of $totalTasks tasks completed)",
                    style = MaterialTheme.typography.bodySmall,
                    color = g.textSecondary
                )
            }
        }

        // Monthly activity summary
        item {
            val monthEvents = remember(events, today) {
                events.count {
                    val d = Instant.ofEpochMilli(it.startEpochMillis).atZone(zone).toLocalDate()
                    d.year == today.year && d.month == today.month
                }
            }
            GlassCard {
                Text("This Month", style = MaterialTheme.typography.titleMedium, color = g.textPrimary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Events created", style = MaterialTheme.typography.bodyMedium, color = g.textSecondary)
                    Text("$monthEvents", style = MaterialTheme.typography.titleSmall, color = g.textPrimary)
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Focus sessions", style = MaterialTheme.typography.bodyMedium, color = g.textSecondary)
                    Text("${focusSessions.count { !it.isBreak }}", style = MaterialTheme.typography.titleSmall, color = g.textPrimary)
                }
            }
        }
    }
}
