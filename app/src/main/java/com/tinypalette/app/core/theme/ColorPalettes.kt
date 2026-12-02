package com.tinypalette.app.core.theme

import androidx.compose.ui.graphics.Color
import com.tinypalette.app.core.canvas.CanvasPaperType
import com.tinypalette.app.core.canvas.StampType

/** Colours, brush sizes, paper styles and stickers offered to kids. */
object ColorPalettes {
    /** 24 artist-pigment colours, ordered warm to cool to neutral. */
    val Colors = listOf(
        Color(0xFFFFFFFF), // White
        Color(0xFFFFF36D), // Light Yellow Glaze
        Color(0xFFFFD000), // Cadmium Yellow
        Color(0xFFFFAA00), // Dark Chrome Yellow
        Color(0xFFF47321), // Dark Cadmium Orange
        Color(0xFFF04438), // Pale Geranium Lake
        Color(0xFFD92332), // Deep Scarlet Red
        Color(0xFF9B1836), // Dark Red
        Color(0xFFB72D83), // Magenta
        Color(0xFF403B91), // Helioblue Reddish
        Color(0xFF234CA0), // Ultramarine
        Color(0xFF729BD5), // Light Ultramarine
        Color(0xFF007CB7), // Phthalo Blue
        Color(0xFF005B45), // Dark Phthalo Green
        Color(0xFF009B68), // Emerald Green
        Color(0xFF90C84B), // Light Green
        Color(0xFF899E53), // Earth Green Yellowish
        Color(0xFFA54A3D), // Venetian Red
        Color(0xFFBC753C), // Burnt Ochre
        Color(0xFF927242), // Raw Umber
        Color(0xFF574032), // Walnut Brown
        Color(0xFFCBC6BF), // Warm Grey II
        Color(0xFF77706A), // Warm Grey V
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
