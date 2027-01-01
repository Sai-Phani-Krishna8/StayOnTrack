package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY sortOrder ASC, createdAt ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAllHabitsOnce(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getHabitById(id: Long): HabitEntity?

    @Query("SELECT * FROM habits WHERE isArchived = 0 AND reminderEnabled = 1")
    suspend fun getHabitsWithReminders(): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<HabitEntity>)

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: Long)

    @Query("DELETE FROM habits")
    suspend fun clearAllHabits()

    // Logs
    @Query("SELECT * FROM habit_logs WHERE dateEpochDay = :dateEpochDay")
    fun observeLogsForDate(dateEpochDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE dateEpochDay BETWEEN :startDay AND :endDay")
    fun observeLogsInRange(startDay: Long, endDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs")
    suspend fun getAllLogsOnce(): List<HabitLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLogs(logs: List<HabitLogEntity>)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateEpochDay = :dateEpochDay")
    suspend fun deleteLog(habitId: Long, dateEpochDay: Long)

    @Query("DELETE FROM habit_logs")
    suspend fun clearAllLogs()

    @Transaction
    suspend fun replaceAllData(habits: List<HabitEntity>, logs: List<HabitLogEntity>) {
        clearAllLogs()
        clearAllHabits()
        insertHabits(habits)
        if (logs.isNotEmpty()) {
            upsertLogs(logs)
        }
    }

    @Transaction
    suspend fun mergeBackupData(habits: List<HabitEntity>, logs: List<HabitLogEntity>) {
        val existingByTitle = getAllHabitsOnce().associateBy { it.title.trim().lowercase() }
        val idRemap = mutableMapOf<Long, Long>()

        for (habit in habits) {
            val existing = existingByTitle[habit.title.trim().lowercase()]
            if (existing != null) {
                idRemap[habit.id] = existing.id
            } else {
                val insertedId = insertHabit(habit.copy(id = 0))
                idRemap[habit.id] = insertedId
            }
        }

        val remappedLogs = logs.mapNotNull { log ->
            val mappedId = idRemap[log.habitId] ?: return@mapNotNull null
            log.copy(habitId = mappedId)
        }
        if (remappedLogs.isNotEmpty()) {
            upsertLogs(remappedLogs)
        }
    }
}
