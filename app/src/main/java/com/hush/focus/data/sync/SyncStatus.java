package com.hush.focus.data.sync;

import java.util.Objects;

/**
 * Progress of the bundled/remote sound sync.
 */
public sealed interface SyncStatus
        permits SyncStatus.Idle, SyncStatus.Syncing, SyncStatus.Error, SyncStatus.Ready {



    /**
     * Nothing has started yet.
     */
    final class Idle implements SyncStatus {

        public static final Idle INSTANCE = new Idle();

        private Idle() {
        }

        @Override
        public String toString() {
            return "Idle";
        }
    }



    /**
     * A sync is in flight.
     */
    final class Syncing implements SyncStatus {

        public static final Syncing INSTANCE = new Syncing();

        private Syncing() {
        }

        @Override
        public String toString() {
            return "Syncing";
        }
    }



    /**
     * The last sync failed.
     */
    final class Error implements SyncStatus {

        private final String message;

        public Error(String message) {
            this.message = message;
        }

        public String getMessage() {
            return message;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Error)) {
                return false;
            }
            Error that = (Error) other;
            return Objects.equals(message, that.message);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(message);
        }

        @Override
        public String toString() {
            return "Error(message=" + message + ")";
        }
    }



    /**
     * Sounds are available; fromSeed marks the bundled fallback.
     */
    final class Ready implements SyncStatus {

        private final long lastSyncedAt;
        private final boolean fromSeed;

        public Ready(long lastSyncedAt) {
            this(lastSyncedAt, false);
        }

        public Ready(long lastSyncedAt, boolean fromSeed) {
            this.lastSyncedAt = lastSyncedAt;
            this.fromSeed = fromSeed;
        }

        public long getLastSyncedAt() {
            return lastSyncedAt;
        }

        public boolean isFromSeed() {
            return fromSeed;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Ready)) {
                return false;
            }
            Ready that = (Ready) other;
            return lastSyncedAt == that.lastSyncedAt && fromSeed == that.fromSeed;
        }

        @Override
        public int hashCode() {
            return Objects.hash(lastSyncedAt, fromSeed);
        }

        @Override
        public String toString() {
            return "Ready(lastSyncedAt=" + lastSyncedAt + ", fromSeed=" + fromSeed + ")";
        }
    }
}
