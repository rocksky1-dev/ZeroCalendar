package com.zerocalendar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zerocalendar.app.data.model.EventEntity
import com.zerocalendar.app.data.model.EventOccurrence
import com.zerocalendar.app.ui.components.EmptyStateCard
import com.zerocalendar.app.ui.components.EventColorDot
import com.zerocalendar.app.ui.components.GlassCard
import com.zerocalendar.app.ui.components.GlassChip
import com.zerocalendar.app.ui.components.MiniMonthCalendar
import com.zerocalendar.app.ui.theme.LocalGlassTokens
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private enum class CalendarViewMode(val label: String) {
    MONTH("Month"), WEEK("Week"), DAY("Day"), YEAR("Year")
}

@Composable
fun CalendarScreen(
    events: List<EventEntity>,
    selectedDate: LocalDate,
    weekStartDay: DayOfWeek,
    onSelectDate: (LocalDate) -> Unit,
    onEditEvent: (EventEntity) -> Unit,
    expandEvents: (LocalDate, LocalDate) -> List<EventOccurrence>
) {
    val g = LocalGlassTokens.current
    var mode by remember { mutableStateOf(CalendarViewMode.MONTH) }
    var displayMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }
    val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    val rangeStart = when (mode) {
        CalendarViewMode.YEAR -> LocalDate.of(displayMonth.year, 1, 1)
        CalendarViewMode.MONTH -> displayMonth.atDay(1)
        CalendarViewMode.WEEK -> selectedDate.minusDays(((selectedDate.dayOfWeek.value - weekStartDay.value) + 7) % 7L)
        CalendarViewMode.DAY -> selectedDate
    }
    val rangeEnd = when (mode) {
        CalendarViewMode.YEAR -> LocalDate.of(displayMonth.year, 12, 31)
        CalendarViewMode.MONTH -> displayMonth.atEndOfMonth()
        CalendarViewMode.WEEK -> rangeStart.plusDays(6)
        CalendarViewMode.DAY -> selectedDate
    }

    val occurrences = remember(events, rangeStart, rangeEnd) {
        expandEvents(rangeStart, rangeEnd)
    }
    val dots = remember(occurrences) {
        occurrences.groupBy({ it.date }, { it.event.colorHex })
    }
    val selectedDayEvents = remember(occurrences, selectedDate) {
        occurrences.filter { it.date == selectedDate }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Calendar",
                style = MaterialTheme.typography.displaySmall,
                color = g.textPrimary
            )
        }

        // View mode selector
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CalendarViewMode.entries.forEach { m ->
                    GlassChip(
                        label = m.label,
                        selected = mode == m,
                        onClick = { mode = m }
                    )
                }
            }
        }

        // Period navigation bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = {
                    when (mode) {
                        CalendarViewMode.MONTH -> displayMonth = displayMonth.minusMonths(1)
                        CalendarViewMode.YEAR -> displayMonth = displayMonth.minusYears(1)
                        CalendarViewMode.WEEK -> onSelectDate(selectedDate.minusWeeks(1))
                        CalendarViewMode.DAY -> onSelectDate(selectedDate.minusDays(1))
                    }
                }) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous", tint = g.textPrimary)
                }
                Text(
                    text = when (mode) {
                        CalendarViewMode.MONTH -> displayMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
                        CalendarViewMode.YEAR -> displayMonth.year.toString()
                        CalendarViewMode.WEEK -> "${rangeStart.format(DateTimeFormatter.ofPattern("MMM d"))} – ${rangeEnd.format(DateTimeFormatter.ofPattern("MMM d"))}"
                        CalendarViewMode.DAY -> selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy"))
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = g.textPrimary
                )
                IconButton(onClick = {
                    when (mode) {
                        CalendarViewMode.MONTH -> displayMonth = displayMonth.plusMonths(1)
                        CalendarViewMode.YEAR -> displayMonth = displayMonth.plusYears(1)
                        CalendarViewMode.WEEK -> onSelectDate(selectedDate.plusWeeks(1))
                        CalendarViewMode.DAY -> onSelectDate(selectedDate.plusDays(1))
                    }
                }) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = g.textPrimary)
                }
            }
        }

        when (mode) {
            CalendarViewMode.MONTH -> {
                item {
                    GlassCard {
                        MiniMonthCalendar(
                            yearMonth = displayMonth,
                            selectedDate = selectedDate,
                            eventDates = dots,
                            weekStartDay = weekStartDay,
                            onSelectDate = onSelectDate
                        )
                    }
                }
            }

            CalendarViewMode.WEEK -> {
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            for (i in 0..6) {
                                val d = rangeStart.plusDays(i.toLong())
                                val selected = d == selectedDate
                                val isToday = d == LocalDate.now()
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            when {
                                                selected -> g.accent
                                                isToday -> g.accent.copy(alpha = 0.14f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .clickable { onSelectDate(d) }
                                        .padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White else g.textSecondary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = d.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) Color.White else if (isToday) g.accent else g.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CalendarViewMode.YEAR -> {
                val months = (1..12).map { YearMonth.of(displayMonth.year, it) }
                items(months.chunked(3)) { rowMonths ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowMonths.forEach { ym ->
                            val count = occurrences.count { YearMonth.from(it.date) == ym }
                            GlassCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 18.dp,
                                onClick = {
                                    displayMonth = ym
                                    onSelectDate(ym.atDay(1))
                                    mode = CalendarViewMode.MONTH
                                }
                            ) {
                                Text(
                                    text = ym.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = g.textPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (count == 0) "No events" else "$count event${if (count == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (count > 0) g.accent else g.textTertiary
                                )
                            }
                        }
                    }
                }
            }

            CalendarViewMode.DAY -> Unit
        }

        if (mode != CalendarViewMode.YEAR) {
            item {
                Text(
                    text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")),
                    style = MaterialTheme.typography.titleMedium,
                    color = g.textPrimary
                )
            }
            if (selectedDayEvents.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No events scheduled",
                        subtitle = "Use the + button to create an event for this date."
                    )
                }
            } else {
                items(selectedDayEvents) { occ ->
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
                                    text = buildString {
                                        append(
                                            if (occ.event.isAllDay) "All day"
                                            else "${occ.startTime.format(timeFmt)} – ${occ.endTime.format(timeFmt)}"
                                        )
                                        if (occ.event.location.isNotBlank()) append(" • ${occ.event.location}")
                                    },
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
}
