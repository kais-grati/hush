package com.hush.focus.ui.design

import android.content.Context
import com.hush.focus.R
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

object Formats {
    fun clock(totalSec: Long): String {
        val safe = totalSec.coerceAtLeast(0)
        val minutes = safe / 60
        val seconds = safe % 60
        return "%d:%02d".format(minutes, seconds)
    }

    fun clockMs(ms: Long): String = clock((ms / 1000.0).toLong())

    fun durationMinutes(sec: Long): String {
        val mins = (sec / 60.0).toLong()
        return if (mins >= 60) {
            val h = mins / 60
            val m = mins % 60
            if (m == 0L) "$h h" else "$h h $m min"
        } else "$mins min"
    }

    fun dayKey(date: LocalDate = LocalDate.now()): String = date.toString()

    fun weekdayShort(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("EEEEE", Locale.getDefault()))

    fun hourMinute(epochMillis: Long): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMillis))

    fun dateTime(epochMillis: Long): String =
        SimpleDateFormat("d MMM · HH:mm", Locale.getDefault()).format(Date(epochMillis))

    fun epochToLocalDate(epochMillis: Long): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()

    fun relative(epochMillis: Long, now: Long = System.currentTimeMillis()): String {
        val diff = (now - epochMillis).coerceAtLeast(0)
        val mins = diff / 60_000
        return when {
            mins < 1 -> "just now"
            mins < 60 -> "$mins min ago"
            mins < 60 * 24 -> "${mins / 60} h ago"
            else -> "${mins / (60 * 24)} d ago"
        }
    }

    fun lastUpdated(context: Context, epochMillis: Long?): String {
        if (epochMillis == null || epochMillis <= 0L) return context.getString(R.string.offline_now)
        val relative = relative(epochMillis)
        return context.getString(R.string.offline_last_updated, relative)
    }

    fun streakDays(context: Context, days: Int): String =
        if (days == 1) context.getString(R.string.profile_streak_days, days)
        else context.getString(R.string.profile_streak_days, days)
}
