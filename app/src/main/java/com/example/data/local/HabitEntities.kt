package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.util.DateUtils

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val iconKey: String = "check",
    val accentColorKey: String = "mint",
    val timeSlot: String = "ANYTIME",
    val scheduledDaysMask: Int = DateUtils.ALL_DAYS_MASK,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "dateEpochDay"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["dateEpochDay"]),
        Index(value = ["habitId"])
    ]
)
data class HabitLogEntity(
    val habitId: Long,
    val dateEpochDay: Long,
    val status: String, // "DONE" or "MISSED"
    val completedAtMinutes: Int? = null, // 0..1439 when marked DONE
    val updatedAt: Long = System.currentTimeMillis()
)
