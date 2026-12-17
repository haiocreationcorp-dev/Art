package com.tinypalette.app.core

import com.tinypalette.app.core.audio.BirdSynth
import com.tinypalette.app.core.power.ChargingMonitor
import com.tinypalette.app.core.session.SessionData
import com.tinypalette.app.core.session.SessionGuard
import com.tinypalette.app.core.session.SessionStorage
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.ResumeCodec
import com.tinypalette.app.data.ResumeTarget
import com.tinypalette.app.data.model.Level
import com.tinypalette.app.data.pets.PetStorage
import com.tinypalette.app.data.pets.PetType
import com.tinypalette.app.data.pets.PetsRepository
import com.tinypalette.app.data.repository.LevelCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

private const val MIN = 60_000L

private class MemSession(var data: SessionData = SessionData()) : SessionStorage {
    override fun loadSession() = data
    override fun saveSession(data: SessionData) { this.data = data }
}

class SessionGuardTest {
    private val t0 = 1_000_000_000_000L

    @Test fun playsUntilNinetyMinutesThenRestsThirty() {
        val g = SessionGuard(MemSession())
        g.onAppOpened(t0)
        assertFalse(g.addPlayTime(89 * MIN, t0 + 89 * MIN))
        assertFalse(g.isResting(t0 + 89 * MIN))
        assertTrue(g.addPlayTime(1 * MIN, t0 + 90 * MIN))
        assertEquals(30 * MIN, g.restRemainingMs(t0 + 90 * MIN))
        assertEquals(10 * MIN, g.restRemainingMs(t0 + 110 * MIN))
    }

    @Test fun afterRestNoPasswordAndCounterStartsAtZero() {
        val g = SessionGuard(MemSession())
        g.addPlayTime(90 * MIN, t0)
        assertTrue(g.isResting(t0 + 29 * MIN))
        assertFalse(g.isResting(t0 + 30 * MIN))
        assertEquals(0L, g.playedMs)
    }

    @Test fun restSurvivesAppKillAndReboot() {
        val store = MemSession()
        SessionGuard(store).addPlayTime(90 * MIN, t0)
        val reopened = SessionGuard(store)
        assertTrue(reopened.isResting(t0 + 5 * MIN))
    }

    @Test fun grownUpOverrideStartsAFreshSession() {
        val g = SessionGuard(MemSession())
        g.addPlayTime(90 * MIN, t0)
        g.grownUpOverride(t0 + 2 * MIN)
        assertFalse(g.isResting(t0 + 2 * MIN))
        assertEquals(0L, g.playedMs)
    }

    @Test fun clockMovedBackwardsStillGivesFullRest() {
        val g = SessionGuard(MemSession())
        g.addPlayTime(90 * MIN, t0)
        assertEquals(30 * MIN, g.restRemainingMs(t0 - 600 * MIN))
    }

    @Test fun naturalBreakOfThirtyMinutesResetsTheCounter() {
        val g = SessionGuard(MemSession())
        g.onAppOpened(t0)
        g.addPlayTime(40 * MIN, t0 + 40 * MIN)
        g.onAppOpened(t0 + 40 * MIN + 29 * MIN)
        assertEquals(40 * MIN, g.playedMs)
        g.addPlayTime(1 * MIN, t0 + 70 * MIN)
        g.onAppOpened(t0 + 70 * MIN + 30 * MIN)
        assertEquals(0L, g.playedMs)
    }

    @Test fun nonPositiveDeltaIsIgnored() {
        val g = SessionGuard(MemSession())
        assertFalse(g.addPlayTime(0L, t0))
        assertFalse(g.addPlayTime(-5L, t0))
        assertEquals(0L, g.playedMs)
    }

    @Test fun corruptStoredValuesAreClamped() {
        val g = SessionGuard(MemSession(SessionData(-5L, -1L, -9L)))
        assertEquals(0L, g.playedMs)
        assertFalse(g.isResting(t0))
    }
}

class ChargingMonitorTest {
    @Test fun anyPlugSourceCountsAsCharging() {
        assertFalse(ChargingMonitor.isPlugged(0))
        assertTrue(ChargingMonitor.isPlugged(1)) // AC
        assertTrue(ChargingMonitor.isPlugged(2)) // USB
        assertTrue(ChargingMonitor.isPlugged(4)) // wireless
    }
}

