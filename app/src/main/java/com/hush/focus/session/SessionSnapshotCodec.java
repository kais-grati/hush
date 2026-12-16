package com.hush.focus.session;

import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * JSON codec for SessionSnapshot. The output must stay byte-compatible older build can read a
 * snapshot written by this one.
 */
public final class SessionSnapshotCodec {

    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private SessionSnapshotCodec() {
    }

    public static String encode(SessionSnapshot snapshot) {
        return GSON.toJson(snapshot);
    }



    /**
     * Decodes the stored representation.
     *
     * @param text text value
     * @return the resulting value
     */
    @Nullable
    public static SessionSnapshot decode(String text) {
        try {
            JsonObject object = JsonParser.parseString(text).getAsJsonObject();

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
