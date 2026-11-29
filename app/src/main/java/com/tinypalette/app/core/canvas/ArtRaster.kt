package com.tinypalette.app.core.canvas

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import com.tinypalette.app.data.vector.ART_H
import com.tinypalette.app.data.vector.ART_W
import com.tinypalette.app.data.vector.ArtTemplate
import com.tinypalette.app.data.vector.toAndroidPath
import kotlin.math.min

/** Line-art overlay (never erasable) + region map for bucket fill and scoring. */
class RasterArt(val overlay: Bitmap, val regions: RegionMap)

object ArtRaster {
    const val LINE_COLOR = 0x2B2B3A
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
