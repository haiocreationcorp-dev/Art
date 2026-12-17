package com.tinypalette.app.data.model

import com.tinypalette.app.core.theme.WorldType

/**
 * One colouring picture. [palette] are the colours used for the reference sample (ARGB ints).
 *
 * [id] is a runtime-only handle (a global index rebuilt every launch) used for in-memory routing.
 * [key] is the STABLE storage identity — it is scoped to the picture's own category ("safari_1",
 * "sky_1", …) and never shifts when other categories grow. All persisted data (stars, saved
 * paintings) is keyed by [key], so adding pictures to one world never disturbs another world's saves.
 */
data class Level(
    val id: Int,
    val key: String,
    val world: WorldType,
    val stage: Int,
    val title: String,
    val templateId: String,
    val palette: List<Int>
)
