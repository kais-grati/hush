package com.hush.focus.data.sync;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Data model that holds sync state values.
 */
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



    /**
     * Latest snapshot, readable from any thread.
     *
     * @return the resulting value
     */
    public static SyncStatus getStatusValue() {
        return VALUE.get();
    }

    public static void set(SyncStatus value) {
        VALUE.set(value);
        STATUS.postValue(value);
    }
}
