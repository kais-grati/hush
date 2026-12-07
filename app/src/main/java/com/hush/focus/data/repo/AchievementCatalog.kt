package com.hush.focus.data.repo

import com.hush.focus.R
import com.hush.focus.data.local.Achievement
import com.hush.focus.data.local.AchievementDao

data class AchievementDef(
    val id: String,
    val nameRes: Int,
    val descriptionRes: Int
)

object AchievementCatalog {
    val all = listOf(
        AchievementDef("first_flip", R.string.achievement_first_flip, R.string.achievement_first_flip_desc),
        AchievementDef("monk_mode", R.string.achievement_monk_mode, R.string.achievement_monk_mode_desc),
        AchievementDef("night_owl", R.string.achievement_night_owl, R.string.achievement_night_owl_desc),
        AchievementDef("early_bird", R.string.achievement_early_bird, R.string.achievement_early_bird_desc),
        AchievementDef("iron_phone", R.string.achievement_iron_phone, R.string.achievement_iron_phone_desc),
        AchievementDef("phoenix", R.string.achievement_phoenix, R.string.achievement_phoenix_desc),
        AchievementDef("comeback", R.string.achievement_comeback, R.string.achievement_comeback_desc),
        AchievementDef("level_5", R.string.achievement_level_5, R.string.achievement_level_5_desc),
        AchievementDef("level_10", R.string.achievement_level_10, R.string.achievement_level_10_desc)
    )

    fun byId(id: String): AchievementDef? = all.firstOrNull { it.id == id }

    suspend fun seedIfNeeded(dao: AchievementDao) {
        val existing = dao.getAllOnce().map { it.id }.toSet()
        val missing = all.filter { it.id !in existing }.map { Achievement(id = it.id) }
        if (missing.isNotEmpty()) dao.insertAll(missing)
    }
}
