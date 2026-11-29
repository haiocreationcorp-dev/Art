package com.tinypalette.app.data.model

import com.tinypalette.app.core.theme.WorldType

/** One colouring picture. [palette] are the colours used for the reference sample (ARGB ints). */
data class Level(
    val id: Int,
    val world: WorldType,
    val stage: Int,
    val title: String,
    val templateId: String,
    val palette: List<Int>
)
