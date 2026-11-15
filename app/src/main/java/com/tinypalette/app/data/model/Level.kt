package com.tinypalette.app.data.model

import com.tinypalette.app.core.theme.WorldType

data class Level(
    val id: Int,
    val worldType: WorldType,
    val stageNumber: Int,
    val title: String,
    val templateId: String,
    val funFact: String,
    val referenceColorPalette: List<Long>,
    val starsEarned: Int = 0,
    val isUnlocked: Boolean = true
)

data class UserProgress(
    val totalStars: Int = 0,
    val completedLevels: Set<Int> = emptySet(),
    val unlockedWorlds: Set<WorldType> = setOf(WorldType.SAFARI_EXPLORER)
)
