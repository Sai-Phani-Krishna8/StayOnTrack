package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.R
import com.example.data.local.HabitEntity
import java.util.Calendar

object ReminderScheduler {

    const val CHANNEL_ID = "stayontrack_reminders"
    const val EXTRA_HABIT_ID = "extra_habit_id"
    const val EXTRA_HABIT_TITLE = "extra_habit_title"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun scheduleHabitReminder(
        context: Context,
        habit: HabitEntity,
        masterEnabled: Boolean
    ) {
        cancelHabitReminder(context, habit.id)
        if (!masterEnabled || !habit.reminderEnabled || habit.isArchived) return

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAtMillis = computeNextTriggerMillis(habit.reminderHour, habit.reminderMinute)
        val pendingIntent = buildPendingIntent(context, habit.id, habit.title)

        // Use battery-friendly inexact scheduling (no exact-alarm permission required)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    fun cancelHabitReminder(context: Context, habitId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, HabitReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(habitId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun rescheduleAll(
        context: Context,
        habits: List<HabitEntity>,
        masterEnabled: Boolean
    ) {
        ensureNotificationChannel(context)
        for (habit in habits) {
            if (masterEnabled && habit.reminderEnabled && !habit.isArchived) {
                scheduleHabitReminder(context, habit, true)
            } else {
                cancelHabitReminder(context, habit.id)
            }
        }
    }

    private fun computeNextTriggerMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (next.timeInMillis <= now.timeInMillis + 1_000L) {
            next.add(Calendar.DAY_OF_YEAR, 1)
        }
        return next.timeInMillis
    }

    private fun buildPendingIntent(
        context: Context,
        habitId: Long,
        habitTitle: String
    ): PendingIntent {
        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_HABIT_TITLE, habitTitle)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(habitId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCodeFor(habitId: Long): Int =
        (habitId and 0x7FFFFFFF).toInt()
}
