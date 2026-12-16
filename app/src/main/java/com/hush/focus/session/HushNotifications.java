package com.hush.focus.session;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.provider.Settings;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.hush.focus.R;
import com.hush.focus.ui.MainActivity;
import com.hush.focus.data.repo.AchievementCatalog;

import java.util.Arrays;

/**
 * Builds and posts the app's notifications.
 */
public final class HushNotifications {

    public static final String CHANNEL_ONGOING = "session_ongoing";
    public static final String CHANNEL_ALERTS = "session_alerts";
    public static final String CHANNEL_DONE = "session_done";
    public static final String CHANNEL_PROGRESS = "progress";
    public static final String CHANNEL_SYNC = "sync";

    public static final int ID_ONGOING = 10;
    public static final int ID_DONE = 12;
    public static final int ID_REMINDER = 30;
    public static final int ID_SYNC = 31;

    private HushNotifications() {
    }



    /**
     * Creates channels.
     *
     * @param context application context
     */
    public static void createChannels(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        NotificationChannel ongoing = new NotificationChannel(
                CHANNEL_ONGOING,
                context.getString(R.string.channel_session_ongoing_name),
                NotificationManager.IMPORTANCE_LOW
        );
        ongoing.setDescription(context.getString(R.string.channel_session_ongoing_desc));
        ongoing.setShowBadge(false);
        ongoing.setSound(null, null);
        ongoing.enableVibration(false);
        ongoing.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);

        NotificationChannel alerts = new NotificationChannel(
                CHANNEL_ALERTS,
                context.getString(R.string.channel_session_alerts_name),
                NotificationManager.IMPORTANCE_HIGH
        );
        alerts.setDescription(context.getString(R.string.channel_session_alerts_desc));
        alerts.enableVibration(false);
        alerts.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        alerts.setSound(
                Settings.System.DEFAULT_NOTIFICATION_URI,
                new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .build()
        );

        NotificationChannel done = new NotificationChannel(
                CHANNEL_DONE,
                context.getString(R.string.channel_session_done_name),
                NotificationManager.IMPORTANCE_DEFAULT
        );
        done.setDescription(context.getString(R.string.channel_session_done_desc));
        done.enableVibration(false);

        NotificationChannel progress = new NotificationChannel(
                CHANNEL_PROGRESS,
                context.getString(R.string.channel_progress_name),
                NotificationManager.IMPORTANCE_LOW
        );
        progress.setDescription(context.getString(R.string.channel_progress_desc));
        progress.setShowBadge(true);

        NotificationChannel sync = new NotificationChannel(
                CHANNEL_SYNC,
                context.getString(R.string.channel_sync_name),
                NotificationManager.IMPORTANCE_MIN
        );
        sync.setDescription(context.getString(R.string.channel_sync_desc));
        sync.setShowBadge(false);

