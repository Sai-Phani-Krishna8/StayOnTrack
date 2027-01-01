package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.HabitRepository
import com.example.data.local.StayOnTrackDatabase
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).getPreferencesOnce()
                if (!prefs.masterRemindersEnabled) return@launch
                val repo = HabitRepository(StayOnTrackDatabase.getInstance(context).habitDao())
                val habits = repo.getHabitsWithReminders()
                ReminderScheduler.rescheduleAll(context, habits, true)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
