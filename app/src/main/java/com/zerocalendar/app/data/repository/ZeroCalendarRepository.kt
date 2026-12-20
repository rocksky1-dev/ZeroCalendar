package com.zerocalendar.app.data.repository

import com.zerocalendar.app.data.db.ZeroCalendarDatabase
import com.zerocalendar.app.data.model.EventEntity
import com.zerocalendar.app.data.model.EventOccurrence
import com.zerocalendar.app.data.model.FocusSessionEntity
import com.zerocalendar.app.data.model.RepeatRule
import com.zerocalendar.app.data.model.TaskEntity
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

class ZeroCalendarRepository(private val db: ZeroCalendarDatabase) {
    private val eventDao = db.eventDao()
    private val taskDao = db.taskDao()
    private val focusDao = db.focusSessionDao()

    val events: Flow<List<EventEntity>> = eventDao.observeAll()
    val tasks: Flow<List<TaskEntity>> = taskDao.observeAll()
    val focusSessions: Flow<List<FocusSessionEntity>> = focusDao.observeAll()

    suspend fun getAllEvents(): List<EventEntity> = eventDao.getAll()
    suspend fun getEventById(id: Long): EventEntity? = eventDao.getById(id)
    suspend fun upsertEvent(event: EventEntity): Long =
        if (event.id == 0L) eventDao.insert(event) else { eventDao.update(event); event.id }
    suspend fun deleteEvent(event: EventEntity) = eventDao.delete(event)

    suspend fun upsertTask(task: TaskEntity): Long =
        if (task.id == 0L) taskDao.insert(task) else { taskDao.update(task); task.id }
    suspend fun deleteTask(task: TaskEntity) = taskDao.delete(task)

    suspend fun insertFocusSession(session: FocusSessionEntity): Long = focusDao.insert(session)

    /** Expands recurring events into concrete occurrences within [startDate..endDate]. */
    fun expandEvents(
        allEvents: List<EventEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<EventOccurrence> {
        val result = mutableListOf<EventOccurrence>()
        for (event in allEvents) {
            val startZdt = Instant.ofEpochMilli(event.startEpochMillis).atZone(zone)
            val endZdt = Instant.ofEpochMilli(event.endEpochMillis).atZone(zone)
            val baseDate = startZdt.toLocalDate()
            val startTime = if (event.isAllDay) LocalTime.MIDNIGHT else startZdt.toLocalTime()
            val endTime = if (event.isAllDay) LocalTime.of(23, 59) else endZdt.toLocalTime()
            val durationMillis = (event.endEpochMillis - event.startEpochMillis).coerceAtLeast(1800_000L)
            val rule = runCatching { RepeatRule.valueOf(event.repeatRule) }.getOrDefault(RepeatRule.NONE)

            if (rule == RepeatRule.NONE) {
                if (!baseDate.isBefore(startDate) && !baseDate.isAfter(endDate)) {
                    result.add(
                        EventOccurrence(
                            event = event,
                            date = baseDate,
                            startTime = startTime,
                            endTime = endTime,
                            startEpochMillis = event.startEpochMillis,
                            endEpochMillis = event.endEpochMillis
                        )
                    )
                }
                continue
            }

            var cursor = baseDate
            var safety = 0
            while (!cursor.isAfter(endDate) && safety < 1000) {
                safety++
                if (!cursor.isBefore(startDate)) {
                    val occStart = cursor.atTime(startTime).atZone(zone).toInstant().toEpochMilli()
                    val occEnd = if (event.isAllDay) {
                        cursor.atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
                    } else {
                        occStart + durationMillis
                    }
                    result.add(
                        EventOccurrence(
                            event = event,
                            date = cursor,
                            startTime = startTime,
                            endTime = endTime,
                            startEpochMillis = occStart,
                            endEpochMillis = occEnd
                        )
                    )
                }
                cursor = when (rule) {
                    RepeatRule.DAILY -> cursor.plusDays(1)
                    RepeatRule.WEEKLY -> cursor.plusWeeks(1)
                    RepeatRule.MONTHLY -> cursor.plusMonths(1)
                    RepeatRule.YEARLY -> cursor.plusYears(1)
                    RepeatRule.NONE -> break
                }
            }
        }
        return result.sortedWith(compareBy({ it.date }, { !it.event.isAllDay }, { it.startTime }))
    }

    /** Exports all events, tasks, and focus sessions as a portable JSON backup string. */
    suspend fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("app", "Zero Calendar")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val eventsArr = JSONArray()
        for (e in eventDao.getAll()) {
            eventsArr.put(JSONObject().apply {
                put("title", e.title)
                put("description", e.description)
                put("startEpochMillis", e.startEpochMillis)
                put("endEpochMillis", e.endEpochMillis)
                put("isAllDay", e.isAllDay)
                put("location", e.location)
                put("colorHex", e.colorHex)
                put("category", e.category)
                put("repeatRule", e.repeatRule)
                put("reminderMinutesBefore", e.reminderMinutesBefore)
            })
        }
        root.put("events", eventsArr)

        val tasksArr = JSONArray()
        for (t in taskDao.getAll()) {
            tasksArr.put(JSONObject().apply {
                put("title", t.title)
                put("description", t.description)
                put("priority", t.priority)
                put("dueDateEpochMillis", t.dueDateEpochMillis ?: JSONObject.NULL)
                put("category", t.category)
                put("isCompleted", t.isCompleted)
                put("completedAt", t.completedAt ?: JSONObject.NULL)
                put("reminderEpochMillis", t.reminderEpochMillis ?: JSONObject.NULL)
            })
        }
        root.put("tasks", tasksArr)

        val focusArr = JSONArray()
        for (f in focusDao.getAll()) {
            focusArr.put(JSONObject().apply {
                put("label", f.label)
                put("durationMinutes", f.durationMinutes)
                put("isBreak", f.isBreak)
                put("completedAtEpochMillis", f.completedAtEpochMillis)
            })
        }
        root.put("focusSessions", focusArr)
        return root.toString(2)
    }

