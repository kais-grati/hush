package com.hush.focus.data.sync.javaport;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.hush.focus.R;

/**
 * Quest-reminder notification used by the maintenance job.
 *
 * <p>Temporary subset of the Kotlin HushNotifications: the Java sync package
 * cannot reference the Kotlin session package. The full notification helper is
 * replaced when the session layer is ported. Channel, id and content match.
 */
final class SyncNotifications {

    private static final String CHANNEL_PROGRESS = "progress";
    private static final int ID_REMINDER = 30;

    private SyncNotifications() {
    }

    @SuppressLint("MissingPermission")
    static void postQuestReminder(Context context) {
        Notification notification = new NotificationCompat.Builder(context, CHANNEL_PROGRESS)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.accent))
                .setContentTitle(context.getString(R.string.notif_quest_title))
                .setContentText(context.getString(R.string.notif_quest_text))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setAutoCancel(true)
                .setContentIntent(openApp(context, 8))
                .build();
        try {
            NotificationManagerCompat.from(context).notify(ID_REMINDER, notification);
        } catch (RuntimeException ignored) {
            // Kotlin wrapped the notify call in runCatching.
        }
    }

    private static PendingIntent openApp(Context context, int requestCode) {
        Intent intent = new Intent()
                .setClassName(context, "com.hush.focus.app.MainActivity")
                .setFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                                | Intent.FLAG_ACTIVITY_SINGLE_TOP
                );
        return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
