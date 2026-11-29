package com.tinypalette.app.core.canvas

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Owns the colour layer (transparent ARGB bitmap), brushes, bucket fill, stamps and undo.
 * The line-art overlay is a separate bitmap, so the eraser can never damage the outlines.
 *
 * [revision] is a Compose state that is bumped on every pixel change; it is read only inside the
 * draw phase, so painting never causes recomposition.
 */
class CanvasEngine(
    val width: Int = W,
    val height: Int = H
) {
    companion object {
        const val W = 1280
        const val H = 960
        const val HISTORY = 8
        /** Minimum paint share before a doodle/picture counts as "worked on". */
        private const val DOODLE_FILL_TOLERANCE = 150
    }

    val colorBitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(colorBitmap)
    private val pixels = IntArray(width * height)
    private val history = SnapshotHistory(width * height, HISTORY)
    private val rnd = Random(7)

    var art: RasterArt? = null
        private set

    var revision by mutableIntStateOf(0)
        private set

    /** Bumped whenever undo/redo availability may have changed (read by the tool panel). */
    var historyVersion by mutableIntStateOf(0)
        private set

    fun canUndo() = history.canUndo()
    fun canRedo() = history.canRedo()

    // ---- paints -----------------------------------------------------------------------------
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val srcPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC) }
    private val clearXfer = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    private val blurCache = HashMap<Int, BlurMaskFilter>()
    private val segment = Path()

    // ---- stroke state -----------------------------------------------------------------------
    private var tool = ToolType.MARKER
    private var color = Color.RED
    private var size = 16f
    private var stamp = StampType.STAR
    private var lastX = 0f
    private var lastY = 0f
    private var midX = 0f
    private var midY = 0f
    private var travelled = 0f
    private var hue = 0f
    private var stamping = false
    private var strokeActive = false
    private var strokeChanged = false

    fun setArt(raster: RasterArt?) {
        art = raster
        bump()
    }

    /** Restores a saved colour layer. */
    fun load(saved: Bitmap) {
        canvas.drawBitmap(saved, 0f, 0f, srcPaint)
        history.clear()
        bump()
    }

    // ---- gestures ---------------------------------------------------------------------------

    /** @return false when the touch did nothing (e.g. a bucket tap that changed no pixel). */
    fun begin(x: Float, y: Float, tool: ToolType, color: Int, size: Float, stamp: StampType): Boolean {
        this.tool = tool
        this.color = color
        this.size = size
        this.stamp = stamp
        lastX = x; lastY = y; midX = x; midY = y
        travelled = 0f
        stamping = false
        strokeActive = false
        strokeChanged = false

        if (tool == ToolType.BUCKET_FILL) return bucket(x, y, color)

        colorBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        history.record(pixels)
        strokeActive = true
        strokeChanged = true
        when (tool) {
            ToolType.STAMP -> {
                stamping = true
                drawStampAt(x, y)
            }
            ToolType.SPARKLE -> {
                hue = rnd.nextFloat() * 360f
                dot(x, y)
            }
            else -> dot(x, y)
        }
        bump()
        historyVersion++
        return true
    }

    fun move(x: Float, y: Float) {
        if (!strokeActive) return
        val d = hypot(x - lastX, y - lastY)
        if (d < 0.6f) return
        travelled += d
        if (stamping) {
            if (hypot(x - midX, y - midY) >= size * 1.7f) {
                drawStampAt(x, y)
                midX = x; midY = y
            }
            lastX = x; lastY = y
            bump()
            return
        }
        val mx = (lastX + x) / 2f
        val my = (lastY + y) / 2f
        segment.rewind()
        segment.moveTo(midX, midY)
        segment.quadTo(lastX, lastY, mx, my)
        paintSegment(segment, midX, midY, mx, my)
        midX = mx; midY = my
        lastX = x; lastY = y
        bump()
    }

    fun end() {
        if (!strokeActive) return
        if (!stamping && (midX != lastX || midY != lastY)) {
            segment.rewind()
            segment.moveTo(midX, midY)
            segment.lineTo(lastX, lastY)
            paintSegment(segment, midX, midY, lastX, lastY)
            bump()
        }
        strokeActive = false
    }

    // ---- brushes ----------------------------------------------------------------------------

    private fun configure(p: Paint, width: Float) {
        p.shader = null
        p.maskFilter = null
        p.xfermode = null
        p.alpha = 255
        p.color = color
        p.strokeWidth = width
        when (tool) {
            ToolType.PENCIL -> p.strokeWidth = (size * 0.4f).coerceAtLeast(3f)
            ToolType.CRAYON -> p.strokeWidth = size * 0.9f
            ToolType.BRUSH -> {
                p.strokeWidth = size
                p.maskFilter = blurCache.getOrPut((size * 10).toInt()) { BlurMaskFilter(size * 0.22f, BlurMaskFilter.Blur.NORMAL) }
            }
            ToolType.SPARKLE -> p.color = Color.HSVToColor(floatArrayOf(hue % 360f, 0.85f, 1f))
            ToolType.ERASER -> {
                p.strokeWidth = size * 1.5f
                p.xfermode = clearXfer
            }
            else -> p.strokeWidth = size
        }
    }

    private fun dot(x: Float, y: Float) {
        configure(strokePaint, size)
        dotPaint.shader = null
        dotPaint.maskFilter = strokePaint.maskFilter
        dotPaint.xfermode = strokePaint.xfermode
        dotPaint.color = strokePaint.color
        canvas.drawCircle(x, y, strokePaint.strokeWidth / 2f, dotPaint)
        texture(x, y, x, y)
        dotPaint.maskFilter = null
        dotPaint.xfermode = null
    }

    private fun paintSegment(path: Path, x0: Float, y0: Float, x1: Float, y1: Float) {
        if (tool == ToolType.SPARKLE) hue += hypot(x1 - x0, y1 - y0) * 1.6f
        configure(strokePaint, size)
        canvas.drawPath(path, strokePaint)
        strokePaint.maskFilter = null
        strokePaint.xfermode = null
        texture(x0, y0, x1, y1)
    }

    /** Grain for pencil/crayon and glitter for the sparkle brush. */
    private fun texture(x0: Float, y0: Float, x1: Float, y1: Float) {
        val dist = hypot(x1 - x0, y1 - y0)
        val n = (dist / 3f).toInt() + 1
        when (tool) {
            ToolType.PENCIL -> sprinkle(x0, y0, x1, y1, n, size * 0.34f, 1.1f, 150, color)
            ToolType.CRAYON -> sprinkle(x0, y0, x1, y1, n * 2, size * 0.58f, 2.4f, 255, color)
            ToolType.SPARKLE -> sprinkle(x0, y0, x1, y1, (n / 2) + 1, size * 0.7f, 2.6f, 235, Color.WHITE)
            else -> Unit
        }
    }

    private fun sprinkle(
        x0: Float, y0: Float, x1: Float, y1: Float,
        count: Int, spread: Float, radius: Float, alpha: Int, c: Int
    ) {
        dotPaint.color = c
        dotPaint.alpha = alpha
        for (i in 0 until count) {
            val t = rnd.nextFloat()
            val px = x0 + (x1 - x0) * t + (rnd.nextFloat() * 2f - 1f) * spread
            val py = y0 + (y1 - y0) * t + (rnd.nextFloat() * 2f - 1f) * spread
            canvas.drawCircle(px, py, radius * (0.5f + rnd.nextFloat() * 0.7f), dotPaint)
        }
        dotPaint.alpha = 255
    }

    private fun drawStampAt(x: Float, y: Float) {
        StampPainter.draw(canvas, stamp, x, y, size * 1.9f, color, (rnd.nextFloat() - 0.5f) * 30f)
    }

    // ---- bucket -----------------------------------------------------------------------------

    private fun bucket(x: Float, y: Float, c: Int): Boolean {
        val xi = x.toInt()
        val yi = y.toInt()
        if (xi !in 0 until width || yi !in 0 until height) return false
        colorBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        history.record(pixels)
        val raster = art
        val changed = if (raster != null) {
            val id = raster.regions.regionAt(xi, yi)
            raster.regions.paintRegion(pixels, id, c)
        } else {
            FloodFill.fill(pixels, width, height, xi, yi, c, DOODLE_FILL_TOLERANCE)
        }
        if (!changed) {
            history.dropLast()
            return false
        }
        colorBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        bump()
        historyVersion++
        return true
    }

    // ---- history ----------------------------------------------------------------------------

    fun undo(): Boolean = restore { history.undo(pixels) }

    fun redo(): Boolean = restore { history.redo(pixels) }

    private inline fun restore(op: () -> Boolean): Boolean {
        colorBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        if (!op()) return false
        colorBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        bump()
        historyVersion++
        return true
    }

    fun clear() {
        colorBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        history.record(pixels)
        colorBitmap.eraseColor(Color.TRANSPARENT)
        bump()
        historyVersion++
    }

    // ---- scoring & saving -------------------------------------------------------------------

    /** Share (0..1) of the picture that carries paint; 0 for doodles. */
    fun paintedFraction(): Float {
        val raster = art ?: return 0f
        colorBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        return Scoring.paintedFraction(pixels, raster.regions)
    }

    fun snapshot(): Bitmap = colorBitmap.copy(Bitmap.Config.ARGB_8888, false)

    private fun bump() {
        revision++
    }
}
