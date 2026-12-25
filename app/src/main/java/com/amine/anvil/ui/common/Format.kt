package com.amine.anvil.ui.common

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private val dayMonth = SimpleDateFormat("d MMM", Locale.getDefault())
private val dayMonthYear = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
private val weekdayTime = SimpleDateFormat("EEEE, HH:mm", Locale.getDefault())

fun formatDate(millis: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = millis }
    return if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR)) {
        dayMonth.format(Date(millis))
    } else {
        dayMonthYear.format(Date(millis))
    }
}

fun formatWeekdayTime(millis: Long): String = weekdayTime.format(Date(millis))

/** "today" / "yesterday" / "6 days ago" -- the phrasing the Today screen uses. */
fun relativeDays(millis: Long): String {
    val days = daysBetween(millis, System.currentTimeMillis())
    return when {
        days <= 0L -> "today"
        days == 1L -> "yesterday"
        days < 14L -> "$days days ago"
        days < 60L -> "${days / 7} weeks ago"
        else -> formatDate(millis)
    }
}

private fun daysBetween(from: Long, to: Long): Long {
    val startOfDay = { millis: Long ->
        Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    return TimeUnit.MILLISECONDS.toDays(startOfDay(to) - startOfDay(from))
}

/** mm:ss for the rest timer and session clock. */
fun formatClock(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return "%d:%02d".format(safe / 60, safe % 60)
}

fun formatDuration(startedAt: Long, finishedAt: Long?): String {
    val end = finishedAt ?: System.currentTimeMillis()
    val minutes = TimeUnit.MILLISECONDS.toMinutes(end - startedAt)
    return if (minutes < 60) "${minutes}m" else "${minutes / 60}h ${minutes % 60}m"
}

fun gymTime(started: Long, now: Long): String {
    val seconds = ((now-started)/1000).coerceAtLeast(0)
    return "%02d:%02d:%02d".format(seconds/3600, seconds/60%60, seconds%60)
}
