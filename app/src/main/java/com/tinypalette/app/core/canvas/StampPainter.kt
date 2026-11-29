package com.tinypalette.app.core.canvas

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Draws kid stickers straight into the colour layer. */
internal object StampPainter {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val cut = Path()
    private val rect = RectF()

    fun draw(canvas: Canvas, type: StampType, cx: Float, cy: Float, r: Float, color: Int, rotDeg: Float) {
        canvas.save()
        canvas.rotate(rotDeg, cx, cy)
        val outline = darker(color)
        line.color = outline
        line.strokeWidth = (r * 0.09f).coerceAtLeast(2f)
        fill.color = color
        when (type) {
            StampType.STAR -> {
                star(cx, cy, r, r * 0.46f)
                canvas.drawPath(path, fill); canvas.drawPath(path, line)
            }
            StampType.HEART -> {
                val k = r / 100f
                path.rewind()
                path.moveTo(cx, cy + 85 * k)
                path.cubicTo(cx - 140 * k, cy - 15 * k, cx - 75 * k, cy - 105 * k, cx, cy - 38 * k)
                path.cubicTo(cx + 75 * k, cy - 105 * k, cx + 140 * k, cy - 15 * k, cx, cy + 85 * k)
                path.close()
                canvas.drawPath(path, fill); canvas.drawPath(path, line)
            }
            StampType.FLOWER -> {
                for (i in 0 until 6) {
                    val a = i * PI / 3
                    val px = cx + (r * 0.55f * cos(a)).toFloat()
                    val py = cy + (r * 0.55f * sin(a)).toFloat()
                    canvas.drawCircle(px, py, r * 0.42f, fill)
                    canvas.drawCircle(px, py, r * 0.42f, line)
                }
                fill.color = 0xFFFFEB3B.toInt()
                canvas.drawCircle(cx, cy, r * 0.32f, fill)
                canvas.drawCircle(cx, cy, r * 0.32f, line)
            }
            StampType.PAW -> {
                rect.set(cx - r * 0.55f, cy - r * 0.05f, cx + r * 0.55f, cy + r * 0.85f)
                canvas.drawOval(rect, fill); canvas.drawOval(rect, line)
                val toes = arrayOf(-0.72f to -0.3f, -0.26f to -0.72f, 0.26f to -0.72f, 0.72f to -0.3f)
                for ((dx, dy) in toes) {
                    rect.set(cx + dx * r - r * 0.2f, cy + dy * r - r * 0.26f, cx + dx * r + r * 0.2f, cy + dy * r + r * 0.26f)
                    canvas.drawOval(rect, fill); canvas.drawOval(rect, line)
                }
            }
            StampType.SMILE -> {
                canvas.drawCircle(cx, cy, r, fill); canvas.drawCircle(cx, cy, r, line)
                fill.color = 0xFF3E2723.toInt()
                canvas.drawCircle(cx - r * 0.34f, cy - r * 0.2f, r * 0.11f, fill)
                canvas.drawCircle(cx + r * 0.34f, cy - r * 0.2f, r * 0.11f, fill)
                line.color = 0xFF3E2723.toInt()
                line.strokeWidth = r * 0.1f
                rect.set(cx - r * 0.5f, cy - r * 0.35f, cx + r * 0.5f, cy + r * 0.55f)
                canvas.drawArc(rect, 20f, 140f, false, line)
            }
            StampType.MOON -> {
                path.rewind(); path.addCircle(cx, cy, r, Path.Direction.CW)
                cut.rewind(); cut.addCircle(cx + r * 0.5f, cy - r * 0.18f, r * 0.82f, Path.Direction.CW)
                path.op(cut, Path.Op.DIFFERENCE)
                canvas.drawPath(path, fill); canvas.drawPath(path, line)
            }
        }
        canvas.restore()
    }

    private fun star(cx: Float, cy: Float, outer: Float, inner: Float) {
        path.rewind()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) outer else inner
            val a = (-90 + i * 36) * PI / 180
            val x = cx + (rad * cos(a)).toFloat()
            val y = cy + (rad * sin(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    private fun darker(c: Int): Int {
        val r = ((c shr 16) and 0xFF) * 6 / 10
        val g = ((c shr 8) and 0xFF) * 6 / 10
        val b = (c and 0xFF) * 6 / 10
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
