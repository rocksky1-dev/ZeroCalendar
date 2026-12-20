package com.zerocalendar.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime

enum class RepeatRule(val label: String) {
    NONE("Does not repeat"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

enum class TaskPriority(val label: String, val colorHex: Long) {
    LOW("Low", 0xFF34C759),
    MEDIUM("Medium", 0xFFFF9F0A),
    HIGH("High", 0xFFFF3B30)
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val startEpochMillis: Long,
    val endEpochMillis: Long,
    val isAllDay: Boolean = false,
    val location: String = "",
    val colorHex: Long = 0xFF0A84FF,
    val category: String = "Personal",
    val repeatRule: String = RepeatRule.NONE.name,
    val reminderMinutesBefore: Int = 15, // -1 = no reminder
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val dueDateEpochMillis: Long? = null,
    val category: String = "General",
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val reminderEpochMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String = "Focus Session",
    val durationMinutes: Int,
    val isBreak: Boolean = false,
    val completedAtEpochMillis: Long = System.currentTimeMillis()
)

/** A concrete occurrence of a (possibly recurring) event on a specific date. */
data class EventOccurrence(
    val event: EventEntity,
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val startEpochMillis: Long,
    val endEpochMillis: Long
)

object EventColors {
    val palette = listOf(
        0xFF0A84FFL, // Blue
        0xFF5E5CE6L, // Indigo
        0xFFBF5AF2L, // Purple
        0xFFFF375FL, // Pink/Red
        0xFFFF9F0AL, // Amber
        0xFF30D158L, // Green
        0xFF64D2FFL, // Sky
        0xFF8E8E93L  // Graphite
    )
}

object Categories {
    val events = listOf("Personal", "Work", "Health", "Study", "Social", "Travel")
    val tasks = listOf("General", "Work", "Personal", "Health", "Errands", "Study")
}
