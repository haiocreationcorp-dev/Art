package com.tinypalette.app.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.tinypalette.app.core.canvas.CanvasEngine
import com.tinypalette.app.data.ArtStore
import com.tinypalette.app.data.vector.ART_H
import com.tinypalette.app.data.vector.ART_W
import com.tinypalette.app.data.vector.ArtTemplates
import com.tinypalette.app.data.vector.SvgArtLoader
import com.tinypalette.app.data.vector.toAndroidPath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

private class ThumbShape(val path: Path, val fill: Boolean)
private class SvgThumb(val path: Path, val srcW: Float, val srcH: Float)

/**
 * Shows the child's own finished picture in the book pages: their saved colour layer with the black
 * line art drawn on top. Falls back to [ArtThumbnail] (palette tint or white line art) while the
 * painting loads or when the picture was never coloured.
 */
@Composable
fun PaintedThumbnail(
    artKey: String,
    templateId: String,
    store: ArtStore,
    palette: List<Int>?,
    modifier: Modifier = Modifier,
    // What an un-painted card shows: the finished colour reference (book covers) or plain black-and-
    // white line art (page cards, so the child sees an empty picture waiting to be coloured).
    referenceWhenUnpainted: Boolean = true
) {
    val key = "level_$artKey"
    var painted by remember(key) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(key) {
        painted = withContext(Dispatchers.IO) { store.loadThumb(key) }?.asImageBitmap()
    }
    val bmp = painted
    if (bmp == null) {
        if (referenceWhenUnpainted) {
            // Book cover: preview the bundled finished reference image so the shelf shows real
            // colours (falls back to line art when no reference exists).
            RefThumbnail(artKey, templateId, palette, modifier)
        } else {
            // Page card: plain black-and-white outline, ready to be coloured.
            ArtThumbnail(templateId, modifier, palette = null)
        }
        return
    }
    // The colour layer is 4:3 (the canvas aspect). Lay it in the largest 4:3 box that fits, then
    // stroke the outlines over it — both use the same fit, so colours sit exactly inside the lines.
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val ratio = CanvasEngine.W.toFloat() / CanvasEngine.H
        val content = if (maxWidth / maxHeight > ratio) Modifier.fillMaxHeight().aspectRatio(ratio)
                      else Modifier.fillMaxWidth().aspectRatio(ratio)
        Box(content) {
            Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            ArtThumbnail(templateId, Modifier.fillMaxSize(), palette = null, lineOnly = true)
        }
    }
}

/**
 * The finished reference image (assets/refs/<artKey>.webp), downsampled, filling the card. Falls
 * back to the vector [ArtThumbnail] (palette tint / line art) while it loads or when the picture has
 * no bundled reference. Used as the "not coloured yet" preview so cards show the real colours.
 */
@Composable
private fun RefThumbnail(artKey: String, templateId: String, palette: List<Int>?, modifier: Modifier) {
    val context = LocalContext.current
    var ref by remember(artKey) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(artKey) {
        ref = withContext(Dispatchers.IO) { RefImageStore.loadThumb(context, artKey) }
    }
    val img = ref
    if (img == null) {
        ArtThumbnail(templateId, modifier, palette)
    } else {
        Image(img, null, modifier, contentScale = ContentScale.Crop)
    }
}

/**
 * Vector preview of a picture. With [palette] the regions are tinted (reference sample / finished
 * picture); without it the picture is drawn as white line art.
 */
@Composable
fun ArtThumbnail(templateId: String, modifier: Modifier = Modifier, palette: List<Int>? = null, lineOnly: Boolean = false) {
    val isSvg = templateId.startsWith(SvgArtLoader.PREFIX)
    val context = LocalContext.current
    val svg = remember(templateId) {
        if (isSvg) SvgArtLoader.load(context.applicationContext, templateId)?.let {
            SvgThumb(it.path.asComposePath(), it.srcW, it.srcH)
        } else null
    }
    if (isSvg) {
        Canvas(modifier) {
            val s = svg ?: return@Canvas
            val sc = min(size.width / s.srcW, size.height / s.srcH)
            withTransform({
                translate((size.width - s.srcW * sc) / 2f, (size.height - s.srcH * sc) / 2f)
                scale(sc, sc, Offset.Zero)
            }) {
                drawPath(s.path, Color(0xFF2B2B3A))
            }
        }
        return
    }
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
                if (s.fill && !lineOnly) {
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
