package com.zerocalendar.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.zerocalendar.app.data.model.EventEntity
import com.zerocalendar.app.data.model.TaskEntity

object ReminderScheduler {
    const val CHANNEL_EVENTS = "zero_calendar_events"
    const val CHANNEL_TASKS = "zero_calendar_tasks"
    const val CHANNEL_FOCUS = "zero_calendar_focus"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_CHANNEL_ID = "extra_channel_id"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_EVENTS,
                    "Event Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Notifications for upcoming calendar events" }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_TASKS,
                    "Task Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Notifications for due tasks" }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_FOCUS,
                    "Focus Mode",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Notifications when focus or break timers complete" }
            )
        }
    }

    fun scheduleEventReminder(context: Context, event: EventEntity, enabled: Boolean) {
        val requestCode = (event.id.toInt() and 0x0FFFFFFF) + 10000
        if (!enabled || event.reminderMinutesBefore < 0) {
            cancel(context, requestCode)
            return
        }
        val triggerAt = event.startEpochMillis - event.reminderMinutesBefore * 60_000L
        if (triggerAt <= System.currentTimeMillis()) return
        val body = buildString {
            if (event.reminderMinutesBefore == 0) append("Starting now")
            else append("Starts in ${event.reminderMinutesBefore} min")
            if (event.location.isNotBlank()) append(" • ${event.location}")
        }
        scheduleExactOrFallback(context, requestCode, triggerAt, event.title, body, CHANNEL_EVENTS)
    }

    fun cancelEventReminder(context: Context, eventId: Long) {
        val requestCode = (eventId.toInt() and 0x0FFFFFFF) + 10000
        cancel(context, requestCode)
    }

    fun scheduleTaskReminder(context: Context, task: TaskEntity, enabled: Boolean) {
        val requestCode = (task.id.toInt() and 0x0FFFFFFF) + 20000
        val triggerAt = task.reminderEpochMillis
        if (!enabled || task.isCompleted || triggerAt == null || triggerAt <= System.currentTimeMillis()) {
            cancel(context, requestCode)
            return
        }
        scheduleExactOrFallback(
            context,
            requestCode,
            triggerAt,
            task.title,
            "Task reminder • ${task.category}",
            CHANNEL_TASKS
        )
    }

    fun cancelTaskReminder(context: Context, taskId: Long) {
        val requestCode = (taskId.toInt() and 0x0FFFFFFF) + 20000
        cancel(context, requestCode)
    }

    private fun scheduleExactOrFallback(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String,
        channelId: String
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(EXTRA_CHANNEL_ID, channelId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun cancel(context: Context, requestCode: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }
}
