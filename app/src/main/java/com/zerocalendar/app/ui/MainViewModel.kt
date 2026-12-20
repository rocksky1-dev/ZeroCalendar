package com.zerocalendar.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zerocalendar.app.ZeroCalendarApp
import com.zerocalendar.app.data.model.EventEntity
import com.zerocalendar.app.data.model.EventOccurrence
import com.zerocalendar.app.data.model.FocusSessionEntity
import com.zerocalendar.app.data.model.TaskEntity
import com.zerocalendar.app.data.model.ThemeMode
import com.zerocalendar.app.data.preferences.UserPrefs
import com.zerocalendar.app.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ZeroCalendarApp
    private val repo = app.repository
    private val userPrefs = app.userPreferences

    val prefs: StateFlow<UserPrefs> = userPrefs.prefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPrefs())

    val events: StateFlow<List<EventEntity>> = repo.events
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repo.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val focusSessions: StateFlow<List<FocusSessionEntity>> = repo.focusSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun expandEvents(startDate: LocalDate, endDate: LocalDate): List<EventOccurrence> {
        return repo.expandEvents(events.value, startDate, endDate)
    }

    fun saveEvent(event: EventEntity) {
        viewModelScope.launch {
            val id = repo.upsertEvent(event)
            val saved = event.copy(id = id)
            ReminderScheduler.scheduleEventReminder(app, saved, prefs.value.notificationsEnabled)
            _statusMessage.value = if (event.id == 0L) "Event created" else "Event updated"
        }
    }

    fun deleteEvent(event: EventEntity) {
        viewModelScope.launch {
            ReminderScheduler.cancelEventReminder(app, event.id)
            repo.deleteEvent(event)
            _statusMessage.value = "Event deleted"
        }
    }

    fun saveTask(task: TaskEntity) {
        viewModelScope.launch {
            val id = repo.upsertTask(task)
            val saved = task.copy(id = id)
            ReminderScheduler.scheduleTaskReminder(app, saved, prefs.value.notificationsEnabled)
        }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch {
            val nowDone = !task.isCompleted
            val updated = task.copy(
                isCompleted = nowDone,
                completedAt = if (nowDone) System.currentTimeMillis() else null
            )
            repo.upsertTask(updated)
            ReminderScheduler.scheduleTaskReminder(app, updated, prefs.value.notificationsEnabled)
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            ReminderScheduler.cancelTaskReminder(app, task.id)
            repo.deleteTask(task)
        }
    }

    fun logFocusSession(label: String, durationMinutes: Int, isBreak: Boolean) {
        viewModelScope.launch {
            repo.insertFocusSession(
                FocusSessionEntity(
                    label = label,
                    durationMinutes = durationMinutes,
                    isBreak = isBreak
                )
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { userPrefs.setThemeMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userPrefs.setNotificationsEnabled(enabled)
            repo.getAllEvents().forEach {
                ReminderScheduler.scheduleEventReminder(app, it, enabled)
            }
        }
    }

    fun setWeekStartDay(day: DayOfWeek) {
        viewModelScope.launch { userPrefs.setWeekStartDay(day) }
    }

    fun setDefaultReminderMinutes(minutes: Int) {
        viewModelScope.launch { userPrefs.setDefaultReminderMinutes(minutes) }
    }

    suspend fun exportBackupJson(): String = repo.exportBackupJson()

    fun restoreBackupJson(json: String) {
        viewModelScope.launch {
            runCatching { repo.restoreBackupJson(json) }
                .onSuccess { _statusMessage.value = "Backup restored" }
                .onFailure { _statusMessage.value = "Invalid backup file" }
        }
    }

    suspend fun exportIcs(): String = repo.exportEventsAsIcs()
}
