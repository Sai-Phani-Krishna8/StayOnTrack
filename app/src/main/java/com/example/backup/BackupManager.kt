package com.example.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.preferences.AppPreferences
import com.example.ui.theme.ThemeMode
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class BackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAt: Long = System.currentTimeMillis(),
    val habits: List<BackupHabit> = emptyList(),
    val logs: List<BackupLog> = emptyList(),
    val preferences: BackupPreferences? = null
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@JsonClass(generateAdapter = true)
data class BackupHabit(
    val id: Long,
    val title: String,
    val iconKey: String = "check",
    val accentColorKey: String = "mint",
    val timeSlot: String = "ANYTIME",
    val scheduledDaysMask: Int = 127,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class BackupLog(
    val habitId: Long,
    val dateEpochDay: Long,
    val status: String,
    val completedAtMinutes: Int? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class BackupPreferences(
    val themeMode: String = ThemeMode.SYSTEM.key,
    val masterRemindersEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
)

object BackupManager {

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val payloadAdapter by lazy {
        moshi.adapter(BackupPayload::class.java).indent("  ")
    }

    fun buildPayload(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        prefs: AppPreferences
    ): BackupPayload = BackupPayload(
        schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
        exportedAt = System.currentTimeMillis(),
        habits = habits.map {
            BackupHabit(
                id = it.id,
                title = it.title,
                iconKey = it.iconKey,
                accentColorKey = it.accentColorKey,
                timeSlot = it.timeSlot,
                scheduledDaysMask = it.scheduledDaysMask,
                reminderEnabled = it.reminderEnabled,
                reminderHour = it.reminderHour,
                reminderMinute = it.reminderMinute,
                isArchived = it.isArchived,
                sortOrder = it.sortOrder,
                createdAt = it.createdAt
            )
        },
        logs = logs.map {
            BackupLog(
                habitId = it.habitId,
                dateEpochDay = it.dateEpochDay,
                status = it.status,
                completedAtMinutes = it.completedAtMinutes,
                updatedAt = it.updatedAt
            )
        },
        preferences = BackupPreferences(
            themeMode = prefs.themeMode.key,
            masterRemindersEnabled = prefs.masterRemindersEnabled,
            hapticsEnabled = prefs.hapticsEnabled
        )
    )

    suspend fun writeBackupToUri(
        context: Context,
        uri: Uri,
        payload: BackupPayload
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = payloadAdapter.toJson(payload)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8).use { writer ->
                requireNotNull(writer) { "Unable to open output stream" }
                writer.write(json)
            }
        }
    }

    suspend fun readBackupFromUri(
        context: Context,
        uri: Uri
    ): Result<BackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val json = context.contentResolver.openInputStream(uri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: error("Unable to open backup file")
            val parsed = payloadAdapter.fromJson(json)
                ?: error("Malformed backup file")
            require(parsed.schemaVersion in 1..BackupPayload.CURRENT_SCHEMA_VERSION) {
                "Unsupported backup version: ${parsed.schemaVersion}"
            }
            // Filter strictly valid logs referencing DONE or MISSED
            parsed.copy(
                habits = parsed.habits.filter { it.title.isNotBlank() },
                logs = parsed.logs.filter { it.status == "DONE" || it.status == "MISSED" }
            )
        }
    }

    fun BackupHabit.toEntity(): HabitEntity = HabitEntity(
        id = id,
        title = title.trim(),
        iconKey = iconKey,
        accentColorKey = accentColorKey,
        timeSlot = timeSlot,
        scheduledDaysMask = if (scheduledDaysMask in 1..127) scheduledDaysMask else 127,
        reminderEnabled = reminderEnabled,
        reminderHour = reminderHour.coerceIn(0, 23),
        reminderMinute = reminderMinute.coerceIn(0, 59),
        isArchived = isArchived,
        sortOrder = sortOrder,
        createdAt = createdAt
    )

    fun BackupLog.toEntity(): HabitLogEntity = HabitLogEntity(
        habitId = habitId,
        dateEpochDay = dateEpochDay,
        status = status,
        completedAtMinutes = completedAtMinutes?.coerceIn(0, 1439),
        updatedAt = updatedAt
    )

    fun BackupPreferences.toAppPreferences(): AppPreferences = AppPreferences(
        themeMode = ThemeMode.fromKey(themeMode),
        masterRemindersEnabled = masterRemindersEnabled,
        hapticsEnabled = hapticsEnabled
    )
}
