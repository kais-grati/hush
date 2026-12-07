package com.hush.focus.data.repo

import com.hush.focus.data.local.Quest
import com.hush.focus.data.local.QuestDao
import com.hush.focus.domain.QuestGenerator

object QuestSeeder {
    suspend fun ensureForDate(dao: QuestDao, dateKey: String) {
        val existing = dao.forDate(dateKey)
        if (existing.isEmpty()) {
            dao.insertAll(
                QuestGenerator.questsFor(dateKey).map {
                    Quest(
                        type = it.type,
                        target = it.target,
                        progress = 0,
                        dateKey = dateKey,
                        xpReward = it.xpReward,
                        claimed = false
                    )
                }
            )
        }
    }
}
