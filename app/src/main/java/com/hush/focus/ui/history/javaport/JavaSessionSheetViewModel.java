package com.hush.focus.ui.history.javaport;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.hush.focus.app.javaport.JavaAppContainer;
import com.hush.focus.data.local.javaport.Pickup;
import com.hush.focus.data.local.javaport.Session;
import com.hush.focus.data.repo.javaport.SessionRepository;
import com.hush.focus.data.repo.javaport.SoundRepository;

import java.util.Collections;
import java.util.List;

/** Java port of SessionSheetViewModel. */
public class JavaSessionSheetViewModel extends AndroidViewModel {

    private final SessionRepository sessionRepository;
    private final SoundRepository soundRepository;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final MutableLiveData<String> soundName = new MutableLiveData<>();
    private final MediatorLiveData<SessionDetailUiState> uiState = new MediatorLiveData<>();
    private LiveData<Session> sessionSource;
    private LiveData<List<Pickup>> pickupsSource;

    private long sessionId = -1L;
    private Long loadedSoundId = null;
    private boolean sourcesAdded = false;

    public JavaSessionSheetViewModel(Application application) {
        super(application);
        JavaAppContainer container = JavaAppContainer.get(application);
        this.sessionRepository = container.getSessionRepository();
        this.soundRepository = container.getSoundRepository();
        uiState.setValue(new SessionDetailUiState());
    }

    public LiveData<SessionDetailUiState> getUiState() {
        return uiState;
    }

    public void load(long id) {
        if (id <= 0L || id == sessionId) {
            return;
        }
        sessionId = id;
        if (!sourcesAdded) {
            sourcesAdded = true;
            sessionSource = sessionRepository.session(id);
            pickupsSource = sessionRepository.pickups(id);
            uiState.addSource(sessionSource, session -> {
                syncSoundName(session);
                recompute();
            });
            uiState.addSource(pickupsSource, pickups -> recompute());
            uiState.addSource(soundName, value -> recompute());
        }
        recompute();
    }

    public void saveNote(String note, @Nullable Runnable onSaved) {
        final long id = sessionId;
        if (id <= 0L) {
            return;
        }
        String clean = note != null ? note.trim() : "";
        sessionRepository.updateNote(id, clean.isEmpty() ? null : clean).thenRun(() -> {
            if (onSaved != null) {
                mainHandler.post(onSaved);
            }
        });
    }

    public void delete(@Nullable Runnable onDeleted) {
        final long id = sessionId;
        if (id <= 0L) {
            return;
        }
        sessionRepository.delete(id).thenRun(() -> {
            if (onDeleted != null) {
                mainHandler.post(onDeleted);
            }
        });
    }

    private void syncSoundName(@Nullable Session session) {
        Long id = session != null ? session.soundId : null;
        if (java.util.Objects.equals(id, loadedSoundId)) {
            return;
        }
        loadedSoundId = id;
        if (id == null) {
            soundName.setValue(null);
            return;
        }
        soundRepository.getSound(id).thenAccept(sound ->
                soundName.postValue(sound != null ? sound.name : null)
        );
    }

    private void recompute() {
        Session session = sessionSource != null ? sessionSource.getValue() : null;
        List<Pickup> pickups = pickupsSource != null ? pickupsSource.getValue() : null;
        uiState.setValue(new SessionDetailUiState(
                session,
                pickups != null ? pickups : Collections.emptyList(),
                soundName.getValue(),
                true
        ));
    }
}
