package com.tinypalette.app

import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.repository.LevelRepository
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class LevelProgressionTest {

    private lateinit var repository: LevelRepository

    @Before
    fun setUp() {
        repository = LevelRepository()
    }

    @Test
    fun testInitialProgress() {
        val initialProgress = repository.userProgress.value
        assertEquals(3, initialProgress.totalStars)
        assertTrue(initialProgress.completedLevels.contains(1))
        assertTrue(initialProgress.unlockedWorlds.contains(WorldType.SAFARI_EXPLORER))
    }

    @Test
    fun testCompleteLevelUnlocksNextLevel() {
        // Complete level 2 with 3 stars
        repository.completeLevel(levelId = 2, starsEarned = 3)

        val levels = repository.levelsFlow.value
        val level2 = levels.find { it.id == 2 }
        val level3 = levels.find { it.id == 3 }

        assertNotNull(level2)
        assertEquals(3, level2?.starsEarned)
        assertNotNull(level3)
        assertTrue(level3?.isUnlocked == true)
    }

    @Test
    fun testWorldUnlocksWhenReachingStarThreshold() {
        // Enchanted Garden unlocks at 15 stars
        // Give enough stars to trigger unlock
        for (i in 1..5) {
            repository.completeLevel(levelId = i, starsEarned = 3)
        }

        val progress = repository.userProgress.value
        assertTrue(progress.totalStars >= 15)
        assertTrue(progress.unlockedWorlds.contains(WorldType.ENCHANTED_GARDEN))
    }
}
