package com.hush.focus.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hush.focus.data.local.HushDatabase
import com.hush.focus.data.local.PlayerState
import com.hush.focus.data.local.Preset
import com.hush.focus.data.local.Quest
import com.hush.focus.data.local.Session
import com.hush.focus.data.local.Sound
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HushDaoTest {

    private lateinit var db: HushDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            HushDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun soundFlowAndFavouriteUpdate() = runBlocking {
        val dao = db.soundDao()
        dao.upsert(sound())
        assertEquals("Rain", dao.observeAll().first().single().name)
        dao.setFavorite(1L, true)
        assertTrue(dao.observe(1L).first()!!.isFavorite)
    }

    @Test
    fun sessionInsertIsObservableAndDeletable() = runBlocking {
        val dao = db.sessionDao()
        val id = dao.insert(session())
        val saved = dao.observe(id).first()
        assertEquals(87, saved?.score)
        dao.updateNote(id, "good block")
        assertEquals("good block", dao.get(id)?.note)
        dao.deleteById(id)
        assertEquals(null, dao.get(id))
    }

    @Test
    fun playerAndQuestsPersist() = runBlocking {
        val playerDao = db.playerDao()
        playerDao.insertIfAbsent(PlayerState(tokensDate = "2026-12-07"))
        playerDao.upsert(playerDao.get()!!.copy(xp = 320, level = 2))
        assertEquals(2, playerDao.observe().first()?.level)

        val questDao = db.questDao()
        questDao.insertAll(
            listOf(Quest(type = "complete_sessions", target = 3, dateKey = "2026-12-07", xpReward = 50))
        )
        assertEquals(1, questDao.forDate("2026-12-07").size)
        val quest = questDao.forDate("2026-12-07").first()
        questDao.update(quest.copy(progress = 3))
        assertEquals(3, questDao.forDate("2026-12-07").first().progress)
    }

    @Test
    fun tokenIsConsumedImmediatelyAndNeverBelowZero() = runBlocking {
        db.playerDao().insertIfAbsent(
            PlayerState(tokensDate = java.time.LocalDate.now().toString(), tokens = 2)
        )
        val repo = com.hush.focus.data.repo.PlayerRepository(db)

        assertTrue(repo.consumeToken())
        assertEquals(1, db.playerDao().get()?.tokens)
        assertTrue(repo.consumeToken())
        assertEquals(0, db.playerDao().get()?.tokens)
        assertEquals(false, repo.consumeToken())
        assertEquals(0, db.playerDao().get()?.tokens)
    }

    @Test
    fun presetCrud() = runBlocking {
        val dao = db.presetDao()
        val id = dao.insert(Preset(name = "Deep work", minutes = 45, strict = true))
        assertEquals("Deep work", dao.observe(id).first()?.name)
        val preset = dao.get(id)!!
        dao.update(preset.copy(minutes = 50))
        assertEquals(50, dao.get(id)?.minutes)
        dao.delete(dao.get(id)!!)
        assertEquals(0, dao.observeAll().first().size)
    }

    private fun sound() = Sound(
        id = 1L,
        name = "Rain",
        description = "Soft rain",
        tags = "rain,cozy",
        durationSec = 180,
        username = "Hush",
        licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/",
        licenseLabel = "CC0 1.0",
        previewUrl = "",
        waveformUrl = "",
        category = "Rain",
        groupTag = "Nature",
        requiredLevel = 1
    )

    private fun session() = Session(
        soundId = null,
        startedAt = 1_000L,
        endedAt = 2_500_000L,
        plannedSec = 1500,
        faceDownSec = 1400,
        awaySec = 100,
        strikes = 0,
        graceReturns = 1,
        tokensUsed = 0,
        penaltySec = 0,
        score = 87,
        xpEarned = 233,
        strict = false,
        completed = true
    )
}
