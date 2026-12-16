package com.hush.focus.data.repo;

import androidx.lifecycle.LiveData;

import com.hush.focus.data.local.Session;
import com.hush.focus.data.local.Sound;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Repository that loads and stores sound data.
 */
public interface SoundRepository {

    LiveData<List<Sound>> getSounds();

    LiveData<Sound> sound(long id);

    LiveData<List<Session>> sessionsForSound(long id);



    /**
     * Synchronizes local data with the remote source.
     *
     * @return a future containing the result
     */
    CompletableFuture<SyncResult> sync();

    CompletableFuture<Void> setFavorite(long id, boolean favorite);

    CompletableFuture<Void> incrementPlayCount(long id);

    CompletableFuture<Sound> getSound(long id);

    CompletableFuture<Long> lastSyncedAt();
}
