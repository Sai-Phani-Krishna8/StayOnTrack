package com.example.util

import java.util.Calendar
import java.util.Locale

/**
 * Zero-dependency, API-24-compatible Gregorian calendar helper using Howard Hinnant's
 * integer civil-date algorithms. Avoids java.time desugaring overhead while staying
 * fast, allocation-light, and CPU-friendly.
 */
object DateUtils {

    private val MONTH_NAMES = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    private val MONTH_SHORT = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    // Monday = 0 .. Sunday = 6
    val WEEKDAY_SHORT = arrayOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val WEEKDAY_INITIAL = arrayOf("M", "T", "W", "T", "F", "S", "S")

    const val ALL_DAYS_MASK: Int = 0b1111111 // 127

    data class CivilDate(val year: Int, val month: Int, val day: Int)

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        return toEpochDay(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun currentMinutesOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun toEpochDay(year: Int, month: Int, day: Int): Long {
        val y = year.toLong() - if (month <= 2) 1 else 0
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val m = month.toLong()
        val doy = (153 * (m + if (m > 2) -3 else 9) + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    fun fromEpochDay(epochDay: Long): CivilDate {
        val z = epochDay + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = mp + if (mp < 10) 3 else -9
        return CivilDate(
            year = (y + if (m <= 2) 1 else 0).toInt(),
            month = m.toInt(),
            day = d.toInt()
        )
    }

    /** Returns 0 for Monday through 6 for Sunday. */
    fun dayOfWeekIndex(epochDay: Long): Int {
        // 1970-01-01 (epochDay 0) was Thursday (index 3 in Mon=0..Sun=6)
        val mod = ((epochDay + 3) % 7).toInt()
        return if (mod < 0) mod + 7 else mod
    }

    fun startOfWeekMonday(epochDay: Long): Long = epochDay - dayOfWeekIndex(epochDay)

    fun isScheduledOn(daysMask: Int, epochDay: Long): Boolean {
        val bit = 1 shl dayOfWeekIndex(epochDay)
        return (daysMask and bit) != 0
    }

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
        else -> 30
    }

    fun formatMonthYear(year: Int, month: Int): String =
        "${MONTH_NAMES[(month - 1).coerceIn(0, 11)]} $year"

    fun formatMonthShort(epochDay: Long): String {
        val date = fromEpochDay(epochDay)
        return "${MONTH_SHORT[(date.month - 1).coerceIn(0, 11)]} ${date.day}"
    }

    fun formatHeaderDate(epochDay: Long): String {
        val date = fromEpochDay(epochDay)
        val dow = WEEKDAY_SHORT[dayOfWeekIndex(epochDay)]
        return "$dow, ${MONTH_SHORT[(date.month - 1).coerceIn(0, 11)]} ${date.day}"
    }

    fun formatWeekRange(mondayEpochDay: Long): String {
        val start = fromEpochDay(mondayEpochDay)
        val end = fromEpochDay(mondayEpochDay + 6)
        return if (start.month == end.month) {
            "${MONTH_SHORT[start.month - 1]} ${start.day}–${end.day}"
        } else {
            "${MONTH_SHORT[start.month - 1]} ${start.day} – ${MONTH_SHORT[end.month - 1]} ${end.day}"
        }
    }

    fun formatTime12h(hour: Int, minute: Int): String {
        val period = if (hour < 12) "AM" else "PM"
        val h = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.getDefault(), "%d:%02d %s", h, minute, period)
    }

    fun formatMinutes12h(minutesOfDay: Int): String =
        formatTime12h((minutesOfDay / 60).coerceIn(0, 23), (minutesOfDay % 60).coerceIn(0, 59))

    fun bucketFromMinutes(minutesOfDay: Int): TimeBucket {
        val hour = (minutesOfDay / 60).coerceIn(0, 23)
        return when (hour) {
            in 5..11 -> TimeBucket.MORNING
            in 12..16 -> TimeBucket.AFTERNOON
            in 17..20 -> TimeBucket.EVENING
            else -> TimeBucket.NIGHT
        }
    }

    fun shiftMonth(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
        val total = year * 12 + (month - 1) + deltaMonths
        val newYear = Math.floorDiv(total, 12)
        val newMonth = Math.floorMod(total, 12) + 1
        return newYear to newMonth
    }
}

enum class TimeBucket(val label: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    NIGHT("Night")
}
