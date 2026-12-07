package com.hush.focus.domain.javaport;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Supplies the daily quests for a date key. */
public final class QuestGenerator {

    private QuestGenerator() {
    }

    public static List<QuestBlueprint> questsFor(String dateKey) {
        return Collections.unmodifiableList(Arrays.asList(
                new QuestBlueprint("complete_sessions", 3, 50),
                new QuestBlueprint("try_new_sound", 1, 30),
                new QuestBlueprint("low_strikes", 1, 40)
        ));
    }
}
