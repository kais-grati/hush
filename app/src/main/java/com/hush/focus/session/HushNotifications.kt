package com.hush.focus.session

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hush.focus.R
import com.hush.focus.app.MainActivity
import com.hush.focus.data.repo.AchievementCatalog

object HushNotifications {

    const val CHANNEL_ONGOING = "session_ongoing"
    const val CHANNEL_ALERTS = "session_alerts"
    const val CHANNEL_DONE = "session_done"
    const val CHANNEL_PROGRESS = "progress"
    const val CHANNEL_SYNC = "sync"

    const val ID_ONGOING = 10
    const val ID_DONE = 12
    const val ID_REMINDER = 30
    const val ID_SYNC = 31

    private const val ACTION_ARM = "com.hush.focus.action.ARM"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val ongoing = NotificationChannel(
            CHANNEL_ONGOING,
            context.getString(R.string.channel_session_ongoing_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_session_ongoing_desc)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val alerts = NotificationChannel(
            CHANNEL_ALERTS,
            context.getString(R.string.channel_session_alerts_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_session_alerts_desc)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(
                android.provider.Settings.System.DEFAULT_NOTIFICATION_URI,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .build()
            )
        }
        val done = NotificationChannel(
            CHANNEL_DONE,
            context.getString(R.string.channel_session_done_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_session_done_desc)
            enableVibration(false)
        }
        val progress = NotificationChannel(
            CHANNEL_PROGRESS,
            context.getString(R.string.channel_progress_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_progress_desc)
            setShowBadge(true)
        }
        val sync = NotificationChannel(
            CHANNEL_SYNC,
            context.getString(R.string.channel_sync_name),
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = context.getString(R.string.channel_sync_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannels(listOf(ongoing, alerts, done, progress, sync))
    }

    fun ongoing(
        context: Context,
        soundName: String,
        statusText: String,
        remainingMs: Long,
        chronometer: Boolean,
        paused: Boolean,
        showToken: Boolean,
        alert: Boolean
    ): Notification {
        val accent = ContextCompat.getColor(context, R.color.accent)
        val builder = NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(accent)
            .setContentTitle(soundName)
            .setContentText(statusText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(statusText))
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openApp(context, 0))
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(
                R.drawable.ic_pause,
                context.getString(if (paused) R.string.action_resume else R.string.action_pause),
                serviceAction(context, 1, FocusSessionService.ACTION_PAUSE_TOGGLE)
            )
        if (showToken) {
            builder.addAction(
                R.drawable.ic_token,
                context.getString(R.string.notif_action_token),
                serviceAction(context, 2, FocusSessionService.ACTION_TOKEN)
            )
        }
        if (chronometer && !paused && remainingMs > 0) {
            builder
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(System.currentTimeMillis() + remainingMs)
        }
        return builder.build()
    }

    fun postLift(context: Context, graceSec: Int) {
        val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.alert))
            .setContentTitle(context.getString(R.string.notif_lift_title))
            .setContentText(context.getString(R.string.notif_lift_text, graceSec))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, 3))
        notify(context, 11, builder.build())
    }

    fun postStrike(context: Context, strikes: Int, addedSec: Int) {
        val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.alert))
            .setContentTitle(context.getString(R.string.notif_strike_title, strikes))
            .setContentText(context.getString(R.string.notif_strike_text, addedSec))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, 4))
        notify(context, 11, builder.build())
    }

    fun postTokenEmpty(context: Context) {
        val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.alert))
            .setContentTitle(context.getString(R.string.timer_token_none))
            .setContentText(context.getString(R.string.timer_waiting_sub))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, 11))
        notify(context, 11, builder.build())
    }

    fun postSpotifyProblem(context: Context) {
        val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.alert))
            .setContentTitle(context.getString(R.string.notif_spotify_title))
            .setContentText(context.getString(R.string.notif_spotify_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, 0))
        notify(context, 12, builder.build())
    }

    fun postResume(context: Context) {
        val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.alert))
            .setContentTitle(context.getString(R.string.notif_resume_title))
            .setContentText(context.getString(R.string.notif_resume_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, 10))
        notify(context, 11, builder.build())
    }

    fun postComplete(context: Context, sessionId: Long, score: Int) {
        val builder = NotificationCompat.Builder(context, CHANNEL_DONE)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.accent))
            .setContentTitle(context.getString(R.string.notif_done_title))
            .setContentText(context.getString(R.string.notif_done_text, score))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(openSummary(context, sessionId, 5))
        notify(context, ID_DONE, builder.build())
    }

    fun postAchievement(context: Context, id: String) {
        val def = AchievementCatalog.byId(id) ?: return
        val name = context.getString(def.nameRes)
        val builder = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.accent))
            .setContentTitle(context.getString(R.string.notif_achievement_title))
            .setContentText(context.getString(R.string.notif_achievement_text, name))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, 6))
        notify(context, 20 + (id.hashCode() and 0xFF), builder.build())
    }

    fun postLevelUp(context: Context, level: Int) {
        val builder = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.accent))
            .setContentTitle(context.getString(R.string.notif_level_title, level))
            .setContentText(context.getString(R.string.notif_level_text))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, 7))
        notify(context, 24, builder.build())
    }

    fun postQuestReminder(context: Context) {
        val builder = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.accent))
            .setContentTitle(context.getString(R.string.notif_quest_title))
            .setContentText(context.getString(R.string.notif_quest_text))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, 8))
        notify(context, ID_REMINDER, builder.build())
    }

    fun postNewSounds(context: Context) {
        val builder = NotificationCompat.Builder(context, CHANNEL_SYNC)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.accent))
            .setContentTitle(context.getString(R.string.notif_sync_title))
            .setContentText(context.getString(R.string.notif_sync_text))
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setAutoCancel(true)
            .setContentIntent(openApp(context, 9))
        notify(context, ID_SYNC, builder.build())
    }

    fun cancelLift(context: Context) {
        NotificationManagerCompat.from(context).cancel(11)
    }

    @SuppressLint("MissingPermission")
    private fun notify(context: Context, id: Int, notification: Notification) {
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }

    private fun openApp(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openSummary(context: Context, sessionId: Long, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_NAVIGATE_TO, MainActivity.DEST_SUMMARY)
            putExtra(MainActivity.EXTRA_SESSION_ID, sessionId)
        }
        return PendingIntent.getActivity(
            context,
            requestCode + sessionId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun serviceAction(context: Context, requestCode: Int, action: String): PendingIntent {
        val intent = Intent(context, FocusSessionService::class.java).setAction(action)
        return PendingIntent.getService(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
