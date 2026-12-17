package com.tinypalette.app.data.repository

import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.model.Level
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Progression rules (SPEC 3.1):
 * R-1 a world opens when total stars >= its requirement.
 * R-2 the first picture of an open world is open; picture n+1 opens when picture n has >= 1 star.
 * R-3 stars never decrease (best score is kept).
 */
class LevelRepository(
    private val storage: ProgressStorage,
    val levels: List<Level> = LevelCatalog.levels,
    val unlockAllForDemo: Boolean = false
) {
    // Persisted stars live under each level's stable [Level.key]; we project them onto the runtime
    // [Level.id] handle so the rest of the app can keep addressing levels by id in memory.
    private val _stars = MutableStateFlow(
        storage.loadStars().let { byKey ->
            levels.mapNotNull { lvl -> byKey[lvl.key]?.let { lvl.id to it } }.toMap()
        }
    )
    val stars: StateFlow<Map<Int, Int>> = _stars

    fun starsOf(levelId: Int): Int = _stars.value[levelId] ?: 0

    fun totalStars(): Int = _stars.value.values.sum()

    fun levelsIn(world: WorldType): List<Level> = levels.filter { it.world == world }

    fun levelById(id: Int): Level? = levels.firstOrNull { it.id == id }

    fun isWorldUnlocked(world: WorldType): Boolean =
        if (unlockAllForDemo) true else totalStars() >= world.requiredStars

    fun isLevelUnlocked(levelId: Int): Boolean {
        val level = levelById(levelId) ?: return false
        if (unlockAllForDemo) return true
        if (!isWorldUnlocked(level.world)) return false
        val inWorld = levelsIn(level.world)
        val idx = inWorld.indexOfFirst { it.id == levelId }
        return idx <= 0 || starsOf(inWorld[idx - 1].id) >= 1
    }

    /** Records a result; returns true when it improved the best score. */
    fun complete(levelId: Int, stars: Int): Boolean {
        val s = stars.coerceIn(0, 3)
        val level = levelById(levelId) ?: return false
        if (s <= starsOf(levelId)) return false
        storage.saveStars(level.key, s)
        _stars.value = _stars.value + (levelId to s)
        return true
    }

    /** The unlocked picture that follows [levelId] in catalogue order, if any. */
    fun nextUnlockedAfter(levelId: Int): Level? {
        val next = levels.firstOrNull { it.id == levelId + 1 } ?: return null
        return next.takeIf { isLevelUnlocked(it.id) }
    }

    fun previousOf(levelId: Int): Level? =
        levels.firstOrNull { it.id == levelId - 1 }?.takeIf { isLevelUnlocked(it.id) }

    /** The unlocked picture after [levelId] in the SAME world (page navigation never leaves a world). */
    fun nextUnlockedInWorld(levelId: Int): Level? {
        val cur = levelById(levelId) ?: return null
        val inWorld = levelsIn(cur.world)
        val idx = inWorld.indexOfFirst { it.id == levelId }
        return inWorld.getOrNull(idx + 1)?.takeIf { isLevelUnlocked(it.id) }
    }

    /** The unlocked picture before [levelId] in the SAME world, if any. */
    fun previousInWorld(levelId: Int): Level? {
        val cur = levelById(levelId) ?: return null
        val inWorld = levelsIn(cur.world)
        val idx = inWorld.indexOfFirst { it.id == levelId }
        return inWorld.getOrNull(idx - 1)?.takeIf { isLevelUnlocked(it.id) }
    }

    /** First open picture that has no stars yet (the one the map should highlight). */
    fun nextToPlay(world: WorldType): Level? =
        levelsIn(world).firstOrNull { isLevelUnlocked(it.id) && starsOf(it.id) == 0 }

    fun starsNeededFor(world: WorldType): Int = (world.requiredStars - totalStars()).coerceAtLeast(0)

    fun paperIndex(): Int = storage.loadPaper()
    fun setPaperIndex(i: Int) = storage.savePaper(i)
}
