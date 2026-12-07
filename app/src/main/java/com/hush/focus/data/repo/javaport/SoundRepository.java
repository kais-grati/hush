package com.hush.focus.data.repo.javaport;

import androidx.lifecycle.LiveData;

import com.hush.focus.data.local.javaport.Session;
import com.hush.focus.data.local.javaport.Sound;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Java port of the Kotlin SoundRepository interface. */
public interface SoundRepository {

    LiveData<List<Sound>> getSounds();

    LiveData<Sound> sound(long id);

    LiveData<List<Session>> sessionsForSound(long id);

    CompletableFuture<SyncResult> sync();

    CompletableFuture<Void> setFavorite(long id, boolean favorite);

    CompletableFuture<Void> incrementPlayCount(long id);

    CompletableFuture<Sound> getSound(long id);

    CompletableFuture<Long> lastSyncedAt();
}
