package com.tinypalette.app.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.tinypalette.app.data.vector.ART_H
import com.tinypalette.app.data.vector.ART_W
import com.tinypalette.app.data.vector.ArtTemplates
import com.tinypalette.app.data.vector.toAndroidPath
import kotlin.math.min

private class ThumbShape(val path: Path, val fill: Boolean)

/**
 * Vector preview of a picture. With [palette] the regions are tinted (reference sample / finished
 * picture); without it the picture is drawn as white line art.
 */
@Composable
fun ArtThumbnail(templateId: String, modifier: Modifier = Modifier, palette: List<Int>? = null) {
    val shapes = remember(templateId) {
        ArtTemplates.get(templateId)?.shapes?.map { ThumbShape(it.ops.toAndroidPath().asComposePath(), it.fill) } ?: emptyList()
    }
    Canvas(modifier) {
        val sc = min(size.width / ART_W, size.height / ART_H)
        withTransform({
            translate((size.width - ART_W * sc) / 2f, (size.height - ART_H * sc) / 2f)
            scale(sc, sc, Offset.Zero)
        }) {
            var colorIndex = 0
            for (s in shapes) {
                if (s.fill) {
                    val c = if (palette != null && palette.isNotEmpty()) Color(palette[colorIndex++ % palette.size]) else Color.White
                    drawPath(s.path, c)
                }
                drawPath(
                    s.path, Color(0xFF2B2B3A),
                    style = Stroke(width = 4.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}
