package com.tinypalette.app.core.theme

import androidx.compose.ui.graphics.Color
import com.tinypalette.app.core.canvas.CanvasPaperType
import com.tinypalette.app.core.canvas.StampType

/** Colours, brush sizes, paper styles and stickers offered to kids. */
object ColorPalettes {
    val Colors = listOf(
        Color(0xFFFF1744), Color(0xFFFF9100), Color(0xFFFFEA00), Color(0xFF00E676),
        Color(0xFF00BFA5), Color(0xFF29B6F6), Color(0xFF2962FF), Color(0xFF7C4DFF),
        Color(0xFFFF4081), Color(0xFF8D6E63), Color(0xFF212121), Color(0xFFFFFFFF)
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
