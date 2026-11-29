package com.tinypalette.app.ui.fx

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.fillMaxSize
import kotlinx.coroutines.channels.Channel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class PKind { STAR, HEART, SPARK, DOT, CONFETTI }

/**
 * Pooled particle system. No allocation per frame or per particle, driven by the display
 * frame clock, and it sleeps (zero CPU) when no particle is alive. Capped at [capacity].
 */
class ParticleField(private val capacity: Int = 240) {
    private val px = FloatArray(capacity)
    private val py = FloatArray(capacity)
    private val vx = FloatArray(capacity)
    private val vy = FloatArray(capacity)
    private val psize = FloatArray(capacity)
    private val age = FloatArray(capacity) { 1f }
    private val life = FloatArray(capacity) { 1f }
    private val gravity = FloatArray(capacity)
    private val spin = FloatArray(capacity)
    private val rot = FloatArray(capacity)
    private val argb = IntArray(capacity)
    private val kind = arrayOfNulls<PKind>(capacity)
    private var cursor = 0
    private val rnd = Random(11)

    var alive = 0
        private set

    /** Incremented every simulated frame; read only in the draw phase. */
    var frame by mutableLongStateOf(0L)
        private set

    internal val wake = Channel<Unit>(Channel.CONFLATED)

    fun emit(
        k: PKind, x: Float, y: Float, dx: Float, dy: Float,
        sz: Float, color: Int, lifeSec: Float, g: Float = 0f, spinDeg: Float = 0f
    ) {
        val i = cursor
        cursor = (cursor + 1) % capacity
        px[i] = x; py[i] = y; vx[i] = dx; vy[i] = dy
        psize[i] = sz; argb[i] = color; life[i] = lifeSec; age[i] = 0f
        gravity[i] = g; spin[i] = spinDeg; rot[i] = rnd.nextFloat() * 360f
        kind[i] = k
        if (alive == 0) alive = 1
        wake.trySend(Unit)
    }

    private fun pick(colors: IntArray): Int = colors[rnd.nextInt(colors.size)]

    /** A few glittering bits that float up from the brush tip. */
    fun trail(x: Float, y: Float, colors: IntArray, scale: Float = 1f) {
        val k = when (rnd.nextInt(4)) { 0 -> PKind.STAR; 1 -> PKind.SPARK; 2 -> PKind.HEART; else -> PKind.DOT }
        emit(
            k, x + (rnd.nextFloat() - 0.5f) * 18f, y + (rnd.nextFloat() - 0.5f) * 18f,
            (rnd.nextFloat() - 0.5f) * 90f, -30f - rnd.nextFloat() * 70f,
            (7f + rnd.nextFloat() * 9f) * scale, pick(colors), 0.7f + rnd.nextFloat() * 0.6f,
            g = 50f, spinDeg = (rnd.nextFloat() - 0.5f) * 240f
        )
    }

    /** Ring burst (fills, stamps). */
    fun burst(x: Float, y: Float, colors: IntArray, count: Int = 16, speed: Float = 260f, scale: Float = 1f) {
        for (i in 0 until count) {
            val a = (i.toFloat() / count) * 2f * PI.toFloat() + rnd.nextFloat() * 0.3f
            val s = speed * (0.55f + rnd.nextFloat() * 0.6f)
            val k = if (i % 3 == 0) PKind.STAR else if (i % 3 == 1) PKind.SPARK else PKind.HEART
            emit(
                k, x, y, cos(a) * s, sin(a) * s, (9f + rnd.nextFloat() * 10f) * scale,
                pick(colors), 0.8f + rnd.nextFloat() * 0.5f, g = 220f, spinDeg = (rnd.nextFloat() - 0.5f) * 420f
            )
        }
    }

    /** Fireworks shell. */
    fun firework(x: Float, y: Float, colors: IntArray) {
        for (i in 0 until 22) {
            val a = (i / 22f) * 2f * PI.toFloat()
            val s = 300f + rnd.nextFloat() * 120f
            emit(PKind.SPARK, x, y, cos(a) * s, sin(a) * s, 11f + rnd.nextFloat() * 6f, pick(colors), 1.1f, g = 260f)
        }
    }

