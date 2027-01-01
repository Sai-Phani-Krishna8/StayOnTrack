package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.ui.graphics.vector.ImageVector

enum class TimeSlot(val key: String, val label: String, val order: Int) {
    MORNING("MORNING", "Morning", 0),
    AFTERNOON("AFTERNOON", "Afternoon", 1),
    EVENING("EVENING", "Evening", 2),
    ANYTIME("ANYTIME", "Anytime", 3);

    companion object {
        fun fromKey(key: String?): TimeSlot =
            entries.firstOrNull { it.key == key } ?: ANYTIME
    }
}

enum class LogStatus(val key: String) {
    DONE("DONE"),
    MISSED("MISSED");

    companion object {
        fun fromKey(key: String?): LogStatus? =
            entries.firstOrNull { it.key == key }
    }
}

enum class HabitBadge(val key: String, val label: String, val icon: ImageVector) {
    RUN("run", "Walk / Run", Icons.Rounded.DirectionsRun),
    WATER("water", "Hydrate", Icons.Rounded.WaterDrop),
    BOOK("book", "Read", Icons.Rounded.AutoStories),
    FITNESS("fitness", "Workout", Icons.Rounded.FitnessCenter),
    MEDITATE("meditate", "Mindful", Icons.Rounded.SelfImprovement),
    SLEEP("sleep", "Sleep", Icons.Rounded.Bedtime),
    SUN("sun", "Morning", Icons.Rounded.WbSunny),
    HEART("heart", "Wellness", Icons.Rounded.Favorite),
    CODE("code", "Focus", Icons.Rounded.Code),
    ART("art", "Create", Icons.Rounded.Palette),
    MUSIC("music", "Practice", Icons.Rounded.MusicNote),
    COFFEE("coffee", "Break", Icons.Rounded.LocalCafe),
    PLANT("plant", "Nature", Icons.Rounded.LocalFlorist),
    CHECK("check", "Routine", Icons.Rounded.CheckCircle),
    GOAL("goal", "Goal", Icons.Rounded.Workspaces);

    companion object {
        fun fromKey(key: String?): HabitBadge =
            entries.firstOrNull { it.key == key } ?: CHECK
    }
}
