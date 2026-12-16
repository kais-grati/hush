package com.hush.focus.ui.summary;

import android.app.Application;

import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.hush.focus.app.AppContainer;
import com.hush.focus.data.local.Pickup;
import com.hush.focus.data.local.Session;
import com.hush.focus.data.local.Sound;
import com.hush.focus.data.repo.SessionRepository;
import com.hush.focus.data.repo.SoundRepository;

import java.util.Collections;
import java.util.List;

/**
 * ViewModel that exposes state and actions for the session summary screen.
 */
public class SessionSummaryViewModel extends AndroidViewModel {

    private final SessionRepository sessionRepository;
    private final SoundRepository soundRepository;

    private final MutableLiveData<Sound> sound = new MutableLiveData<>();
    private final MediatorLiveData<SummaryUiState> state = new MediatorLiveData<>();
    private LiveData<Session> sessionSource;
    private LiveData<List<Pickup>> pickupsSource;

    private long sessionId = -1L;
    private Long loadedSoundId = null;
    private boolean sourcesAdded = false;
    private boolean sessionEmitted = false;



    /**
     * Creates a new SessionSummaryViewModel instance.
     *
     * @param application application instance
     */
    public SessionSummaryViewModel(Application application) {
        super(application);
        AppContainer container = AppContainer.get(application);
        this.sessionRepository = container.getSessionRepository();
        this.soundRepository = container.getSoundRepository();
        state.setValue(new SummaryUiState());
    }

    public LiveData<SummaryUiState> getState() {
        return state;
    }



    /**
     * Loads the requested data.
     *
     * @param id record identifier
     */
    public void load(long id) {
        if (id == sessionId) {
            return;
        }
        sessionId = id;
        if (!sourcesAdded) {
            sourcesAdded = true;
            if (id <= 0L) {
                state.setValue(new SummaryUiState(false, null, null, Collections.emptyList(), null));
                return;
            }
            sessionSource = sessionRepository.session(id);
            pickupsSource = sessionRepository.pickups(id);
            state.addSource(sessionSource, session -> {
                sessionEmitted = true;
                syncSound(session);
                recompute();
            });
            state.addSource(pickupsSource, pickups -> {
                if (sessionEmitted) {
                    recompute();
                }
            });
            state.addSource(AppContainer.get(getApplication())
                    .getPlayerRepository()
                    .getPlayer(), player -> {
                if (sessionEmitted) {
                    recompute();
                }
            });
            state.addSource(sound, value -> {
                if (sessionEmitted) {
                    recompute();
                }
            });
        }
    }



    /**
     * Saves note.
     *
     * @param note the note
     */
    public void saveNote(String note) {
        final long id = sessionId;
        if (id <= 0L) {
            return;
        }
        String clean = note != null ? note.trim() : "";
        sessionRepository.updateNote(id, clean.isEmpty() ? null : clean);
    }



    /**
     * Synchronizes sound.
     *
     * @param session session data
     */
    private void syncSound(@Nullable Session session) {
        Long id = session != null ? session.soundId : null;
        if (java.util.Objects.equals(id, loadedSoundId)) {
            return;
        }
        loadedSoundId = id;
        if (id == null) {
            sound.setValue(null);
            return;
        }
        soundRepository.getSound(id).thenAccept(value ->
                sound.postValue(value)
        );
    }



    /**
     * Recompute.
     */
    private void recompute() {
        Session session = sessionSource != null ? sessionSource.getValue() : null;
        List<Pickup> pickups = pickupsSource != null ? pickupsSource.getValue() : null;
        state.setValue(new SummaryUiState(
                false,
                session,
                sound.getValue(),
                pickups != null ? pickups : Collections.emptyList(),
                AppContainer.get(getApplication())
                        .getPlayerRepository()
                        .getPlayer()
                        .getValue()
        ));
    }
}
