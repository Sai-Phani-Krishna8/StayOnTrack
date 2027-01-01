package com.example.domain

import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.model.LogStatus
import com.example.data.model.TimeSlot
import com.example.util.DateUtils
import com.example.util.TimeBucket

data class DayBarPoint(
    val epochDay: Long,
    val label: String,
    val doneCount: Int,
    val scheduledCount: Int,
    val rate: Float
)

data class MonthHeatmapCell(
    val epochDay: Long,
    val dayOfMonth: Int,
    val doneCount: Int,
    val scheduledCount: Int,
    val rate: Float,
    val isFuture: Boolean
)

data class HabitBreakdownItem(
    val habit: HabitEntity,
    val doneCount: Int,
    val missedCount: Int,
    val scheduledCount: Int,
    val completionRate: Float,
    val currentStreak: Int
)

data class TimeSlotActivity(
    val bucket: TimeBucket,
    val count: Int,
    val share: Float
)

data class InsightsSnapshot(
    val completionRatePercent: Int,
    val bestStreakDays: Int,
    val totalDoneCount: Int,
    val totalMissedCount: Int,
    val peakTimeBucket: TimeBucket?,
    val weeklyBars: List<DayBarPoint>,
    val monthCells: List<MonthHeatmapCell>,
    val monthLeadingEmptyCells: Int,
    val habitBreakdown: List<HabitBreakdownItem>,
    val timeOfDayActivity: List<TimeSlotActivity>,
    val hasAnyLogsInRange: Boolean
)

object AnalyticsCalculator {

    /**
     * Calculates the current consecutive scheduled-day streak for a single habit up to [referenceDay].
     * If today isn't logged yet, it checks backward starting from the previous scheduled day.
     */
    fun calculateCurrentStreak(
        habit: HabitEntity,
        doneDays: Set<Long>,
        referenceDay: Long
    ): Int {
        if (doneDays.isEmpty() || habit.scheduledDaysMask == 0) return 0
        var streak = 0
        var day = referenceDay
        // If today is scheduled and not yet completed, don't break streak before checking yesterday
        if (DateUtils.isScheduledOn(habit.scheduledDaysMask, day) && !doneDays.contains(day)) {
            day -= 1
        }
        var checked = 0
        while (checked < 365) {
            if (DateUtils.isScheduledOn(habit.scheduledDaysMask, day)) {
                if (doneDays.contains(day)) {
                    streak++
                } else {
                    break
                }
            }
            day -= 1
            checked++
        }
        return streak
    }

    fun calculateBestStreak(
        habit: HabitEntity,
        doneDays: Set<Long>
    ): Int {
        if (doneDays.isEmpty()) return 0
        val sortedDays = doneDays.sorted()
        var best = 0
        var current = 0
        var lastDay: Long? = null

        for (day in sortedDays) {
            if (lastDay == null) {
                current = 1
            } else {
                // Check if any scheduled day between lastDay and day was skipped
                var missedScheduled = false
                var between = lastDay + 1
                while (between < day) {
                    if (DateUtils.isScheduledOn(habit.scheduledDaysMask, between)) {
                        missedScheduled = true
                        break
                    }
                    between++
                }
                current = if (!missedScheduled) current + 1 else 1
            }
            if (current > best) best = current
            lastDay = day
        }
        return best
    }

    fun computeWeeklyInsights(
        habits: List<HabitEntity>,
        allLogs: List<HabitLogEntity>,
        mondayEpochDay: Long,
        todayEpochDay: Long
    ): InsightsSnapshot {
        val endDay = mondayEpochDay + 6
        return computeRangeInsights(
            habits = habits,
            allLogs = allLogs,
            rangeStart = mondayEpochDay,
            rangeEnd = endDay,
            todayEpochDay = todayEpochDay,
            weekMonday = mondayEpochDay,
            monthYear = null
        )
    }

