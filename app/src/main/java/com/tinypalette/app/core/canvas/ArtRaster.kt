package com.tinypalette.app.core.canvas

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import com.tinypalette.app.data.vector.ART_H
import com.tinypalette.app.data.vector.ART_W
import com.tinypalette.app.data.vector.ArtTemplate
import com.tinypalette.app.data.vector.toAndroidPath
import kotlin.math.min

/** Line-art overlay (never erasable) + region map for bucket fill and scoring. */
class RasterArt(val overlay: Bitmap, val regions: RegionMap)

/**
 * A tiny process-lifetime LRU of built [RasterArt]s, keyed by template id. Building a raster is ~100 ms
 * (SVG parse is already cached, but the region-map flood fill is not), which is what makes paging to the
 * next picture feel laggy. Keeping the current picture plus its neighbours built means a page flip is a
 * cache hit, so the canvas appears immediately. A [RasterArt] is read-only once built (the engine paints
 * into its own layer), so sharing one across engine instances is safe. Max 3 ≈ 30 MB.
 */
object RasterCache {
    private const val MAX = 3
    private val map = object : LinkedHashMap<String, RasterArt>(MAX + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, RasterArt>): Boolean = size > MAX
    }

    @Synchronized fun get(key: String): RasterArt? = map[key]
    @Synchronized fun put(key: String, value: RasterArt) { map[key] = value }
}

object ArtRaster {
    const val LINE_COLOR = 0x000000
    private const val BOUNDARY_DARKNESS = 110
    const val STROKE_UNITS = 4.4f

    /** Rasterises [template] once. Heavy (about 100 ms): call off the main thread. */
    fun build(template: ArtTemplate, w: Int, h: Int): RasterArt {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val scale = min(w / ART_W, h / ART_H)
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate((w - ART_W * scale) / 2f, (h - ART_H * scale) / 2f)
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.WHITE }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.BLACK
            strokeWidth = STROKE_UNITS * scale
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        for (shape in template.shapes) {
            val path = shape.ops.toAndroidPath()
            path.transform(matrix)
            if (shape.fill) canvas.drawPath(path, fill)
            canvas.drawPath(path, stroke)
        }
        return finish(bmp, w, h)
    }

    /**
     * Rasterises a single outline [path] expressed in [srcW] x [srcH] source units (e.g. an SVG
     * view-box). The shape is filled white and stroked black so the existing boundary/region
     * extraction produces the same fillable regions as a hand-authored template.
     * Heavy: call off the main thread.
     */
    fun buildFromPath(path: Path, srcW: Float, srcH: Float, w: Int, h: Int): RasterArt {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val scale = min(w / srcW, h / srcH)
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate((w - srcW * scale) / 2f, (h - srcH * scale) / 2f)
        }
        // Potrace traces the black ink as nested closed contours with opposite winding, so
        // filling with the default non-zero rule reproduces the line-art (holes stay open). A
        // thin stroke of the same colour keeps hairline strokes from anti-aliasing away.
        val scaled = Path(path).apply {
            fillType = Path.FillType.WINDING
            transform(matrix)
        }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.BLACK }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.BLACK
            strokeWidth = 1.5f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(scaled, ink)
        canvas.drawPath(scaled, stroke)
        return finish(bmp, w, h)
    }

    private fun finish(bmp: Bitmap, w: Int, h: Int): RasterArt {
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val boundary = BooleanArray(w * h)
        for (i in px.indices) {
            val darkness = 255 - (px[i] and 0xFF)
            boundary[i] = darkness > BOUNDARY_DARKNESS
            px[i] = if (darkness > 0) (darkness shl 24) or LINE_COLOR else 0
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h)
        return RasterArt(bmp, RegionMap.fromBoundary(boundary, w, h))
    }
}
