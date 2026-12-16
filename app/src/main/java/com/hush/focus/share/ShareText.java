package com.hush.focus.share;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import com.hush.focus.R;
import com.hush.focus.data.local.Session;
import com.hush.focus.data.local.Sound;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * Builds share text for sounds and weekly summaries.
 */
public final class ShareText {

    private ShareText() {
    }

    public static void share(Context context, String text) {
        share(context, text, context.getString(R.string.share_chooser_title));
    }



    /**
     * Opens the system share sheet for the value.
     *
     * @param context application context
     * @param text text value
     * @param title display title
     */
    public static void share(Context context, String text, String title) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, text);
        try {
            context.startActivity(Intent.createChooser(intent, title));
        } catch (ActivityNotFoundException error) {
            Toast.makeText(context, R.string.share_no_app, Toast.LENGTH_SHORT).show();
        }
    }



    /**
     * Sound text.
     *
     * @param context application context
     * @param sound sound data
     * @return the text value
     */
    public static String soundText(Context context, Sound sound) {
        if (sound.id >= 1 && sound.id <= 999_999L) {
            return context.getString(
                    R.string.share_text_sound,
                    sound.name,
                    sound.username,
                    sound.id
            );
        }
        return context.getString(
                R.string.share_text_sound_seed,
                sound.name,
                sound.username
        );
    }

    public static void shareSound(Context context, Sound sound) {
        share(context, soundText(context, sound));
    }



    /**
     * Weekly text.
     *
     * @param context application context
     * @param sessions the sessions collection
     * @param bestStreak the best streak
     * @return the text value
     */
    public static String weeklyText(Context context, List<Session> sessions, int bestStreak) {
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        ZoneId zone = ZoneId.systemDefault();

        int count = 0;
        int focused = 0;
        int scoreSum = 0;
        for (Session session : sessions) {
            if (!session.completed) {
                continue;
            }
            LocalDate day = Instant.ofEpochMilli(session.startedAt)
                    .atZone(zone)
                    .toLocalDate();
            if (day.isBefore(monday)) {
                continue;
            }
            count += 1;
            focused += session.faceDownSec;
            scoreSum += session.score;
        }
        if (count == 0) {
            return context.getString(R.string.share_card_nothing);
        }
        int avg = (int) (scoreSum / (double) count);
        String sessionsLabel = context.getResources().getQuantityString(
                R.plurals.share_week_sessions,
                count,
                count
        );
        String streakLabel = context.getResources().getQuantityString(
                R.plurals.share_week_streak,
                bestStreak,
                bestStreak
        );
        return context.getString(
                R.string.share_text_week,
                sessionsLabel,
                formatFocused(focused),
                avg,
                streakLabel
        );
    }



    /**
     * Shares week.
     *
     * @param context application context
     * @param sessions the sessions collection
     * @param bestStreak the best streak
     */
    public static void shareWeek(Context context, List<Session> sessions, int bestStreak) {
        share(context, weeklyText(context, sessions, bestStreak));
    }



    /**
     * Formats focused.
     *
     * @param seconds duration in seconds
     * @return the text value
     */
    public static String formatFocused(int seconds) {
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        return hours > 0 ? hours + "h " + minutes + "m" : minutes + "m";
    }
}
