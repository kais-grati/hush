package com.hush.focus.ui.design.javaport;

import java.util.Objects;

/** One bar in {@link WeeklyBarsView}; Java equivalent of the Kotlin data class. */
public final class DayBar {
    private final String label;
    private final int minutes;
    private final boolean today;

    public DayBar(String label, int minutes, boolean isToday) {
        this.label = label;
        this.minutes = minutes;
        this.today = isToday;
    }

    public String getLabel() {
        return label;
    }

    public int getMinutes() {
        return minutes;
    }

    public boolean isToday() {
        return today;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof DayBar)) {
            return false;
        }
        DayBar that = (DayBar) other;
        return minutes == that.minutes
                && today == that.today
                && Objects.equals(label, that.label);
    }

    @Override
    public int hashCode() {
        return Objects.hash(label, minutes, today);
    }

    @Override
    public String toString() {
        return "DayBar(label=" + label + ", minutes=" + minutes + ", isToday=" + today + ")";
    }
}
