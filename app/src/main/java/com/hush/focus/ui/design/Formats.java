package com.hush.focus.ui.design;

import android.content.Context;

import com.hush.focus.R;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Locale;

/**
 * User-facing time and date formatting helpers.
 */
public final class Formats {

    private Formats() {
    }



    /**
     * Formats the clock time for a session timestamp.
     *
     * @param totalSec the total sec
     * @return the text value
     */
    public static String clock(long totalSec) {
        long safe = Math.max(totalSec, 0L);
        long minutes = safe / 60;
        long seconds = safe % 60;
        return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds);
    }

    public static String clockMs(long ms) {
        return clock((long) (ms / 1000.0));
    }



    /**
     * Duration minutes.
     *
     * @param sec the sec
     * @return the text value
     */
    public static String durationMinutes(long sec) {
        long mins = (long) (sec / 60.0);
        if (mins >= 60) {
            long h = mins / 60;
            long m = mins % 60;
            return m == 0L ? h + " h" : h + " h " + m + " min";
        }
        return mins + " min";
    }

    public static String dayKey() {
        return dayKey(LocalDate.now());
    }

    public static String dayKey(LocalDate date) {
        return date.toString();
    }

    public static String weekdayShort(LocalDate date) {
        return date.format(DateTimeFormatter.ofPattern("EEEEE", Locale.getDefault()));
    }

    public static String hourMinute(long epochMillis) {
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(epochMillis));
    }

    public static String dateTime(long epochMillis) {
        return new SimpleDateFormat("d MMM \u00b7 HH:mm", Locale.getDefault())
                .format(new Date(epochMillis));
    }

    public static LocalDate epochToLocalDate(long epochMillis) {
        return Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public static String relative(long epochMillis) {
        return relative(epochMillis, System.currentTimeMillis());
    }



    /**
     * Relative.
     *
     * @param epochMillis the epoch millis
     * @param now the now
     * @return the text value
     */
    public static String relative(long epochMillis, long now) {
        long diff = Math.max(now - epochMillis, 0L);
        long mins = diff / 60_000;
        if (mins < 1) {
            return "just now";
        }
        if (mins < 60) {
            return mins + " min ago";
        }
        if (mins < 60 * 24) {
            return (mins / 60) + " h ago";
        }
        return (mins / (60 * 24)) + " d ago";
    }



    /**
     * Last updated.
     *
     * @param context application context
     * @param epochMillis the epoch millis
     * @return the text value
     */
    public static String lastUpdated(Context context, Long epochMillis) {
        if (epochMillis == null || epochMillis <= 0L) {
            return context.getString(R.string.offline_now);
        }
        return context.getString(R.string.offline_last_updated, relative(epochMillis));
    }

    public static String streakDays(Context context, int days) {
        return context.getString(R.string.profile_streak_days, days);
    }
}
