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
    val height: Int = H,
    historyDepth: Int = HISTORY
) {
    companion object {
        const val W = 1280
        const val H = 960
        const val HISTORY = 20
        /** Minimum paint share before a doodle/picture counts as "worked on". */
        private const val DOODLE_FILL_TOLERANCE = 150
    }

    val colorBitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(colorBitmap)
    private val pixels = IntArray(width * height)
    private val history = SnapshotHistory(width * height, historyDepth)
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
    // White "paper-tooth" grain punched over the crayon colour (specks + short streaks).
    private val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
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
    // Crayon centre-line, recorded during the stroke; its grain is laid down in one final pass at
    // [end] so later segments' solid bases can never paint over it (see [paintCrayonTexture]).
    private val crayonX = ArrayList<Float>()
    private val crayonY = ArrayList<Float>()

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
        crayonX.clear(); crayonY.clear()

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
        if (tool == ToolType.CRAYON) recordCrayonPoint(x, y)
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
        if (tool == ToolType.CRAYON) recordCrayonPoint(x, y)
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
        }
        // Lay the crayon grain over the whole finished stroke, after every solid base is down, so
        // nothing can paint over it (this is why the texture now covers the whole line, not just the
        // last bit).
        if (tool == ToolType.CRAYON) {
            recordCrayonPoint(lastX, lastY)
            paintCrayonTexture()
        }
        bump()
        strokeActive = false
    }

    /**
     * Aborts the in-progress stroke and restores the canvas to just before it began (used when a
     * second finger lands to start a pinch-zoom). [pixels] still holds the pre-stroke snapshot taken
     * in [begin], since brush/stamp/sparkle strokes draw straight onto the bitmap, never into it.
     */
    fun cancelStroke() {
        if (!strokeActive) return
        colorBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        history.dropLast()
        strokeActive = false
        strokeChanged = false
        crayonX.clear(); crayonY.clear()
        bump()
        historyVersion++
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
            ToolType.CRAYON -> p.strokeWidth = size * 0.98f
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
            // Crayon grain is NOT applied here (per segment) — it is laid down in one pass at the
            // end of the stroke, see [paintCrayonTexture].
            ToolType.SPARKLE -> sprinkle(x0, y0, x1, y1, (n / 2) + 1, size * 0.7f, 2.6f, 235, Color.WHITE)
            else -> Unit
        }
    }

    /** Record a crayon centre-line point, resampled to a minimum spacing so the final grain fill
     *  stays an even density no matter how fast or slow the stroke was drawn. */
    private fun recordCrayonPoint(x: Float, y: Float) {
        if (crayonX.isEmpty()) { crayonX.add(x); crayonY.add(y); return }
        val lx = crayonX[crayonX.size - 1]; val ly = crayonY[crayonY.size - 1]
        if (hypot(x - lx, y - ly) >= (size * 0.18f).coerceAtLeast(3f)) { crayonX.add(x); crayonY.add(y) }
    }

    /** Lay the white paper-tooth grain over the whole finished crayon stroke, once, after all the
     *  solid colour is down — so later segments can't paint over it. */
    private fun paintCrayonTexture() {
        val pts = crayonX.size
        if (pts >= 2) {
            for (i in 0 until pts - 1) crayonGrain(crayonX[i], crayonY[i], crayonX[i + 1], crayonY[i + 1])
        } else if (pts == 1) {
            crayonGrain(crayonX[0], crayonY[0], crayonX[0], crayonY[0])
        }
        crayonX.clear(); crayonY.clear()
    }

    /**
     * Crayon texture = a solid colour line (drawn by [paintSegment]) with dense white "paper-tooth"
     * grain punched over the INSIDE of it — a scatter of fine specks and short streaks aligned to
     * the stroke, like wax skipping over toothy paper. The grain count tracks the segment area so
     * the texture stays even at every brush size and drawing speed, and it stays within the line so
     * the outer edge isn't fuzzy.
     */
    private fun crayonGrain(x0: Float, y0: Float, x1: Float, y1: Float) {
        val half = size * 0.46f               // crayon half-width is ≈ size*0.49, so grain stays in
        val dx = x1 - x0; val dy = y1 - y0
        val len = hypot(dx, dy)
        val ux: Float; val uy: Float          // unit vector along the stroke
        val nx: Float; val ny: Float          // unit vector across the stroke
        if (len > 0.001f) { ux = dx / len; uy = dy / len; nx = -uy; ny = ux }
        else { ux = 1f; uy = 0f; nx = 0f; ny = 1f }
        // White grain tuned so the paper shows through on ~10% of the stroke while the colour keeps
        // ~90% — evenly spread (count tracks the segment's area so density stays constant).
        val n = (len.coerceAtLeast(1.5f) * (half * 2f) * 0.022f).toInt().coerceIn(1, 1400)
        for (i in 0 until n) {
            val t = rnd.nextFloat()
            val across = (rnd.nextFloat() * 2f - 1f) * half
            val cx = x0 + dx * t + nx * across
            val cy = y0 + dy * t + ny * across
            grainPaint.color = Color.WHITE
            grainPaint.alpha = 200 + rnd.nextInt(56)    // 200..255 : paper clearly showing through
            if (rnd.nextFloat() < 0.5f) {
                // Short directional streak — the characteristic crayon "skip".
                grainPaint.style = Paint.Style.STROKE
                grainPaint.strokeWidth = 0.6f + rnd.nextFloat() * 1.1f
                val sl = 2f + rnd.nextFloat() * 7f
                canvas.drawLine(cx - ux * sl * 0.5f, cy - uy * sl * 0.5f, cx + ux * sl * 0.5f, cy + uy * sl * 0.5f, grainPaint)
            } else {
                grainPaint.style = Paint.Style.FILL
                val r = 0.5f + rnd.nextFloat() * 1.2f
                canvas.drawCircle(cx, cy, r, grainPaint)
            }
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

    /**
     * Swaps this engine to a fresh, unpainted picture: wipes the colour layer and drops undo history
     * WITHOUT recording an undo step. Used when paging to a picture that has no saved progress while
     * reusing one long-lived engine (so the canvas changes without a full rebuild).
     */
    fun wipe() {
        colorBitmap.eraseColor(Color.TRANSPARENT)
        history.clear()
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
