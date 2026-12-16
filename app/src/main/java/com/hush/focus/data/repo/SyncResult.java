package com.hush.focus.data.repo;

import java.util.Objects;

/**
 * Data model that holds sync result values.
 */
public sealed interface SyncResult permits SyncResult.Success, SyncResult.Failure {



    /**
     * Sounds were refreshed; fromSeed marks the bundled seed fallback.
     */
    final class Success implements SyncResult {

        private final int count;
        private final boolean fromSeed;

        public Success(int count, boolean fromSeed) {
            this.count = count;
            this.fromSeed = fromSeed;
        }

        public int getCount() {
            return count;
        }

        public boolean isFromSeed() {
            return fromSeed;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Success)) {
                return false;
            }
            Success that = (Success) other;
            return count == that.count && fromSeed == that.fromSeed;
        }

        @Override
        public int hashCode() {
            return Objects.hash(count, fromSeed);
        }

        @Override
        public String toString() {
            return "Success(count=" + count + ", fromSeed=" + fromSeed + ")";
        }
    }



    /**
     * The sync could not refresh anything.
     */
    final class Failure implements SyncResult {

        private final String message;

        public Failure(String message) {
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
            if (!(other instanceof Failure)) {
                return false;
            }
            Failure that = (Failure) other;
            return Objects.equals(message, that.message);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(message);
        }

        @Override
        public String toString() {
            return "Failure(message=" + message + ")";
        }
    }
}
