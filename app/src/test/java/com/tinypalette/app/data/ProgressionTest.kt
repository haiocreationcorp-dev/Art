package com.tinypalette.app.data

import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.repository.LevelCatalog
import com.tinypalette.app.data.repository.LevelRepository
import com.tinypalette.app.data.repository.ProgressStorage
import com.tinypalette.app.data.vector.ArtTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeStorage : ProgressStorage {
    val map = mutableMapOf<Int, Int>()
    override fun loadStars() = map.toMap()
    override fun saveStars(levelId: Int, stars: Int) { map[levelId] = stars }
    override fun loadPaper() = 0
    override fun savePaper(index: Int) {}
}

class ArtTemplatesTest {
    @Test fun everyLevelHasRealArtwork() {
        assertEquals(27, LevelCatalog.levels.size)
        for (l in LevelCatalog.levels) {
            val t = ArtTemplates.get(l.templateId)
            assertNotNull("missing art for ${l.title}", t)
            assertTrue("no fill shapes in ${l.templateId}", t!!.shapes.any { it.fill })
        }
    }

    @Test fun catalogueIdsAreSequentialAndStagesOrdered() {
        assertEquals((1..27).toList(), LevelCatalog.levels.map { it.id })
        WorldType.entries.forEach { w ->
            val st = LevelCatalog.levels.filter { it.world == w }.map { it.stage }
            assertEquals(st.sorted(), st)
        }
    }
}

class LevelRepositoryTest {
    @Test fun onlyFirstPictureOpenAtStart() {
        val r = LevelRepository(FakeStorage())
        assertTrue(r.isLevelUnlocked(1))
        assertFalse(r.isLevelUnlocked(2))
        assertFalse(r.isWorldUnlocked(WorldType.SKY))
    }

    @Test fun starsUnlockNextPictureAndNeverDecrease() {
        val s = FakeStorage()
        val r = LevelRepository(s)
        assertTrue(r.complete(1, 2))
        assertTrue(r.isLevelUnlocked(2))
        assertFalse(r.complete(1, 1))
        assertEquals(2, r.starsOf(1))
        assertEquals(2, s.map[1])
    }

    @Test fun worldOpensAtStarRequirementAndProgressPersists() {
        val s = FakeStorage()
        val r = LevelRepository(s)
        for (id in 1..6) r.complete(id, 1)
        assertEquals(6, r.totalStars())
        assertTrue(r.isWorldUnlocked(WorldType.SKY))
        assertEquals(6, LevelRepository(s).totalStars())
    }
}
