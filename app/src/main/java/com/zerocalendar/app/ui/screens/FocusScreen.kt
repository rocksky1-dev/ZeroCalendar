package com.zerocalendar.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.zerocalendar.app.data.model.FocusSessionEntity
import com.zerocalendar.app.ui.components.EmptyStateCard
import com.zerocalendar.app.ui.components.GlassCard
import com.zerocalendar.app.ui.components.GlassChip
import com.zerocalendar.app.ui.components.SectionHeader
import com.zerocalendar.app.ui.theme.LocalGlassTokens
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun FocusScreen(
    focusSessions: List<FocusSessionEntity>,
    onSessionComplete: (label: String, durationMinutes: Int, isBreak: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalGlassTokens.current
    var presetMinutes by remember { mutableIntStateOf(25) }
    var isBreak by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }

    val totalSeconds = (presetMinutes * 60).coerceAtLeast(1)
    val progress = secondsLeft.toFloat() / totalSeconds.toFloat()

    LaunchedEffect(isRunning, secondsLeft) {
        if (isRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        } else if (isRunning && secondsLeft == 0) {
            isRunning = false
            onSessionComplete(
                if (isBreak) "Break" else "Focus Session",
                presetMinutes,
                isBreak
            )
        }
    }

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    val todayMinutes = remember(focusSessions, today) {
        focusSessions.filter {
            !it.isBreak && Instant.ofEpochMilli(it.completedAtEpochMillis).atZone(zone).toLocalDate() == today
        }.sumOf { it.durationMinutes }
    }
    val todayCount = remember(focusSessions, today) {
        focusSessions.count {
            !it.isBreak && Instant.ofEpochMilli(it.completedAtEpochMillis).atZone(zone).toLocalDate() == today
        }
    }

    val mm = secondsLeft / 60
    val ss = secondsLeft % 60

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
                Text("Focus Mode", style = MaterialTheme.typography.headlineMedium, color = g.textPrimary)
            }
        }

        // Preset chips
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(25 to false, 5 to true, 15 to false, 45 to false).forEach { (mins, brk) ->
                    val label = if (brk) "${mins}m Break" else "${mins}m Focus"
                    GlassChip(
                        label = label,
                        selected = presetMinutes == mins && isBreak == brk,
                        onClick = {
                            isRunning = false
                            presetMinutes = mins
                            isBreak = brk
                            secondsLeft = mins * 60
                        }
                    )
                }
            }
        }

        // Timer ring card
        item {
            GlassCard(strong = true) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(210.dp)) {
                        Canvas(modifier = Modifier.size(210.dp)) {
                            drawArc(
                                color = g.divider,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = g.accent,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "%02d:%02d".format(mm, ss),
                                style = MaterialTheme.typography.displaySmall,
                                color = g.textPrimary
                            )
                            Text(
                                text = if (isBreak) "Break" else "Deep Focus",
                                style = MaterialTheme.typography.labelMedium,
                                color = g.textSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { isRunning = !isRunning }) {
                            Icon(if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRunning) "Pause" else "Start")
                        }
                        OutlinedButton(onClick = {
                            isRunning = false
                            secondsLeft = presetMinutes * 60
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Reset")
                        }
                    }
                }
            }
        }

        // Daily Focus Stats
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${todayMinutes}m", style = MaterialTheme.typography.headlineSmall, color = g.textPrimary)
                        Text("Focused today", style = MaterialTheme.typography.labelSmall, color = g.textSecondary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$todayCount", style = MaterialTheme.typography.headlineSmall, color = g.textPrimary)
                        Text("Sessions today", style = MaterialTheme.typography.labelSmall, color = g.textSecondary)
                    }
                }
            }
        }

        item { SectionHeader("History") }
        if (focusSessions.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No sessions yet",
                    subtitle = "Complete a focus or break session to track your history."
                )
            }
        } else {
            items(focusSessions.take(20)) { s ->
                val dt = Instant.ofEpochMilli(s.completedAtEpochMillis).atZone(zone)
                    .format(DateTimeFormatter.ofPattern("MMM d, HH:mm"))
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(s.label, style = MaterialTheme.typography.titleSmall, color = g.textPrimary)
                            Text(dt, style = MaterialTheme.typography.bodySmall, color = g.textSecondary)
                        }
                        Text("${s.durationMinutes} min", style = MaterialTheme.typography.titleSmall, color = g.accent)
                    }
                }
            }
        }
    }
}
