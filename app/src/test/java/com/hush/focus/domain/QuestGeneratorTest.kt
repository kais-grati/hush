package com.hush.focus.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class QuestGeneratorTest {

    @Test
    fun returnsThreeQuestsInOrder() {
        assertEquals(
            listOf(
                QuestBlueprint("complete_sessions", 3, 50),
                QuestBlueprint("try_new_sound", 1, 30),
                QuestBlueprint("low_strikes", 1, 40)
            ),
            QuestGenerator.questsFor("2026-12-07")
        )
    }

    @Test
    fun questsAreStableForAnyDateKey() {
        assertEquals(
            QuestGenerator.questsFor("2026-12-07"),
            QuestGenerator.questsFor("2026-01-01")
        )
        assertEquals(3, QuestGenerator.questsFor("").size)
    }
}
