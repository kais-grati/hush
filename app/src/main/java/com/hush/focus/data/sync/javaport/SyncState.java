package com.hush.focus.data.sync.javaport;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.concurrent.atomic.AtomicReference;

/** Process-wide sync status, the Java equivalent of the Kotlin SyncState. */
public final class SyncState {

    private static final AtomicReference<SyncStatus> VALUE =
            new AtomicReference<>(SyncStatus.Idle.INSTANCE);
    private static final MutableLiveData<SyncStatus> STATUS =
            new MutableLiveData<>(SyncStatus.Idle.INSTANCE);

    private SyncState() {
    }

    public static LiveData<SyncStatus> getStatus() {
        return STATUS;
    }

    /** Latest snapshot, readable from any thread. */
    public static SyncStatus getStatusValue() {
        return VALUE.get();
    }

    public static void set(SyncStatus value) {
        VALUE.set(value);
        STATUS.postValue(value);
    }
}
