package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.reminders.ReminderScheduler
import com.example.ui.StayOnTrackApp
import com.example.ui.StayOnTrackViewModel
import com.example.ui.theme.StayOnTrackTheme

class MainActivity : ComponentActivity() {

    private val viewModel: StayOnTrackViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureNotificationChannel(this)

        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            StayOnTrackTheme(themeMode = preferences.themeMode) {
                StayOnTrackApp(viewModel = viewModel)
            }
        }
    }
}
