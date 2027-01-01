package com.example.data

import com.example.data.local.HabitDao
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.model.LogStatus
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow

class HabitRepository(private val dao: HabitDao) {

    val activeHabits: Flow<List<HabitEntity>> = dao.observeActiveHabits()
    val allLogs: Flow<List<HabitLogEntity>> = dao.observeAllLogs()

    fun observeLogsForDate(dateEpochDay: Long): Flow<List<HabitLogEntity>> =
        dao.observeLogsForDate(dateEpochDay)

    fun observeLogsInRange(startDay: Long, endDay: Long): Flow<List<HabitLogEntity>> =
        dao.observeLogsInRange(startDay, endDay)

    suspend fun getAllHabitsOnce(): List<HabitEntity> = dao.getAllHabitsOnce()
    suspend fun getAllLogsOnce(): List<HabitLogEntity> = dao.getAllLogsOnce()
    suspend fun getHabitById(id: Long): HabitEntity? = dao.getHabitById(id)
    suspend fun getHabitsWithReminders(): List<HabitEntity> = dao.getHabitsWithReminders()

    suspend fun saveHabit(habit: HabitEntity): Long {
        return if (habit.id == 0L) {
            dao.insertHabit(habit)
        } else {
            dao.updateHabit(habit)
            habit.id
        }
    }

    suspend fun deleteHabit(id: Long) = dao.deleteHabitById(id)

    suspend fun setLogStatus(
        habitId: Long,
        dateEpochDay: Long,
        status: LogStatus?,
        completedAtMinutes: Int? = null
    ) {
        if (status == null) {
            dao.deleteLog(habitId, dateEpochDay)
        } else {
            dao.upsertLog(
                HabitLogEntity(
                    habitId = habitId,
                    dateEpochDay = dateEpochDay,
                    status = status.key,
                    completedAtMinutes = if (status == LogStatus.DONE) {
                        completedAtMinutes ?: DateUtils.currentMinutesOfDay()
                    } else null,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun restoreLog(log: HabitLogEntity) = dao.upsertLog(log)

    suspend fun replaceAllData(habits: List<HabitEntity>, logs: List<HabitLogEntity>) =
        dao.replaceAllData(habits, logs)

    suspend fun mergeBackupData(habits: List<HabitEntity>, logs: List<HabitLogEntity>) =
        dao.mergeBackupData(habits, logs)

    suspend fun clearAllData() {
        dao.clearAllLogs()
        dao.clearAllHabits()
    }
}
