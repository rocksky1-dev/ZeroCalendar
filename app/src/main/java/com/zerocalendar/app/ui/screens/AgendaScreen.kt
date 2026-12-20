package com.zerocalendar.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zerocalendar.app.data.model.Categories
import com.zerocalendar.app.data.model.EventEntity
import com.zerocalendar.app.data.model.EventOccurrence
import com.zerocalendar.app.ui.components.EmptyStateCard
import com.zerocalendar.app.ui.components.EventColorDot
import com.zerocalendar.app.ui.components.GlassCard
import com.zerocalendar.app.ui.components.GlassChip
import com.zerocalendar.app.ui.components.SectionHeader
import com.zerocalendar.app.ui.theme.LocalGlassTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun AgendaScreen(
    events: List<EventEntity>,
    expandEvents: (LocalDate, LocalDate) -> List<EventOccurrence>,
    onEditEvent: (EventEntity) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalGlassTokens.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val today = LocalDate.now()
    val tomorrow = today.plusDays(1)
    val allOcc = remember(events, today) { expandEvents(today, today.plusDays(60)) }
    val filtered = remember(allOcc, query, selectedCategory) {
        allOcc.filter { occ ->
            val matchCat = selectedCategory == "All" || occ.event.category == selectedCategory
            val matchQuery = query.isBlank() ||
                occ.event.title.contains(query, ignoreCase = true) ||
                occ.event.description.contains(query, ignoreCase = true) ||
                occ.event.location.contains(query, ignoreCase = true)
            matchCat && matchQuery
        }
    }

    val todayList = filtered.filter { it.date == today }
    val tomorrowList = filtered.filter { it.date == tomorrow }
    val upcomingList = filtered.filter { it.date.isAfter(tomorrow) }
    val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
    val dateFmt = DateTimeFormatter.ofPattern("EEE, MMM d")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = g.textPrimary)
                }
                Text("Agenda", style = MaterialTheme.typography.headlineMedium, color = g.textPrimary)
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search events...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    GlassChip("All", selectedCategory == "All", { selectedCategory = "All" })
                }
                items(Categories.events) { cat ->
                    GlassChip(cat, selectedCategory == cat, { selectedCategory = cat })
                }
            }
        }

        item { SectionHeader("Today (${todayList.size})") }
        if (todayList.isEmpty()) {
            item { EmptyStateCard("Nothing today", "No events match your filters for today.") }
        } else {
            items(todayList) { occ ->
                AgendaRow(occ, timeFmt.format(occ.startTime), onEditEvent)
            }
        }

        item { SectionHeader("Tomorrow (${tomorrowList.size})") }
        if (tomorrowList.isEmpty()) {
            item { EmptyStateCard("Nothing tomorrow", "No events scheduled for tomorrow.") }
        } else {
            items(tomorrowList) { occ ->
                AgendaRow(occ, timeFmt.format(occ.startTime), onEditEvent)
            }
        }

        item { SectionHeader("Upcoming (${upcomingList.size})") }
        if (upcomingList.isEmpty()) {
            item { EmptyStateCard("No upcoming events", "Events in the next 60 days appear here.") }
        } else {
            items(upcomingList) { occ ->
                AgendaRow(occ, "${occ.date.format(dateFmt)} • ${timeFmt.format(occ.startTime)}", onEditEvent)
            }
        }
    }
}

@Composable
private fun AgendaRow(
    occ: EventOccurrence,
    subtitleTime: String,
    onEditEvent: (EventEntity) -> Unit
) {
    val g = LocalGlassTokens.current
    GlassCard(onClick = { onEditEvent(occ.event) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EventColorDot(occ.event.colorHex, size = 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(occ.event.title, style = MaterialTheme.typography.titleSmall, color = g.textPrimary)
                Text(
                    text = if (occ.event.isAllDay) "All day • ${occ.event.category}"
                    else "$subtitleTime • ${occ.event.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = g.textSecondary
                )
            }
        }
    }
}
