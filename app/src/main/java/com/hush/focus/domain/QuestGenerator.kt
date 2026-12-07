package com.hush.focus.domain

data class QuestBlueprint(
    val type: String,
    val target: Int,
    val xpReward: Int
)

/** Supplies the daily quests for a date key. */
object QuestGenerator {

    @Suppress("UNUSED_PARAMETER")
    fun questsFor(dateKey: String): List<QuestBlueprint> {
        return listOf(
            QuestBlueprint("complete_sessions", 3, 50),
            QuestBlueprint("try_new_sound", 1, 30),
            QuestBlueprint("low_strikes", 1, 40)
        )
    }
}
