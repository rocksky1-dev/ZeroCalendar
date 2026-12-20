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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.zerocalendar.app.data.model.Categories
import com.zerocalendar.app.data.model.TaskEntity
import com.zerocalendar.app.data.model.TaskPriority
import com.zerocalendar.app.ui.components.EmptyStateCard
import com.zerocalendar.app.ui.components.EventColorDot
import com.zerocalendar.app.ui.components.GlassCard
import com.zerocalendar.app.ui.components.GlassChip
import com.zerocalendar.app.ui.components.SectionHeader
import com.zerocalendar.app.ui.theme.LocalGlassTokens
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    onSaveTask: (TaskEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit
) {
    val g = LocalGlassTokens.current
    var newTitle by remember { mutableStateOf("") }
    var selectedPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var selectedCategory by remember { mutableStateOf(Categories.tasks.first()) }
    var dueInDays by remember { mutableStateOf<Long?>(0L) }
    var showCompleted by remember { mutableStateOf(true) }

    val activeTasks = remember(tasks) { tasks.filter { !it.isCompleted } }
    val completedTasks = remember(tasks) { tasks.filter { it.isCompleted } }
    val zone = ZoneId.systemDefault()
    val dateFmt = DateTimeFormatter.ofPattern("MMM d")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Tasks",
                style = MaterialTheme.typography.displaySmall,
                color = g.textPrimary
            )
        }

        // Quick task creator
        item {
            GlassCard(strong = true) {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("New task") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        GlassChip(
                            label = p.label,
                            selected = selectedPriority == p,
                            onClick = { selectedPriority = p }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0L to "Today", 1L to "Tomorrow", 7L to "Next week", null to "No date").forEach { (d, lbl) ->
                        GlassChip(
                            label = lbl,
                            selected = dueInDays == d,
                            onClick = { dueInDays = d }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Categories.tasks.take(4).forEach { cat ->
                        GlassChip(
                            label = cat,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val trimmed = newTitle.trim()
                        if (trimmed.isEmpty()) return@Button
                        val dueMillis = dueInDays?.let {
                            LocalDate.now().plusDays(it).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
                        }
                        onSaveTask(
                            TaskEntity(
                                title = trimmed,
                                priority = selectedPriority.name,
                                category = selectedCategory,
                                dueDateEpochMillis = dueMillis,
                                reminderEpochMillis = dueMillis
                            )
                        )
                        newTitle = ""
                    },
                    enabled = newTitle.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Task")
                }
            }
        }

        item {
            SectionHeader(title = "Active (${activeTasks.size})")
        }
        if (activeTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "All caught up",
                    subtitle = "Add a task above to stay organized."
                )
            }
        } else {
            items(activeTasks, key = { it.id }) { task ->
                val priority = runCatching { TaskPriority.valueOf(task.priority) }.getOrDefault(TaskPriority.MEDIUM)
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = task.isCompleted, onCheckedChange = { onToggleTask(task) })
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = g.textPrimary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EventColorDot(priority.colorHex, size = 8.dp)
                                Text(
                                    text = buildString {
                                        append(priority.label)
                                        append(" • ${task.category}")
                                        task.dueDateEpochMillis?.let {
                                            val d = Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
                                            append(" • Due ${d.format(dateFmt)}")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = g.textSecondary
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteTask(task) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = g.textTertiary)
                        }
                    }
                }
            }
        }

        if (completedTasks.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Completed (${completedTasks.size})",
                    actionText = if (showCompleted) "Hide" else "Show",
                    onAction = { showCompleted = !showCompleted }
                )
            }
            if (showCompleted) {
                items(completedTasks, key = { it.id }) { task ->
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = true, onCheckedChange = { onToggleTask(task) })
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                                color = g.textTertiary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeleteTask(task) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = g.textTertiary)
                            }
                        }
                    }
                }
            }
        }
    }
}
