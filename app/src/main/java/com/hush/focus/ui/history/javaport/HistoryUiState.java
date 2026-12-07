package com.hush.focus.ui.history.javaport;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.javaport.Pickup;
import com.hush.focus.data.local.javaport.PlayerState;
import com.hush.focus.data.local.javaport.Session;
import com.hush.focus.ui.design.javaport.DayBar;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Java mirror of the Kotlin {@code HistoryUiState} data class. */
public final class HistoryUiState {

    private final List<Session> sessions;
    private final List<Pickup> pickups;
    @Nullable
    private final PlayerState player;
    private final Map<Long, String> soundNames;
    private final List<DayBar> weekBars;
    private final int weekMinutes;
    private final int weekSessionCount;
    private final int weekFocusSec;
    private final int[] pickupsByHour;
    private final int longestSessionSec;
    private final int bestStreak;
    private final int bestScore;
    private final boolean loaded;

    public HistoryUiState() {
        this(
                Collections.emptyList(),
                Collections.emptyList(),
                null,
                Collections.emptyMap(),
                Collections.emptyList(),
                0,
                0,
                0,
                new int[24],
                0,
                0,
                0,
                false
        );
    }

    public HistoryUiState(
            List<Session> sessions,
            List<Pickup> pickups,
            @Nullable PlayerState player,
            Map<Long, String> soundNames,
            List<DayBar> weekBars,
            int weekMinutes,
            int weekSessionCount,
            int weekFocusSec,
            int[] pickupsByHour,
            int longestSessionSec,
            int bestStreak,
            int bestScore,
            boolean loaded
    ) {
        this.sessions = sessions;
        this.pickups = pickups;
        this.player = player;
        this.soundNames = soundNames;
        this.weekBars = weekBars;
        this.weekMinutes = weekMinutes;
        this.weekSessionCount = weekSessionCount;
        this.weekFocusSec = weekFocusSec;
        this.pickupsByHour = pickupsByHour;
        this.longestSessionSec = longestSessionSec;
        this.bestStreak = bestStreak;
        this.bestScore = bestScore;
        this.loaded = loaded;
    }

    public List<Session> getSessions() {
        return sessions;
    }

    public List<Pickup> getPickups() {
        return pickups;
    }

    @Nullable
    public PlayerState getPlayer() {
        return player;
    }

    public Map<Long, String> getSoundNames() {
        return soundNames;
    }

    public List<DayBar> getWeekBars() {
        return weekBars;
    }

    public int getWeekMinutes() {
        return weekMinutes;
    }

    public int getWeekSessionCount() {
        return weekSessionCount;
    }

    public int getWeekFocusSec() {
        return weekFocusSec;
    }

    public int[] getPickupsByHour() {
        return pickupsByHour;
    }

    public int getLongestSessionSec() {
        return longestSessionSec;
    }

    public int getBestStreak() {
        return bestStreak;
    }

    public int getBestScore() {
        return bestScore;
    }

    public boolean isLoaded() {
        return loaded;
    }
}