    fun computeMonthlyInsights(
        habits: List<HabitEntity>,
        allLogs: List<HabitLogEntity>,
        year: Int,
        month: Int,
        todayEpochDay: Long
    ): InsightsSnapshot {
        val startDay = DateUtils.toEpochDay(year, month, 1)
        val totalDays = DateUtils.daysInMonth(year, month)
        val endDay = startDay + totalDays - 1
        val weekMonday = DateUtils.startOfWeekMonday(todayEpochDay)
        return computeRangeInsights(
            habits = habits,
            allLogs = allLogs,
            rangeStart = startDay,
            rangeEnd = endDay,
            todayEpochDay = todayEpochDay,
            weekMonday = weekMonday,
            monthYear = year to month
        )
    }

    private fun computeRangeInsights(
        habits: List<HabitEntity>,
        allLogs: List<HabitLogEntity>,
        rangeStart: Long,
        rangeEnd: Long,
        todayEpochDay: Long,
        weekMonday: Long,
        monthYear: Pair<Int, Int>?
    ): InsightsSnapshot {
        val activeHabits = habits.filter { !it.isArchived }
        val activeHabitIds = activeHabits.map { it.id }.toSet()

        val logsByHabitAll = allLogs
            .filter { it.habitId in activeHabitIds }
            .groupBy { it.habitId }

        val logsInRange = allLogs.filter {
            it.habitId in activeHabitIds && it.dateEpochDay in rangeStart..rangeEnd
        }

        val logsByDayInRange = logsInRange.groupBy { it.dateEpochDay }

        var totalDone = 0
        var totalMissed = 0
        var totalScheduled = 0

        for (day in rangeStart..rangeEnd) {
            if (day > todayEpochDay) continue
            val dayLogs = logsByDayInRange[day].orEmpty()
            val doneToday = dayLogs.count { it.status == LogStatus.DONE.key }
            val missedToday = dayLogs.count { it.status == LogStatus.MISSED.key }
            val scheduledToday = activeHabits.count { DateUtils.isScheduledOn(it.scheduledDaysMask, day) }
            totalDone += doneToday
            totalMissed += missedToday
            totalScheduled += maxOf(scheduledToday, doneToday + missedToday)
        }

        val completionRate = if (totalScheduled > 0) {
            ((totalDone.toFloat() / totalScheduled.toFloat()) * 100f).toInt().coerceIn(0, 100)
        } else 0

        // Weekly bars (always Mon..Sun of selected week)
        val weeklyBars = (0L..6L).map { offset ->
            val day = weekMonday + offset
            val dayLogs = allLogs.filter { it.habitId in activeHabitIds && it.dateEpochDay == day }
            val done = dayLogs.count { it.status == LogStatus.DONE.key }
            val scheduled = activeHabits.count { DateUtils.isScheduledOn(it.scheduledDaysMask, day) }
            DayBarPoint(
                epochDay = day,
                label = DateUtils.WEEKDAY_SHORT[offset.toInt()],
                doneCount = done,
                scheduledCount = scheduled,
                rate = if (scheduled > 0) (done.toFloat() / scheduled.toFloat()).coerceIn(0f, 1f) else 0f
            )
        }

        // Monthly heatmap grid
        val monthLeadingEmpty: Int
        val monthCells: List<MonthHeatmapCell>
        if (monthYear != null) {
            val (y, m) = monthYear
            val firstDay = DateUtils.toEpochDay(y, m, 1)
            val daysCount = DateUtils.daysInMonth(y, m)
            monthLeadingEmpty = DateUtils.dayOfWeekIndex(firstDay)
            monthCells = (0 until daysCount).map { idx ->
                val day = firstDay + idx
                val dayLogs = logsByDayInRange[day].orEmpty()
                val done = dayLogs.count { it.status == LogStatus.DONE.key }
                val scheduled = activeHabits.count { DateUtils.isScheduledOn(it.scheduledDaysMask, day) }
                MonthHeatmapCell(
                    epochDay = day,
                    dayOfMonth = idx + 1,
                    doneCount = done,
                    scheduledCount = scheduled,
                    rate = if (scheduled > 0) (done.toFloat() / scheduled.toFloat()).coerceIn(0f, 1f) else 0f,
                    isFuture = day > todayEpochDay
                )
            }
        } else {
            monthLeadingEmpty = 0
            monthCells = emptyList()
        }

        // Habit breakdown & best streak
        var overallBestStreak = 0
        val breakdown = activeHabits.map { habit ->
            val allHabitLogs = logsByHabitAll[habit.id].orEmpty()
            val allDoneDays = allHabitLogs
                .filter { it.status == LogStatus.DONE.key }
                .map { it.dateEpochDay }
                .toSet()

            val bestForHabit = calculateBestStreak(habit, allDoneDays)
            if (bestForHabit > overallBestStreak) overallBestStreak = bestForHabit
            val currentStreak = calculateCurrentStreak(habit, allDoneDays, todayEpochDay)

            val rangeHabitLogs = allHabitLogs.filter { it.dateEpochDay in rangeStart..rangeEnd }
            val doneInRange = rangeHabitLogs.count { it.status == LogStatus.DONE.key }
            val missedInRange = rangeHabitLogs.count { it.status == LogStatus.MISSED.key }
            var scheduledInRange = 0
            for (day in rangeStart..rangeEnd) {
                if (day <= todayEpochDay && DateUtils.isScheduledOn(habit.scheduledDaysMask, day)) {
                    scheduledInRange++
                }
            }
            val denom = maxOf(scheduledInRange, doneInRange + missedInRange)
            val rate = if (denom > 0) (doneInRange.toFloat() / denom.toFloat()).coerceIn(0f, 1f) else 0f

            HabitBreakdownItem(
                habit = habit,
                doneCount = doneInRange,
                missedCount = missedInRange,
                scheduledCount = denom,
                completionRate = rate,
                currentStreak = currentStreak
            )
        }.sortedWith(compareByDescending<HabitBreakdownItem> { it.doneCount }.thenByDescending { it.completionRate })

        // Time-of-day activity distribution based on completion timestamps (falling back to slot if null)
        val bucketCounts = mutableMapOf(
            TimeBucket.MORNING to 0,
            TimeBucket.AFTERNOON to 0,
            TimeBucket.EVENING to 0,
            TimeBucket.NIGHT to 0
        )
        val habitSlotMap = activeHabits.associate { it.id to TimeSlot.fromKey(it.timeSlot) }

        val doneLogsInRange = logsInRange.filter { it.status == LogStatus.DONE.key }
        for (log in doneLogsInRange) {
            val bucket = if (log.completedAtMinutes != null) {
                DateUtils.bucketFromMinutes(log.completedAtMinutes)
            } else {
                when (habitSlotMap[log.habitId]) {
                    TimeSlot.MORNING -> TimeBucket.MORNING
                    TimeSlot.AFTERNOON -> TimeBucket.AFTERNOON
                    TimeSlot.EVENING -> TimeBucket.EVENING
                    else -> TimeBucket.AFTERNOON
                }
            }
            bucketCounts[bucket] = (bucketCounts[bucket] ?: 0) + 1
        }

        val totalBucketCount = bucketCounts.values.sum()
        val timeActivity = TimeBucket.entries.map { bucket ->
            val count = bucketCounts[bucket] ?: 0
            TimeSlotActivity(
                bucket = bucket,
                count = count,
                share = if (totalBucketCount > 0) count.toFloat() / totalBucketCount.toFloat() else 0f
            )
        }
        val peakBucket = if (totalBucketCount > 0) {
            timeActivity.maxByOrNull { it.count }?.bucket
        } else null

        return InsightsSnapshot(
            completionRatePercent = completionRate,
            bestStreakDays = overallBestStreak,
            totalDoneCount = totalDone,
            totalMissedCount = totalMissed,
            peakTimeBucket = peakBucket,
            weeklyBars = weeklyBars,
            monthCells = monthCells,
            monthLeadingEmptyCells = monthLeadingEmpty,
            habitBreakdown = breakdown,
            timeOfDayActivity = timeActivity,
            hasAnyLogsInRange = logsInRange.isNotEmpty()
        )
    }
}
