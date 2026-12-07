package com.hush.focus.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.hush.focus.R
import com.hush.focus.data.local.Session
import com.hush.focus.data.local.Sound
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

object ShareText {

    fun share(context: Context, text: String, title: String = context.getString(R.string.share_chooser_title)) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            context.startActivity(Intent.createChooser(intent, title))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.share_no_app, Toast.LENGTH_SHORT).show()
        }
    }

    fun soundText(context: Context, sound: Sound): String {
        return if (sound.id in 1..999_999) {
            context.getString(R.string.share_text_sound, sound.name, sound.username, sound.id)
        } else {
            context.getString(R.string.share_text_sound_seed, sound.name, sound.username)
        }
    }

    fun shareSound(context: Context, sound: Sound) {
        share(context, soundText(context, sound))
    }

    fun weeklyText(context: Context, sessions: List<Session>, bestStreak: Int): String {
        val today = LocalDate.now()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val zone = ZoneId.systemDefault()
        val week = sessions.filter { session ->
            session.completed &&
                Instant.ofEpochMilli(session.startedAt).atZone(zone).toLocalDate() >= monday
        }
        if (week.isEmpty()) return context.getString(R.string.share_card_nothing)
        val focused = week.sumOf { it.faceDownSec }
        val avg = (week.map { it.score }.average()).toInt()
        val sessionsLabel = context.resources.getQuantityString(
            R.plurals.share_week_sessions,
            week.size,
            week.size
        )
        val streakLabel = context.resources.getQuantityString(
            R.plurals.share_week_streak,
            bestStreak,
            bestStreak
        )
        return context.getString(
            R.string.share_text_week,
            sessionsLabel,
            formatFocused(focused),
            avg,
            streakLabel
        )
    }

    fun shareWeek(context: Context, sessions: List<Session>, bestStreak: Int) {
        share(context, weeklyText(context, sessions, bestStreak))
    }

    fun formatFocused(seconds: Int): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }
}
