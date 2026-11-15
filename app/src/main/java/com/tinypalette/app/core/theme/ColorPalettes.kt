package com.tinypalette.app.core.theme

import androidx.compose.ui.graphics.Color

/**
 * Standard palette of 12 vibrant kid-friendly colors plus special effects and paper themes.
 */
object ColorPalettes {
    val StandardColors = listOf(
        Color(0xFFFF1744), // Bright Red
        Color(0xFFFF9100), // Vibrant Orange
        Color(0xFFFFEA00), // Sunflower Yellow
        Color(0xFF00E676), // Bright Green
        Color(0xFF00E5FF), // Sky Cyan
        Color(0xFF2979FF), // Royal Blue
        Color(0xFF651FFF), // Purple Indigo
        Color(0xFFFF4081), // Bubblegum Pink
        Color(0xFF8D6E63), // Teddy Bear Brown
        Color(0xFF3E2723), // Dark Chocolate
        Color(0xFF212121), // Charcoal Black
        Color(0xFFFFFFFF)  // Pure White
    )

    // Rainbow Gradient Indicator representation (for Rainbow Sparkle Brush)
    val RainbowColors = listOf(
        Color(0xFFFF0000),
        Color(0xFFFF7F00),
        Color(0xFFFFFF00),
        Color(0xFF00FF00),
        Color(0xFF0000FF),
        Color(0xFF4B0082),
        Color(0xFF9400D3)
    )

    // 4 Distinct Brush Sizes: Fine, Medium, Broad, Jumbo
    val BrushSizes = listOf(
        8f,  // Fine / Pencil / Detail
        16f, // Medium / Standard
        28f, // Broad / Marker
        46f  // Jumbo / Big wash
    )
}
