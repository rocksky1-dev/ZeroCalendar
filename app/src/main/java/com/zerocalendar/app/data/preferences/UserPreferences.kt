package com.zerocalendar.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zerocalendar.app.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "zero_calendar_prefs")

data class UserPrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
    val defaultReminderMinutes: Int = 15
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val WEEK_START_DAY = stringPreferencesKey("week_start_day")
        val DEFAULT_REMINDER_MINUTES = intPreferencesKey("default_reminder_minutes")
    }

    val prefs: Flow<UserPrefs> = context.dataStore.data.map { p ->
        UserPrefs(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name) }
                .getOrDefault(ThemeMode.SYSTEM),
            notificationsEnabled = p[Keys.NOTIFICATIONS_ENABLED] ?: true,
            weekStartDay = runCatching { DayOfWeek.valueOf(p[Keys.WEEK_START_DAY] ?: DayOfWeek.MONDAY.name) }
                .getOrDefault(DayOfWeek.MONDAY),
            defaultReminderMinutes = p[Keys.DEFAULT_REMINDER_MINUTES] ?: 15
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setWeekStartDay(day: DayOfWeek) {
        context.dataStore.edit { it[Keys.WEEK_START_DAY] = day.name }
    }

    suspend fun setDefaultReminderMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_REMINDER_MINUTES] = minutes }
    }
}
