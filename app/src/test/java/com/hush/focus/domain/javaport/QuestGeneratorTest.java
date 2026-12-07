package com.hush.focus.domain.javaport;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class QuestGeneratorTest {

    @Test
    public void returnsThreeQuestsInOrder() {
        assertEquals(
                Arrays.asList(
                        new QuestBlueprint("complete_sessions", 3, 50),
                        new QuestBlueprint("try_new_sound", 1, 30),
                        new QuestBlueprint("low_strikes", 1, 40)
                ),
                QuestGenerator.questsFor("2026-12-07")
        );
    }

    @Test
    public void questsAreStableForAnyDateKey() {
        assertEquals(
                QuestGenerator.questsFor("2026-12-07"),
                QuestGenerator.questsFor("2026-01-01")
        );
        List<QuestBlueprint> quests = QuestGenerator.questsFor("");
        assertEquals(3, quests.size());
    }
}
