package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * API 24-safe local calendar & time utilities built on java.util.Calendar.
 * Epoch day is represented as days since 1970-01-01 in the user's local timezone.
 */
object DateTimeUtils {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        return toEpochDay(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
    }

    fun currentMinuteOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun toEpochDay(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, dayOfMonth, 0, 0, 0)
        }
        return floor(utc.timeInMillis.toDouble() / MILLIS_PER_DAY.toDouble()).toLong()
    }

    fun calendarFromEpochDay(epochDay: Long): Calendar {
        val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        return Calendar.getInstance().apply {
            clear()
            set(
                utc.get(Calendar.YEAR),
                utc.get(Calendar.MONTH),
                utc.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
        }
    }

    fun millisAt(epochDay: Long, minuteOfDay: Int): Long {
        val cal = calendarFromEpochDay(epochDay)
        cal.set(Calendar.HOUR_OF_DAY, (minuteOfDay / 60).coerceIn(0, 23))
        cal.set(Calendar.MINUTE, (minuteOfDay % 60).coerceIn(0, 59))
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /** Returns 0 = Monday .. 6 = Sunday */
    fun dayOfWeekIndex(epochDay: Long): Int {
        val cal = calendarFromEpochDay(epochDay)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    fun formatDateFull(epochDay: Long): String {
        val cal = calendarFromEpochDay(epochDay)
        return SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(cal.time)
    }

    fun formatDateMedium(epochDay: Long): String {
        val cal = calendarFromEpochDay(epochDay)
        return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(cal.time)
    }

    fun formatDateShort(epochDay: Long): String {
        val cal = calendarFromEpochDay(epochDay)
        return SimpleDateFormat("MMM d", Locale.getDefault()).format(cal.time)
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    fun formatDayOfWeekShort(epochDay: Long): String {
        val cal = calendarFromEpochDay(epochDay)
        return SimpleDateFormat("EEE", Locale.getDefault()).format(cal.time)
    }

    fun dayOfMonth(epochDay: Long): Int = calendarFromEpochDay(epochDay).get(Calendar.DAY_OF_MONTH)

    fun yearMonthOf(epochDay: Long): Pair<Int, Int> {
        val cal = calendarFromEpochDay(epochDay)
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun formatTime(minuteOfDay: Int, use24Hour: Boolean): String {
        val clamped = minuteOfDay.coerceIn(0, 1439)
        val h = clamped / 60
        val m = clamped % 60
        return if (use24Hour) {
            String.format(Locale.getDefault(), "%02d:%02d", h, m)
        } else {
            val amPm = if (h < 12) "AM" else "PM"
            val displayH = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            String.format(Locale.getDefault(), "%d:%02d %s", displayH, m, amPm)
        }
    }

    fun formatHourLabel(hour: Int, use24Hour: Boolean): String {
        val h = hour.coerceIn(0, 23)
        return if (use24Hour) {
            String.format(Locale.getDefault(), "%02d:00", h)
        } else {
            when {
                h == 0 -> "12 AM"
                h < 12 -> "$h AM"
                h == 12 -> "12 PM"
                else -> "${h - 12} PM"
            }
        }
    }

    fun formatDuration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun snapMinutes(rawMinutes: Int, snapInterval: Int): Int {
        val step = snapInterval.coerceAtLeast(5)
        return ((rawMinutes.toFloat() / step).roundToInt() * step).coerceIn(0, 1440 - step)
    }

    fun formatRepeatMask(mask: Int): String {
        if (mask == 0) return "Once"
        if (mask == 0b1111111) return "Every day"
        if (mask == 0b0011111) return "Weekdays"
        if (mask == 0b1100000) return "Weekends"
        val labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        return labels.filterIndexed { idx, _ -> (mask and (1 shl idx)) != 0 }.joinToString(", ")
    }

    fun computeNextCountdownTargetMillis(entity: CountdownEntity, nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = calendarFromEpochDay(entity.targetDateEpochDay).apply {
            set(Calendar.HOUR_OF_DAY, entity.targetMinute / 60)
            set(Calendar.MINUTE, entity.targetMinute % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (entity.recurrence == CountdownRecurrence.NONE) return cal.timeInMillis
        var guard = 0
        while (cal.timeInMillis <= nowMillis && guard < 200) {
            when (entity.recurrence) {
                CountdownRecurrence.WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 7)
                CountdownRecurrence.MONTHLY -> cal.add(Calendar.MONTH, 1)
                CountdownRecurrence.YEARLY -> cal.add(Calendar.YEAR, 1)
            }
            guard++
        }
        return cal.timeInMillis
    }

    fun matchesRecurrence(activity: TimelineActivityEntity, targetEpochDay: Long): Boolean {
        if (activity.dateEpochDay == targetEpochDay) return true
        if (targetEpochDay < activity.dateEpochDay) return false
        return when (activity.recurrenceRule) {
            RecurrenceRule.DAILY -> true
            RecurrenceRule.WEEKDAYS -> dayOfWeekIndex(targetEpochDay) in 0..4
            RecurrenceRule.WEEKLY -> dayOfWeekIndex(targetEpochDay) == dayOfWeekIndex(activity.dateEpochDay)
            else -> false
        }
    }

    fun formatTimestamp(millis: Long): String {
        return SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(millis))
    }
}