    /** Confetti falling from the top of a [width] wide area. */
    fun confetti(width: Float, count: Int, colors: IntArray) {
        for (i in 0 until count) {
            emit(
                PKind.CONFETTI, rnd.nextFloat() * width, -20f - rnd.nextFloat() * 120f,
                (rnd.nextFloat() - 0.5f) * 140f, 120f + rnd.nextFloat() * 160f,
                9f + rnd.nextFloat() * 8f, pick(colors), 2.3f + rnd.nextFloat() * 1.1f,
                g = 90f, spinDeg = (rnd.nextFloat() - 0.5f) * 720f
            )
        }
    }

    internal fun tick(dt: Float) {
        var n = 0
        for (i in 0 until capacity) {
            if (age[i] >= life[i]) continue
            age[i] += dt
            if (age[i] >= life[i]) continue
            vy[i] += gravity[i] * dt
            px[i] += vx[i] * dt
            py[i] += vy[i] * dt
            rot[i] += spin[i] * dt
            n++
        }
        alive = n
        frame++
    }

    private val path = Path()

    fun draw(scope: DrawScope) = with(scope) {
        for (i in 0 until capacity) {
            val a = age[i]
            val l = life[i]
            if (a >= l) continue
            val t = a / l
            val fade = if (t < 0.12f) t / 0.12f else 1f - (t - 0.12f) / 0.88f
            val grow = if (t < 0.18f) 0.4f + 0.6f * (t / 0.18f) else 1f - 0.35f * ((t - 0.18f) / 0.82f)
            val twinkle = 0.78f + 0.22f * sin(a * 18f + i)
            val r = psize[i] * grow * (if (kind[i] == PKind.SPARK) twinkle else 1f)
            val c = Color(argb[i]).copy(alpha = fade.coerceIn(0f, 1f))
            val center = Offset(px[i], py[i])
            when (kind[i]) {
                PKind.DOT -> drawCircle(c, r * 0.7f, center)
                PKind.STAR -> {
                    star(center, r, r * 0.45f, 5, rot[i])
                    drawPath(path, c)
                }
                PKind.SPARK -> {
                    star(center, r * 1.15f, r * 0.28f, 4, rot[i])
                    drawPath(path, c)
                }
                PKind.HEART -> {
                    heart(center, r)
                    drawPath(path, c)
                }
                PKind.CONFETTI -> rotate(rot[i], center) {
                    drawRect(c, Offset(center.x - r * 0.5f, center.y - r * 0.28f), Size(r, r * 0.56f))
                }
                null -> Unit
            }
        }
    }

    private fun star(c: Offset, outer: Float, inner: Float, points: Int, rotDeg: Float) {
        path.rewind()
        val base = (rotDeg - 90f) * PI.toFloat() / 180f
        for (i in 0 until points * 2) {
            val rad = if (i % 2 == 0) outer else inner
            val ang = base + i * PI.toFloat() / points
            val x = c.x + rad * cos(ang)
            val y = c.y + rad * sin(ang)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    private fun heart(c: Offset, r: Float) {
        val k = r / 70f
        path.rewind()
        path.moveTo(c.x, c.y + 60 * k)
        path.cubicTo(c.x - 100 * k, c.y - 10 * k, c.x - 55 * k, c.y - 75 * k, c.x, c.y - 26 * k)
        path.cubicTo(c.x + 55 * k, c.y - 75 * k, c.x + 100 * k, c.y - 10 * k, c.x, c.y + 60 * k)
        path.close()
    }
}

/** Runs and draws a [ParticleField]; costs nothing while the field is empty. */
@Composable
fun ParticleLayer(field: ParticleField, modifier: Modifier = Modifier.fillMaxSize(), onSize: (Float, Float) -> Unit = { _, _ -> }) {
    LaunchedEffect(field) {
        var last = 0L
        while (true) {
            field.wake.receive()
            last = 0L
            while (field.alive > 0) {
                withFrameNanos { now ->
                    val dt = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    last = now
                    field.tick(dt)
                }
            }
        }
    }
    Canvas(modifier.onSizeChanged { onSize(it.width.toFloat(), it.height.toFloat()) }) {
        field.frame
        field.draw(this)
    }
}