    /** Restores data from a JSON backup string, replacing existing rows. */
    suspend fun restoreBackupJson(json: String) {
        val root = JSONObject(json)
        eventDao.deleteAll()
        taskDao.deleteAll()
        focusDao.deleteAll()

        root.optJSONArray("events")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                eventDao.insert(
                    EventEntity(
                        title = o.getString("title"),
                        description = o.optString("description", ""),
                        startEpochMillis = o.getLong("startEpochMillis"),
                        endEpochMillis = o.getLong("endEpochMillis"),
                        isAllDay = o.optBoolean("isAllDay", false),
                        location = o.optString("location", ""),
                        colorHex = o.optLong("colorHex", 0xFF0A84FF),
                        category = o.optString("category", "Personal"),
                        repeatRule = o.optString("repeatRule", RepeatRule.NONE.name),
                        reminderMinutesBefore = o.optInt("reminderMinutesBefore", 15)
                    )
                )
            }
        }
        root.optJSONArray("tasks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                taskDao.insert(
                    TaskEntity(
                        title = o.getString("title"),
                        description = o.optString("description", ""),
                        priority = o.optString("priority", "MEDIUM"),
                        dueDateEpochMillis = if (o.isNull("dueDateEpochMillis")) null else o.getLong("dueDateEpochMillis"),
                        category = o.optString("category", "General"),
                        isCompleted = o.optBoolean("isCompleted", false),
                        completedAt = if (o.isNull("completedAt")) null else o.getLong("completedAt"),
                        reminderEpochMillis = if (o.isNull("reminderEpochMillis")) null else o.getLong("reminderEpochMillis")
                    )
                )
            }
        }
        root.optJSONArray("focusSessions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                focusDao.insert(
                    FocusSessionEntity(
                        label = o.optString("label", "Focus Session"),
                        durationMinutes = o.getInt("durationMinutes"),
                        isBreak = o.optBoolean("isBreak", false),
                        completedAtEpochMillis = o.optLong("completedAtEpochMillis", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    /** Exports events in standard iCalendar (.ics) format. */
    suspend fun exportEventsAsIcs(): String {
        val dtFmt = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
        val sb = StringBuilder()
        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//Zero Calendar//EN")
        sb.appendLine("CALSCALE:GREGORIAN")
        for (e in eventDao.getAll()) {
            sb.appendLine("BEGIN:VEVENT")
            sb.appendLine("UID:${e.id}@zerocalendar.app")
            sb.appendLine("DTSTART:${dtFmt.format(Instant.ofEpochMilli(e.startEpochMillis))}")
            sb.appendLine("DTEND:${dtFmt.format(Instant.ofEpochMilli(e.endEpochMillis))}")
            sb.appendLine("SUMMARY:${e.title.replace("\n", " ")}")
            if (e.description.isNotBlank()) sb.appendLine("DESCRIPTION:${e.description.replace("\n", "\\n")}")
            if (e.location.isNotBlank()) sb.appendLine("LOCATION:${e.location.replace("\n", " ")}")
            val rrule = when (runCatching { RepeatRule.valueOf(e.repeatRule) }.getOrDefault(RepeatRule.NONE)) {
                RepeatRule.DAILY -> "DAILY"
                RepeatRule.WEEKLY -> "WEEKLY"
                RepeatRule.MONTHLY -> "MONTHLY"
                RepeatRule.YEARLY -> "YEARLY"
                RepeatRule.NONE -> null
            }
            if (rrule != null) sb.appendLine("RRULE:FREQ=$rrule")
            sb.appendLine("END:VEVENT")
        }
        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }
}
