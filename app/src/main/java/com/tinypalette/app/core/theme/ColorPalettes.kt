package com.tinypalette.app.core.theme

import androidx.compose.ui.graphics.Color
import com.tinypalette.app.core.canvas.CanvasPaperType
import com.tinypalette.app.core.canvas.StampType

/** Colours, brush sizes, paper styles and stickers offered to kids. */
object ColorPalettes {
    /** 60 colours, ordered warm → cool → neutral, so there is a shade for everything.
     *  Laid out 12 per row on the tablet palette, so this is exactly 5 rows. */
    val Colors = listOf(
        Color(0xFFFFFFFF), // White
        Color(0xFFFFF9C4), // Cream
        Color(0xFFFFF36D), // Light Yellow
        Color(0xFFFFE54C), // Butter
        Color(0xFFFFFF00), // Pure Yellow
        Color(0xFFFFD000), // Cadmium Yellow
        Color(0xFFFFC400), // Golden
        Color(0xFFFFAA00), // Amber
        Color(0xFFFF8F00), // Orange
        Color(0xFFF47321), // Dark Orange
        Color(0xFFE8590C), // Pumpkin
        Color(0xFFFFCCBC), // Peach
        Color(0xFFFF8A65), // Light Coral
        Color(0xFFFF7043), // Coral
        Color(0xFFF04438), // Geranium
        Color(0xFFFF0000), // Pure Red
        Color(0xFFD92332), // Scarlet
        Color(0xFFC1123C), // Crimson
        Color(0xFF9B1836), // Dark Red
        Color(0xFFFFD1DC), // Baby Pink
        Color(0xFFFF8AAE), // Rose
        Color(0xFFFF5EA8), // Pink
        Color(0xFFEC407A), // Hot Pink
        Color(0xFFB72D83), // Magenta
        Color(0xFF8E24AA), // Purple Pink
        Color(0xFFD1C4E9), // Lavender
        Color(0xFFB388FF), // Light Purple
        Color(0xFF7E57C2), // Purple
        Color(0xFF5E35B1), // Deep Purple
        Color(0xFF403B91), // Indigo
        Color(0xFF101840), // Midnight Blue
        Color(0xFF729BD5), // Periwinkle
        Color(0xFF234CA0), // Royal Blue
        Color(0xFF0000FF), // Electric Blue
        Color(0xFF1E88E5), // Blue
        Color(0xFF90CAF9), // Light Blue
        Color(0xFF40C4FF), // Sky Blue
        Color(0xFF00FFFF), // Cyan
        Color(0xFFB2F5EA), // Pastel Aqua
        Color(0xFF007CB7), // Phthalo Blue
        Color(0xFF0097A7), // Teal
        Color(0xFF00695C), // Dark Teal
        Color(0xFF005B45), // Dark Green
        Color(0xFF009B68), // Emerald
        Color(0xFF43A047), // Green
        Color(0xFF39FF14), // Neon Green
        Color(0xFFA5D6A7), // Mint
        Color(0xFF90C84B), // Light Green
        Color(0xFFC0CA33), // Lime
        Color(0xFF556B2F), // Olive Green
        Color(0xFF899E53), // Earth Green
        Color(0xFF9E9E9E), // Grey
        Color(0xFFD7A86E), // Tan
        Color(0xFFEAD6A0), // Sand
        Color(0xFFBC753C), // Burnt Ochre
        Color(0xFFA54A3D), // Venetian Red
        Color(0xFF927242), // Raw Umber
        Color(0xFF574032), // Walnut Brown
        Color(0xFFCBC6BF), // Warm Grey
        Color(0xFF000000)  // Black
    )

    /** Colours used by particles when the sparkle brush is active. */
    val Rainbow = intArrayOf(
        0xFFFF5252.toInt(), 0xFFFFAB40.toInt(), 0xFFFFEE58.toInt(),
        0xFF69F0AE.toInt(), 0xFF40C4FF.toInt(), 0xFFB388FF.toInt(), 0xFFFF80AB.toInt()
    )

    /** Fine, medium, broad, jumbo (canvas pixels on the 1280 x 960 sheet). */
    val BrushSizes = listOf(8f, 16f, 28f, 46f)

    val Papers = listOf(
        CanvasPaperType.WHITE_PAPER to "Paper",
        CanvasPaperType.GRID_PAPER to "Grid",
        CanvasPaperType.DOT_GRID to "Dots",
        CanvasPaperType.SKETCH_PAD to "Sketch",
        CanvasPaperType.BLACKBOARD to "Chalk"
    )

    val Stamps = listOf(
        StampType.STAR, StampType.HEART, StampType.FLOWER,
        StampType.PAW, StampType.SMILE, StampType.MOON
    )
}
