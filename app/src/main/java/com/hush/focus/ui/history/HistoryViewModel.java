package com.hush.focus.ui.history;

import android.app.Application;

import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.hush.focus.app.AppContainer;
import com.hush.focus.data.local.Pickup;
import com.hush.focus.data.local.PlayerState;
import com.hush.focus.data.local.Session;
import com.hush.focus.data.local.Sound;
import com.hush.focus.data.repo.SessionRepository;
import com.hush.focus.data.repo.SoundRepository;
import com.hush.focus.ui.design.DayBar;
import com.hush.focus.ui.design.Formats;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ViewModel that exposes state and actions for the history screen.
 */
public class HistoryViewModel extends AndroidViewModel {

    private final SessionRepository sessionRepository;
    private final SoundRepository soundRepository;
    private final LiveData<PlayerState> player;

    private final MutableLiveData<List<Pickup>> pickups =
            new MutableLiveData<>(Collections.emptyList());
    private final MediatorLiveData<HistoryUiState> uiState = new MediatorLiveData<>();
    private boolean sessionsEmitted = false;



    /**
     * Creates a new HistoryViewModel instance.
     *
     * @param application application instance
     */
    public HistoryViewModel(Application application) {
        super(application);
        AppContainer container = AppContainer.get(application);
        this.sessionRepository = container.getSessionRepository();
        this.soundRepository = container.getSoundRepository();
        this.player = container.getPlayerRepository().getPlayer();

        uiState.setValue(new HistoryUiState());
        uiState.addSource(sessionRepository.getCompletedSessions(), sessions -> {
            sessionsEmitted = true;
            recompute();
        });
        uiState.addSource(player, value -> recompute());
        uiState.addSource(pickups, value -> recompute());
        uiState.addSource(soundRepository.getSounds(), sounds -> recompute());

        refreshPickups();
    }

    public LiveData<HistoryUiState> getUiState() {
        return uiState;
    }



    /**
     * Refreshes pickups.
     */
    public void refreshPickups() {
        sessionRepository.pickupsOnce().thenAccept(value ->
                pickups.postValue(value != null ? value : Collections.emptyList())
        );
    }

    public void deleteSession(long id) {
        sessionRepository.delete(id).thenRun(this::refreshPickups);
    }

    public void updateNote(long id, String note) {
        String clean = note != null ? note.trim() : "";
        sessionRepository.updateNote(id, clean.isEmpty() ? null : clean);
    }



    /**
     * Recompute.
     */
    private void recompute() {
        if (!sessionsEmitted) {
            return;
        }
        List<Session> sessions = sessionRepository.getCompletedSessions().getValue();
        if (sessions == null) {
            sessions = Collections.emptyList();
        }
        List<Sound> sounds = soundRepository.getSounds().getValue();
        Map<Long, String> names = new HashMap<>();
        if (sounds != null) {
            for (Sound sound : sounds) {
                names.put(sound.id, sound.name);
            }
        }
        List<Pickup> allPickups = pickups.getValue();
        if (allPickups == null) {
            allPickups = Collections.emptyList();
        }
        uiState.setValue(buildState(
                sessions,
                player.getValue(),
                allPickups,
                names
        ));
    }



    /**
     * Builds state.
     *
     * @param sessions the sessions collection
     * @param player the player
     * @param allPickups the all pickups collection
     * @param names the names map
     * @return the resulting value
     */
    private HistoryUiState buildState(
            List<Session> sessions,
            @Nullable PlayerState player,
            List<Pickup> allPickups,
            Map<Long, String> names
    ) {
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.minusDays(6);
        List<Session> weekSessions = new ArrayList<>();
        Map<LocalDate, List<Session>> byDay = new HashMap<>();
        for (Session session : sessions) {
            LocalDate day = Formats.epochToLocalDate(session.startedAt);
            if (!day.isBefore(weekStart) && !day.isAfter(today)) {
                weekSessions.add(session);
                List<Session> bucket = byDay.get(day);
                if (bucket == null) {
                    bucket = new ArrayList<>();
                    byDay.put(day, bucket);
                }
                bucket.add(session);
            }
        }
        List<DayBar> bars = new ArrayList<>(7);
        for (long offset = 0L; offset <= 6L; offset++) {
            LocalDate date = weekStart.plusDays(offset);
            List<Session> daySessions = byDay.get(date);
            int seconds = 0;
            if (daySessions != null) {
                for (Session session : daySessions) {
                    seconds += session.faceDownSec;
                }
            }
            bars.add(new DayBar(Formats.weekdayShort(date), seconds / 60, date.equals(today)));
        }
        int focusSec = 0;
        for (Session session : weekSessions) {
            focusSec += session.faceDownSec;
        }
        int[] hourCounts = new int[24];
        for (Pickup pickup : allPickups) {
            int hour = Instant.ofEpochMilli(pickup.timestamp)
                    .atZone(ZoneId.systemDefault())
                    .getHour();
            hourCounts[hour] = hourCounts[hour] + 1;
        }
        int longest = 0;
        int bestScore = 0;
        for (Session session : sessions) {
            longest = Math.max(longest, session.faceDownSec);
            bestScore = Math.max(bestScore, session.score);
        }
        return new HistoryUiState(
                sessions,
                allPickups,
                player,
                names,
                bars,
                focusSec / 60,
                weekSessions.size(),
                focusSec,
                hourCounts,
                longest,
                player != null ? player.bestStreak : 0,
                bestScore,
                true
        );
    }
}
