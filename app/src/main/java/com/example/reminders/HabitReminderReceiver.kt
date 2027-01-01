package com.example.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.HabitRepository
import com.example.data.local.StayOnTrackDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HabitReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(ReminderScheduler.EXTRA_HABIT_ID, -1L)
        if (habitId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = HabitRepository(StayOnTrackDatabase.getInstance(context).habitDao())
                val prefs = UserPreferencesRepository(context).getPreferencesOnce()
                val habit = repo.getHabitById(habitId) ?: return@launch

                if (!prefs.masterRemindersEnabled || !habit.reminderEnabled || habit.isArchived) {
                    return@launch
                }

                // Only notify if scheduled for today
                val today = DateUtils.todayEpochDay()
                if (DateUtils.isScheduledOn(habit.scheduledDaysMask, today)) {
                    showNotification(context, habit.id, habit.title)
                }

                // Re-schedule next day's battery-friendly reminder
                ReminderScheduler.scheduleHabitReminder(context, habit, true)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showNotification(context: Context, habitId: Long, title: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ReminderScheduler.ensureNotificationChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            (habitId and 0x7FFFFFFF).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_check)
            .setContentTitle(context.getString(R.string.notif_reminder_title, title))
            .setContentText(context.getString(R.string.notif_reminder_body))
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context)
            .notify((habitId and 0x7FFFFFFF).toInt(), notification)
    }
}