class ResumeCodecTest {
    private val open: (Int) -> Boolean = { it in 1..3 }

    @Test fun roundTrips() {
        assertEquals(ResumeTarget.picture(2), ResumeCodec.decode(ResumeCodec.encode(ResumeTarget.picture(2)), open))
        assertEquals(ResumeTarget.Doodle, ResumeCodec.decode(ResumeCodec.encode(ResumeTarget.Doodle), open))
        assertEquals(ResumeTarget.Map, ResumeCodec.decode(ResumeCodec.encode(ResumeTarget.Map), open))
    }

    @Test fun badDataFallsBackToMap() {
        for (bad in listOf(null, "", "picture:", "picture:abc", "picture:-4", "picture:99", "zzz")) {
            assertEquals("for '$bad'", ResumeTarget.Map, ResumeCodec.decode(bad, open))
        }
    }
}

private class MemPets : PetStorage {
    var earned = emptySet<String>()
    var buddy: String? = null
    override fun loadEarned() = earned
    override fun saveEarned(names: Set<String>) { earned = names }
    override fun loadBuddy() = buddy
    override fun saveBuddy(name: String?) { buddy = name }
}

class PetsTest {
    private val levels: List<Level> = LevelCatalog.levels
    private val stars = mutableMapOf<Int, Int>()
    private fun repo(store: MemPets = MemPets()) = PetsRepository(store, levels) { stars[it] ?: 0 }
    private fun finish(world: WorldType, except: Int = -1) =
        levels.filter { it.world == world && it.id != except }.forEach { stars[it.id] = 1 }

    @Test fun oneUniquePetPerPlayableWorld() {
        val petWorlds = PetType.entries.map { it.world }
        // each pet has its own distinct world
        assertEquals(petWorlds.size, petWorlds.toSet().size)
        // a pet exists for exactly the worlds that have pictures (none for an empty world)
        val worldsWithPictures = LevelCatalog.levels.map { it.world }.toSet()
        assertEquals(worldsWithPictures, petWorlds.toSet())
    }

    @Test fun petNeedsEveryPictureOfItsWorld() {
        val r = repo()
        val last = levels.last { it.world == WorldType.SAFARI }
        finish(WorldType.SAFARI, except = last.id)
        assertTrue(r.refresh().isEmpty())
        stars[last.id] = 1
        assertEquals(listOf(PetType.DOG), r.refresh())
        assertTrue(r.refresh().isEmpty()) // no second celebration
    }

    @Test fun earnedPetsPersistAndBuddyMustBeEarned() {
        val store = MemPets()
        val r = repo(store)
        assertFalse(r.setBuddy(PetType.DOG))
        finish(WorldType.SAFARI); r.refresh()
        assertTrue(r.setBuddy(PetType.DOG))
        val again = repo(store)
        assertEquals(setOf(PetType.DOG), again.earned.value)
        assertEquals(PetType.DOG, again.buddy.value)
    }

    @Test fun buddyOfAnUnearnedPetIsDroppedOnLoad() {
        val store = MemPets().apply { buddy = "CAT" }
        assertNull(repo(store).buddy.value)
    }

    @Test fun progressCountsPicturesWithAtLeastOneStar() {
        val r = repo()
        val first = levels.first { it.world == WorldType.SKY }
        stars[first.id] = 1
        val (done, total) = r.progress(WorldType.SKY)
        assertEquals(1, done)
        assertEquals(levels.count { it.world == WorldType.SKY }, total)
    }
}

class BirdSynthTest {
    private val pcm = BirdSynth.render()

    @Test fun lastsAboutOneAndAHalfSeconds() {
        assertEquals(1.5, pcm.size.toDouble() / BirdSynth.SAMPLE_RATE, 0.01)
    }

    @Test fun isAudibleButNotClipped() {
        val peak = pcm.maxOf { abs(it.toInt()) }
        assertTrue("too quiet: $peak", peak > 10_000)
        assertTrue("clipped: $peak", peak < Short.MAX_VALUE)
    }

    @Test fun startsAndEndsSilentSoThereIsNoClick() {
        assertTrue(abs(pcm.first().toInt()) < 400)
        assertTrue(abs(pcm.last().toInt()) < 400)
    }
}
