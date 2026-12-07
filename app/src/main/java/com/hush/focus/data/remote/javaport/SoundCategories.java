package com.hush.focus.data.remote.javaport;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The bundled search categories and their unlock levels. */
public final class SoundCategories {

    public static final List<SoundCategory> ALL = Collections.unmodifiableList(Arrays.asList(
            new SoundCategory("rain", "Rain", "Nature", 1),
            new SoundCategory("white noise", "White Noise", "Noise", 1),
            new SoundCategory("forest", "Forest", "Nature", 3),
            new SoundCategory("cafe chatter", "Cafe", "Urban", 3),
            new SoundCategory("thunderstorm", "Thunderstorm", "Nature", 5),
            new SoundCategory("ocean waves", "Ocean", "Nature", 5),
            new SoundCategory("night train", "Night Train", "Urban", 8),
            new SoundCategory("library ambience", "Library", "Urban", 8),
            new SoundCategory("campfire", "Campfire", "Nature", 8),
            new SoundCategory("antarctic wind", "Wind", "Nature", 12),
            new SoundCategory("tokyo subway", "Subway", "Urban", 12),
            new SoundCategory("monastery", "Monastery", "Urban", 12)
    ));

    private SoundCategories() {
    }

    public static List<SoundCategory> all() {
        return ALL;
    }
}
