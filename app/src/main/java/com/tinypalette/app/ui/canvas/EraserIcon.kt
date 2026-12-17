package com.tinypalette.app.ui.canvas

import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * A classic rectangular eraser shape. Drawn as a tilted, slightly 3-D block: a rounded white body
 * (the eraser proper) with a darker band near the bottom that reads as the "used" edge. Tilted
 * ~15° so it reads as an eraser laying on its side instead of a plain rectangle.
 *
 * The icon uses `Color.White` for its fills so [androidx.compose.material3.Icon] can re-tint the
 * whole glyph via its `tint` parameter (that's how the material Icon composable paints vectors —
 * it ignores the vector's own fill colour unless you pass `LocalContentColor`).
 */
val EraserIconRect: ImageVector by lazy {
    ImageVector.Builder(
        name = "EraserRect",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Main body: a rounded rectangle, tilted slightly. Drawn as a quad-ish path.
        //   Top-left  (3.5,  6.5)   Top-right (20.5,  5.5)
        //   Bot-left  (4.5, 17.5)   Bot-right (21.5, 16.5)
        path(
            fill = SolidColor(Color.White),
            fillAlpha = 1f,
            stroke = SolidColor(Color.White),
            strokeAlpha = 0f,
            strokeLineWidth = 0f,
            strokeLineCap = StrokeCap.Butt,
            strokeLineJoin = StrokeJoin.Miter,
            strokeLineMiter = 1f,
            pathFillType = PathFillType.NonZero
        ) {
            // rounded top-left corner
            moveTo(5.0f, 5.5f)
            lineTo(19.5f, 4.5f)
            // round the top-right
            quadTo(21.5f, 4.4f, 21.6f, 6.4f)
            lineTo(22.3f, 16.4f)
            // round the bottom-right
            quadTo(22.5f, 18.4f, 20.5f, 18.5f)
            lineTo(6.0f, 19.5f)
            // round the bottom-left
            quadTo(4.0f, 19.6f, 3.9f, 17.6f)
            lineTo(3.2f, 7.6f)
            // round the top-left
            quadTo(3.0f, 5.6f, 5.0f, 5.5f)
            close()
        }
        // The "used" band — a slim darker (semi-transparent) rectangle across the lower third.
        path(
            fill = SolidColor(Color(0x66000000)),
            fillAlpha = 1f,
            stroke = SolidColor(Color.White),
            strokeAlpha = 0f,
            strokeLineWidth = 0f,
            strokeLineCap = StrokeCap.Butt,
            strokeLineJoin = StrokeJoin.Miter,
            strokeLineMiter = 1f,
            pathFillType = PathFillType.NonZero
        ) {
            moveTo(4.1f, 14.3f)
            lineTo(22.0f, 13.3f)
            lineTo(22.2f, 15.8f)
            lineTo(4.3f, 16.8f)
            close()
        }
    }.build()
}
