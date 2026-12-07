package com.hush.focus.session.javaport;

import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * JSON codec for {@link SessionSnapshot}. The output must stay byte-compatible
 * with the Kotlin kotlinx.serialization shape, including explicit nulls, so an
 * older build can read a snapshot written by this one.
 */
public final class SessionSnapshotCodec {

    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private SessionSnapshotCodec() {
    }

    public static String encode(SessionSnapshot snapshot) {
        return GSON.toJson(snapshot);
    }

    @Nullable
    public static SessionSnapshot decode(String text) {
        try {
            JsonObject object = JsonParser.parseString(text).getAsJsonObject();
            // Kotlin has no defaults for these properties, so a missing field is
            // a decode failure rather than a silent zero.
            if (!object.has("startedAt")
                    || !object.has("plannedSec")
                    || !object.has("soundId")
                    || !object.has("strict")
                    || !object.has("graceSec")) {
                return null;
            }
            return GSON.fromJson(object, SessionSnapshot.class);
        } catch (RuntimeException error) {
            return null;
        }
    }
}
