package com.zerocalendar.app

import android.app.Application
import com.zerocalendar.app.data.db.ZeroCalendarDatabase
import com.zerocalendar.app.data.preferences.UserPreferences
import com.zerocalendar.app.data.repository.ZeroCalendarRepository
import com.zerocalendar.app.notifications.ReminderScheduler

class ZeroCalendarApp : Application() {
    lateinit var database: ZeroCalendarDatabase
        private set
    lateinit var repository: ZeroCalendarRepository
        private set
    lateinit var userPreferences: UserPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        database = ZeroCalendarDatabase.getInstance(this)
        repository = ZeroCalendarRepository(database)
        userPreferences = UserPreferences(this)
        ReminderScheduler.createChannels(this)
    }
}