        manager.createNotificationChannels(Arrays.asList(ongoing, alerts, done, progress, sync));
    }



    /**
     * Handles going.
     *
     * @param context application context
     * @param soundName the sound name
     * @param statusText the status text
     * @param remainingMs the remaining ms
     * @param chronometer the chronometer
     * @param paused the paused
     * @param showToken the show token
     * @param alert the alert
     * @return the resulting value
     */
    public static Notification ongoing(
            Context context,
            String soundName,
            String statusText,
            long remainingMs,
            boolean chronometer,
            boolean paused,
            boolean showToken,
            boolean alert
    ) {
        int accent = ContextCompat.getColor(context, R.color.accent);
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ONGOING)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(accent)
                        .setContentTitle(soundName)
                        .setContentText(statusText)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(statusText))
                        .setOngoing(true)
                        .setSilent(true)
                        .setOnlyAlertOnce(true)
                        .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setContentIntent(openApp(context, 0))
                        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                        .addAction(
                                R.drawable.ic_pause,
                                context.getString(paused
                                        ? R.string.action_resume
                                        : R.string.action_pause),
                                serviceAction(context, 1, FocusSessionService.ACTION_PAUSE_TOGGLE)
                        );
        if (showToken) {
            builder.addAction(
                    R.drawable.ic_token,
                    context.getString(R.string.notif_action_token),
                    serviceAction(context, 2, FocusSessionService.ACTION_TOKEN)
            );
        }
        if (chronometer && !paused && remainingMs > 0) {
            builder
                    .setUsesChronometer(true)
                    .setChronometerCountDown(true)
                    .setWhen(System.currentTimeMillis() + remainingMs);
        }
        return builder.build();
    }



    /**
     * Post lift.
     *
     * @param context application context
     * @param graceSec the grace sec
     */
    public static void postLift(Context context, int graceSec) {
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ALERTS)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(ContextCompat.getColor(context, R.color.alert))
                        .setContentTitle(context.getString(R.string.notif_lift_title))
                        .setContentText(context.getString(R.string.notif_lift_text, graceSec))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setAutoCancel(true)
                        .setContentIntent(openApp(context, 3));
        notify(context, 11, builder.build());
    }



    /**
     * Post strike.
     *
     * @param context application context
     * @param strikes the strikes
     * @param addedSec the added sec
     */
    public static void postStrike(Context context, int strikes, int addedSec) {
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ALERTS)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(ContextCompat.getColor(context, R.color.alert))
                        .setContentTitle(context.getString(R.string.notif_strike_title, strikes))
                        .setContentText(context.getString(R.string.notif_strike_text, addedSec))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setAutoCancel(true)
                        .setContentIntent(openApp(context, 4));
        notify(context, 11, builder.build());
    }



    /**
     * Post token empty.
     *
     * @param context application context
     */
    public static void postTokenEmpty(Context context) {
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ALERTS)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(ContextCompat.getColor(context, R.color.alert))
                        .setContentTitle(context.getString(R.string.timer_token_none))
                        .setContentText(context.getString(R.string.timer_waiting_sub))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true)
                        .setContentIntent(openApp(context, 11));
        notify(context, 11, builder.build());
    }



    /**
     * Post spotify problem.
     *
     * @param context application context
     */
    public static void postSpotifyProblem(Context context) {
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ALERTS)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(ContextCompat.getColor(context, R.color.alert))
                        .setContentTitle(context.getString(R.string.notif_spotify_title))
                        .setContentText(context.getString(R.string.notif_spotify_text))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_ERROR)
                        .setAutoCancel(true)
                        .setContentIntent(openApp(context, 0));
        notify(context, 12, builder.build());
    }



    /**
     * Post resume.
     *
     * @param context application context
     */
    public static void postResume(Context context) {
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ALERTS)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(ContextCompat.getColor(context, R.color.alert))
                        .setContentTitle(context.getString(R.string.notif_resume_title))
                        .setContentText(context.getString(R.string.notif_resume_text))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setAutoCancel(true)
                        .setContentIntent(openApp(context, 10));
        notify(context, 11, builder.build());
    }



    /**
     * Post complete.
     *
     * @param context application context
     * @param sessionId the session id
     * @param score session score
     */
    public static void postComplete(Context context, long sessionId, int score) {
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_DONE)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(ContextCompat.getColor(context, R.color.accent))
                        .setContentTitle(context.getString(R.string.notif_done_title))
                        .setContentText(context.getString(R.string.notif_done_text, score))
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setCategory(NotificationCompat.CATEGORY_STATUS)
                        .setAutoCancel(true)
                        .setContentIntent(openSummary(context, sessionId, 5));
        notify(context, ID_DONE, builder.build());
    }



    /**
     * Post achievement.
     *
     * @param context application context
     * @param id record identifier
     */
    public static void postAchievement(Context context, String id) {
        int nameRes = AchievementCatalog.nameRes(id);
        if (nameRes == 0) {
            return;
        }
        String name = context.getString(nameRes);
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_PROGRESS)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(ContextCompat.getColor(context, R.color.accent))
                        .setContentTitle(context.getString(R.string.notif_achievement_title))
                        .setContentText(context.getString(R.string.notif_achievement_text, name))
                        .setPriority(NotificationCompat.PRIORITY_LOW)
                        .setAutoCancel(true)
                        .setContentIntent(openApp(context, 6));
        notify(context, 20 + (id.hashCode() & 0xFF), builder.build());
    }



    /**
     * Post level up.
     *
     * @param context application context
     * @param level player level
     */
    public static void postLevelUp(Context context, int level) {
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_PROGRESS)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(ContextCompat.getColor(context, R.color.accent))
                        .setContentTitle(context.getString(R.string.notif_level_title, level))
                        .setContentText(context.getString(R.string.notif_level_text))
                        .setPriority(NotificationCompat.PRIORITY_LOW)
                        .setAutoCancel(true)
                        .setContentIntent(openApp(context, 7));
        notify(context, 24, builder.build());
    }



    /**
     * Post quest reminder.
     *
     * @param context application context
     */
    public static void postQuestReminder(Context context) {
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_PROGRESS)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(ContextCompat.getColor(context, R.color.accent))
                        .setContentTitle(context.getString(R.string.notif_quest_title))
                        .setContentText(context.getString(R.string.notif_quest_text))
                        .setPriority(NotificationCompat.PRIORITY_LOW)
                        .setAutoCancel(true)
                        .setContentIntent(openApp(context, 8));
        notify(context, ID_REMINDER, builder.build());
    }



    /**
     * Post new sounds.
     *
     * @param context application context
     */
    public static void postNewSounds(Context context) {
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_SYNC)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(ContextCompat.getColor(context, R.color.accent))
                        .setContentTitle(context.getString(R.string.notif_sync_title))
                        .setContentText(context.getString(R.string.notif_sync_text))
                        .setPriority(NotificationCompat.PRIORITY_MIN)
                        .setAutoCancel(true)
                        .setContentIntent(openApp(context, 9));
        notify(context, ID_SYNC, builder.build());
    }

    public static void cancelLift(Context context) {
        NotificationManagerCompat.from(context).cancel(11);
    }



    /**
     * Posts the notification.
     *
     * @param context application context
     * @param id record identifier
     * @param notification the notification
     */
    @SuppressLint("MissingPermission")
    private static void notify(Context context, int id, Notification notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification);
        } catch (RuntimeException ignored) {

        }
    }



    /**
     * Opens app.
     *
     * @param context application context
     * @param requestCode the request code
     * @return the resulting value
     */
    private static PendingIntent openApp(Context context, int requestCode) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }



    /**
     * Opens summary.
     *
     * @param context application context
     * @param sessionId the session id
     * @param requestCode the request code
     * @return the resulting value
     */
    private static PendingIntent openSummary(Context context, long sessionId, int requestCode) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(MainActivity.EXTRA_NAVIGATE_TO, MainActivity.DEST_SUMMARY);
        intent.putExtra(MainActivity.EXTRA_SESSION_ID, sessionId);
        return PendingIntent.getActivity(
                context,
                requestCode + (int) sessionId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }



    /**
     * Service action.
     *
     * @param context application context
     * @param requestCode the request code
     * @param action the action
     * @return the resulting value
     */
    private static PendingIntent serviceAction(Context context, int requestCode, String action) {
        Intent intent = new Intent(context, FocusSessionService.class).setAction(action);
        return PendingIntent.getService(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
