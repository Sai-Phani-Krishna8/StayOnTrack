package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.backup.BackupManager
import com.example.backup.BackupManager.toAppPreferences
import com.example.backup.BackupManager.toEntity
import com.example.backup.BackupPayload
import com.example.data.HabitRepository
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.StayOnTrackDatabase
import com.example.data.model.LogStatus
import com.example.data.model.TimeSlot
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.AnalyticsCalculator
import com.example.domain.InsightsSnapshot
import com.example.reminders.ReminderScheduler
import com.example.ui.theme.ThemeMode
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab { TODAY, INSIGHTS, SETTINGS }
enum class InsightsRange { WEEKLY, MONTHLY }

data class HabitDayUiItem(
    val habit: HabitEntity,
    val status: LogStatus?,
    val completedAtMinutes: Int?,
    val currentStreak: Int
)

data class TodayUiState(
    val selectedDateEpochDay: Long,
    val todayEpochDay: Long,
    val weekStartMonday: Long,
    val selectedSlotFilter: TimeSlot?, // null = All
    val items: List<HabitDayUiItem>,
    val allActiveHabitsCount: Int,
    val doneCount: Int,
    val missedCount: Int,
    val totalScheduledCount: Int
)

data class InsightsUiState(
    val range: InsightsRange,
    val weekMondayEpochDay: Long,
    val monthYear: Int,
    val monthNumber: Int,
    val snapshot: InsightsSnapshot
)

sealed interface UiEvent {
    data class ShowMessage(val text: String) : UiEvent
    data class ShowUndoLog(
        val message: String,
        val habitId: Long,
        val dateEpochDay: Long,
        val previousLog: HabitLogEntity?
    ) : UiEvent
    data class PendingBackupImport(val payload: BackupPayload) : UiEvent
}

class StayOnTrackViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = HabitRepository(StayOnTrackDatabase.getInstance(appContext).habitDao())
    private val prefsRepository = UserPreferencesRepository(appContext)

    private val _selectedDate = MutableStateFlow(DateUtils.todayEpochDay())
    private val _weekStartMonday = MutableStateFlow(DateUtils.startOfWeekMonday(DateUtils.todayEpochDay()))
    private val _selectedSlotFilter = MutableStateFlow<TimeSlot?>(null)

    private val _insightsRange = MutableStateFlow(InsightsRange.WEEKLY)
    private val _insightsWeekMonday = MutableStateFlow(DateUtils.startOfWeekMonday(DateUtils.todayEpochDay()))
    private val initialCivil = DateUtils.fromEpochDay(DateUtils.todayEpochDay())
    private val _insightsMonthYear = MutableStateFlow(initialCivil.year)
    private val _insightsMonthNumber = MutableStateFlow(initialCivil.month)

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val preferences: StateFlow<AppPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences())

    private val todayFlowData = combine(
        repository.activeHabits,
        repository.allLogs,
        _selectedDate,
        _weekStartMonday,
        _selectedSlotFilter
    ) { habits, allLogs, selectedDay, weekMonday, slotFilter ->
        val today = DateUtils.todayEpochDay()
        val doneDaysByHabit = allLogs
            .filter { it.status == LogStatus.DONE.key }
            .groupBy({ it.habitId }, { it.dateEpochDay })
            .mapValues { it.value.toSet() }

        val logsByHabitForSelected = allLogs
            .filter { it.dateEpochDay == selectedDay }
            .associateBy { it.habitId }

        val scheduledForDay = habits.filter { habit ->
            DateUtils.isScheduledOn(habit.scheduledDaysMask, selectedDay) ||
                logsByHabitForSelected.containsKey(habit.id)
        }

        val allItemsForDay = scheduledForDay
            .sortedWith(
                compareBy<HabitEntity> { TimeSlot.fromKey(it.timeSlot).order }
                    .thenBy { it.sortOrder }
                    .thenBy { it.createdAt }
            )
            .map { habit ->
                val log = logsByHabitForSelected[habit.id]
                HabitDayUiItem(
                    habit = habit,
                    status = LogStatus.fromKey(log?.status),
                    completedAtMinutes = log?.completedAtMinutes,
                    currentStreak = AnalyticsCalculator.calculateCurrentStreak(
                        habit = habit,
                        doneDays = doneDaysByHabit[habit.id].orEmpty(),
                        referenceDay = today
                    )
                )
            }

        val filteredItems = if (slotFilter == null) {
            allItemsForDay
        } else {
            allItemsForDay.filter { TimeSlot.fromKey(it.habit.timeSlot) == slotFilter }
        }

        TodayUiState(
            selectedDateEpochDay = selectedDay,
            todayEpochDay = today,
            weekStartMonday = weekMonday,
            selectedSlotFilter = slotFilter,
            items = filteredItems,
            allActiveHabitsCount = habits.size,
            doneCount = allItemsForDay.count { it.status == LogStatus.DONE },
            missedCount = allItemsForDay.count { it.status == LogStatus.MISSED },
            totalScheduledCount = allItemsForDay.size
        )
    }.flowOn(Dispatchers.Default)

    val todayState: StateFlow<TodayUiState> = todayFlowData.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        TodayUiState(
            selectedDateEpochDay = DateUtils.todayEpochDay(),
            todayEpochDay = DateUtils.todayEpochDay(),
            weekStartMonday = DateUtils.startOfWeekMonday(DateUtils.todayEpochDay()),
            selectedSlotFilter = null,
            items = emptyList(),
            allActiveHabitsCount = 0,
            doneCount = 0,
            missedCount = 0,
            totalScheduledCount = 0
        )
    )

    private data class InsightsQuery(
        val range: InsightsRange,
        val weekMonday: Long,
        val year: Int,
        val month: Int
    )

    private val insightsInput = combine(
        _insightsRange,
        _insightsWeekMonday,
        _insightsMonthYear,
        _insightsMonthNumber
    ) { range, weekMonday, year, month ->
        InsightsQuery(range, weekMonday, year, month)
    }

    val insightsState: StateFlow<InsightsUiState> = combine(
        repository.activeHabits,
        repository.allLogs,
        insightsInput
    ) { habits, logs, query ->
        val today = DateUtils.todayEpochDay()

        val snapshot = if (query.range == InsightsRange.WEEKLY) {
            AnalyticsCalculator.computeWeeklyInsights(
                habits = habits,
                allLogs = logs,
                mondayEpochDay = query.weekMonday,
                todayEpochDay = today
            )
        } else {
            AnalyticsCalculator.computeMonthlyInsights(
                habits = habits,
                allLogs = logs,
                year = query.year,
                month = query.month,
                todayEpochDay = today
            )
        }
        InsightsUiState(
            range = query.range,
            weekMondayEpochDay = query.weekMonday,
            monthYear = query.year,
            monthNumber = query.month,
            snapshot = snapshot
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            InsightsUiState(
                range = InsightsRange.WEEKLY,
                weekMondayEpochDay = DateUtils.startOfWeekMonday(DateUtils.todayEpochDay()),
                monthYear = initialCivil.year,
                monthNumber = initialCivil.month,
                snapshot = AnalyticsCalculator.computeWeeklyInsights(
                    emptyList(),
                    emptyList(),
                    DateUtils.startOfWeekMonday(DateUtils.todayEpochDay()),
                    DateUtils.todayEpochDay()
                )
            )
        )

    // --- Today Navigation & Filtering ---
    fun selectDate(epochDay: Long) {
        _selectedDate.value = epochDay
        _weekStartMonday.value = DateUtils.startOfWeekMonday(epochDay)
    }

    fun shiftWeek(deltaWeeks: Int) {
        val newMonday = _weekStartMonday.value + (deltaWeeks * 7L)
        _weekStartMonday.value = newMonday
        val currentOffset = DateUtils.dayOfWeekIndex(_selectedDate.value)
        _selectedDate.value = newMonday + currentOffset
    }

    fun jumpToToday() {
        val today = DateUtils.todayEpochDay()
        _selectedDate.value = today
        _weekStartMonday.value = DateUtils.startOfWeekMonday(today)
    }

    fun selectSlotFilter(slot: TimeSlot?) {
        _selectedSlotFilter.value = slot
    }

    // --- Habit Check-In ---
    fun toggleHabitDone(item: HabitDayUiItem) {
        val selectedDay = _selectedDate.value
        val previousLog = item.status?.let {
            HabitLogEntity(
                habitId = item.habit.id,
                dateEpochDay = selectedDay,
                status = it.key,
                completedAtMinutes = item.completedAtMinutes
            )
        }
        val newStatus = if (item.status == LogStatus.DONE) null else LogStatus.DONE
        viewModelScope.launch {
            repository.setLogStatus(item.habit.id, selectedDay, newStatus)
            if (newStatus == LogStatus.DONE) {
                _events.emit(
                    UiEvent.ShowUndoLog(
                        message = "Completed \"${item.habit.title}\"",
                        habitId = item.habit.id,
                        dateEpochDay = selectedDay,
                        previousLog = previousLog
                    )
                )
            }
        }
    }

    fun toggleHabitMissed(item: HabitDayUiItem) {
        val selectedDay = _selectedDate.value
        val previousLog = item.status?.let {
            HabitLogEntity(
                habitId = item.habit.id,
                dateEpochDay = selectedDay,
                status = it.key,
                completedAtMinutes = item.completedAtMinutes
            )
        }
        val newStatus = if (item.status == LogStatus.MISSED) null else LogStatus.MISSED
        viewModelScope.launch {
            repository.setLogStatus(item.habit.id, selectedDay, newStatus)
            if (newStatus == LogStatus.MISSED) {
                _events.emit(
                    UiEvent.ShowUndoLog(
                        message = "Marked \"${item.habit.title}\" missed",
                        habitId = item.habit.id,
                        dateEpochDay = selectedDay,
                        previousLog = previousLog
                    )
                )
            }
        }
    }

    fun undoLogChange(habitId: Long, dateEpochDay: Long, previousLog: HabitLogEntity?) {
        viewModelScope.launch {
            if (previousLog == null) {
                repository.setLogStatus(habitId, dateEpochDay, null)
            } else {
                repository.restoreLog(previousLog)
            }
        }
    }

    // --- Habit CRUD ---
    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val savedId = repository.saveHabit(habit)
            val savedHabit = habit.copy(id = savedId)
            val masterEnabled = preferences.value.masterRemindersEnabled
            ReminderScheduler.scheduleHabitReminder(appContext, savedHabit, masterEnabled)
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch {
            ReminderScheduler.cancelHabitReminder(appContext, habit.id)
            repository.deleteHabit(habit.id)
            _events.emit(UiEvent.ShowMessage("Deleted \"${habit.title}\""))
        }
    }

    // --- Insights Navigation ---
    fun setInsightsRange(range: InsightsRange) {
        _insightsRange.value = range
    }

    fun shiftInsightsPeriod(delta: Int) {
        if (_insightsRange.value == InsightsRange.WEEKLY) {
            _insightsWeekMonday.value = _insightsWeekMonday.value + (delta * 7L)
        } else {
            val (newYear, newMonth) = DateUtils.shiftMonth(
                _insightsMonthYear.value,
                _insightsMonthNumber.value,
                delta
            )
            _insightsMonthYear.value = newYear
            _insightsMonthNumber.value = newMonth
        }
    }

    // --- Settings ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepository.setThemeMode(mode) }
    }

    fun setMasterRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setMasterRemindersEnabled(enabled)
            val habits = repository.getAllHabitsOnce()
            ReminderScheduler.rescheduleAll(appContext, habits, enabled)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setHapticsEnabled(enabled) }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val habits = repository.getAllHabitsOnce()
            val logs = repository.getAllLogsOnce()
            val prefs = prefsRepository.getPreferencesOnce()
            val payload = BackupManager.buildPayload(habits, logs, prefs)
            val result = BackupManager.writeBackupToUri(appContext, uri, payload)
            _events.emit(
                UiEvent.ShowMessage(
                    if (result.isSuccess) "Backup saved successfully"
                    else "Could not save backup file"
                )
            )
        }
    }

    fun inspectBackupFile(uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.readBackupFromUri(appContext, uri)
            result.onSuccess { payload ->
                _events.emit(UiEvent.PendingBackupImport(payload))
            }.onFailure {
                _events.emit(UiEvent.ShowMessage("Invalid or corrupted backup file"))
            }
        }
    }

    fun applyBackupImport(payload: BackupPayload, replaceAll: Boolean) {
        viewModelScope.launch {
            val habits = payload.habits.map { it.toEntity() }
            val logs = payload.logs.map { it.toEntity() }
            if (replaceAll) {
                repository.replaceAllData(habits, logs)
            } else {
                repository.mergeBackupData(habits, logs)
            }
            payload.preferences?.let {
                if (replaceAll) {
                    prefsRepository.applyPreferences(it.toAppPreferences())
                }
            }
            val currentHabits = repository.getAllHabitsOnce()
            val currentPrefs = prefsRepository.getPreferencesOnce()
            ReminderScheduler.rescheduleAll(
                appContext,
                currentHabits,
                currentPrefs.masterRemindersEnabled
            )
            _events.emit(
                UiEvent.ShowMessage("Imported ${habits.size} habits and ${logs.size} logs")
            )
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            val habits = repository.getAllHabitsOnce()
            habits.forEach { ReminderScheduler.cancelHabitReminder(appContext, it.id) }
            repository.clearAllData()
            _events.emit(UiEvent.ShowMessage("All local data cleared"))
        }
    }
}
