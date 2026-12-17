package com.tinypalette.app.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tinypalette.app.ui.fx.rememberClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Shared, hoisted mood for the mascots. The studio sets [look] while the child paints, and calls
 * [cheer] on fills / completion; mascots animate in response.
 */
class MascotState {
    /** Where the child is touching, normalised -1..1 around the screen centre (or null when idle). */
    var lookX by mutableFloatStateOf(0f)
    var lookY by mutableFloatStateOf(0f)
    var painting by mutableFloatStateOf(0f)
    internal var cheerTick by mutableFloatStateOf(0f)

    fun look(nx: Float, ny: Float) { lookX = nx.coerceIn(-1f, 1f); lookY = ny.coerceIn(-1f, 1f); painting = 1f }
    fun rest() { painting = 0f; lookX = 0f; lookY = 0f }
    fun cheer() { cheerTick += 1f }
}

@Composable
fun rememberMascotState() = remember { MascotState() }

/** Sun friend: spinning + pulsing rays, breathing, blinking, pupils track the finger, jumps on cheer. */
@Composable
fun SmilingSunMascot(state: MascotState, modifier: Modifier = Modifier, sizeDp: Dp = 92.dp) {
    val clock = rememberClock()
    val hop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var blink by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(1800, 4200))
            blink = 1f; delay(120); blink = 0f
        }
    }
    LaunchedEffect(state.cheerTick) {
        if (state.cheerTick > 0f) scope.launch {
            hop.snapTo(-1f)
            hop.animateTo(0f, spring(dampingRatio = 0.28f, stiffness = Spring.StiffnessLow))
        }
    }
    Box(modifier.size(sizeDp)) {
        Canvas(
            Modifier
                .size(sizeDp)
                .graphicsLayer { translationY = hop.value * 26f; scaleX = 1f + (-hop.value) * 0.12f; scaleY = 1f - (-hop.value) * 0.08f }
        ) {
            val t = clock()
            val c = Offset(size.width / 2f, size.height / 2f + sin(t * 2.2f) * 1.5f)
            val breathe = 1f + 0.035f * sin(t * 2.2f)
            val r = size.width * 0.29f * breathe
            val excite = state.painting

            for (i in 0 until 14) {
                val a = (i * 360f / 14f + t * (22f + 40f * excite)) * PI.toFloat() / 180f
                val len = r * (0.34f + 0.2f * sin(t * 3.2f + i * 0.9f)) * (1f + 0.35f * excite)
                drawLine(
                    Color(0xFFFFB300),
                    Offset(c.x + cos(a) * (r + 4f), c.y + sin(a) * (r + 4f)),
                    Offset(c.x + cos(a) * (r + 4f + len), c.y + sin(a) * (r + 4f + len)),
                    strokeWidth = 7f, cap = StrokeCap.Round
                )
            }
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF59D), Color(0xFFFFD54F), Color(0xFFFFB300)), c, r), r, c)
            drawCircle(Color(0xFFFF8F00), r, c, style = Stroke(3f))

            val ex = r * 0.38f
            val ey = c.y - r * 0.12f
            val px = state.lookX * r * 0.1f
            val py = state.lookY * r * 0.08f
            for (s in intArrayOf(-1, 1)) {
                val e = Offset(c.x + s * ex, ey)
                if (blink > 0.5f) {
                    drawLine(Color(0xFF3E2723), Offset(e.x - 6f, e.y), Offset(e.x + 6f, e.y), 3.5f, StrokeCap.Round)
                } else {
                    drawCircle(Color.White, r * 0.18f, e)
                    drawCircle(Color(0xFF3E2723), r * 0.1f, Offset(e.x + px, e.y + py))
                    drawCircle(Color.White, r * 0.035f, Offset(e.x + px - 2f, e.y + py - 2f))
                }
                drawCircle(Color(0x66FF5252), r * 0.15f, Offset(c.x + s * r * 0.62f, c.y + r * 0.2f))
            }
            val open = 0.35f * excite + 0.1f * (0.5f + 0.5f * sin(t * 2.2f))
            val mouth = Path().apply {
                moveTo(c.x - r * 0.3f, c.y + r * 0.2f)
                quadraticTo(c.x, c.y + r * (0.5f + open), c.x + r * 0.3f, c.y + r * 0.2f)
                if (open > 0.3f) close()
            }
            if (open > 0.3f) drawPath(mouth, Color(0xFF8D2B1E))
            drawPath(mouth, Color(0xFF3E2723), style = Stroke(3f, cap = StrokeCap.Round))
        }
    }
}

/** Kitten buddy: bobbing, tail wag, ear twitch, blinking, eyes follow the finger, paw wave + jump on cheer. */
@Composable
fun PeekingKittenMascot(state: MascotState, modifier: Modifier = Modifier, sizeDp: Dp = 104.dp) {
    val clock = rememberClock()
    val jump = remember { Animatable(0f) }
    var blink by remember { mutableFloatStateOf(0f) }
    var earTwitch by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(1500, 3800))
            blink = 1f; delay(110); blink = 0f
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(3000, 7000))
            earTwitch = 1f; delay(180); earTwitch = 0f
        }
    }
    LaunchedEffect(state.cheerTick) {
        if (state.cheerTick > 0f) {
            jump.snapTo(1f)
            jump.animateTo(0f, spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessLow))
        }
    }
    Canvas(
        modifier
            .size(sizeDp)
            .graphicsLayer { translationY = -jump.value * 30f }
    ) {
        val t = clock()
        val bob = sin(t * 2.4f) * 3.5f
        val w = size.width
        val head = Offset(w * 0.5f, w * 0.58f + bob)
        val hr = w * 0.32f
        val body = Color(0xFFFFB74D)
        val line = Color(0xFFE65100)

        // tail wag
        val wag = sin(t * (3f + 5f * state.painting)) * 0.35f
        rotate(wag * 57f, Offset(w * 0.84f, w * 0.86f)) {
            val tail = Path().apply {
                moveTo(w * 0.8f, w * 0.88f)
                cubicTo(w * 1.02f, w * 0.88f, w * 1.04f, w * 0.52f, w * 0.9f, w * 0.5f)
            }
            drawPath(tail, line, style = Stroke(w * 0.11f, cap = StrokeCap.Round))
            drawPath(tail, body, style = Stroke(w * 0.075f, cap = StrokeCap.Round))
        }
        // ears
        val twitch = earTwitch * 7f
        for (s in intArrayOf(-1, 1)) {
            val ear = Path().apply {
                moveTo(head.x + s * hr * 0.72f, head.y - hr * 0.55f)
                lineTo(head.x + s * hr * 0.95f, head.y - hr * 1.5f - (if (s < 0) twitch else 0f))
                lineTo(head.x + s * hr * 0.18f, head.y - hr * 0.9f)
                close()
            }
            drawPath(ear, body); drawPath(ear, line, style = Stroke(2.5f))
            val inner = Path().apply {
                moveTo(head.x + s * hr * 0.66f, head.y - hr * 0.7f)
                lineTo(head.x + s * hr * 0.85f, head.y - hr * 1.28f - (if (s < 0) twitch else 0f))
                lineTo(head.x + s * hr * 0.32f, head.y - hr * 0.92f)
                close()
            }
            drawPath(inner, Color(0xFFFF8A80))
        }
        drawCircle(body, hr, head)
        drawCircle(line, hr, head, style = Stroke(3f))
        // forehead stripes
        for (i in -1..1) drawLine(line, Offset(head.x + i * hr * 0.18f, head.y - hr * 0.95f), Offset(head.x + i * hr * 0.18f, head.y - hr * 0.62f), 3f, StrokeCap.Round)
        // eyes
        val px = state.lookX * hr * 0.1f
        val py = state.lookY * hr * 0.08f
        for (s in intArrayOf(-1, 1)) {
            val e = Offset(head.x + s * hr * 0.4f, head.y - hr * 0.08f)
            if (blink > 0.5f) {
                drawLine(Color(0xFF3E2723), Offset(e.x - 7f, e.y), Offset(e.x + 7f, e.y), 3.5f, StrokeCap.Round)
            } else {
                drawOval(Color.White, Offset(e.x - hr * 0.16f, e.y - hr * 0.2f), Size(hr * 0.32f, hr * 0.4f))
                drawCircle(Color(0xFF2E7D32), hr * 0.11f, Offset(e.x + px, e.y + py))
                drawCircle(Color(0xFF212121), hr * 0.06f, Offset(e.x + px, e.y + py))
                drawCircle(Color.White, hr * 0.03f, Offset(e.x + px - 1.5f, e.y + py - 2f))
            }
        }
        drawCircle(Color(0xFFFF4081), hr * 0.07f, Offset(head.x, head.y + hr * 0.2f))
        val m = Path().apply {
            moveTo(head.x - hr * 0.22f, head.y + hr * 0.3f)
            quadraticTo(head.x - hr * 0.1f, head.y + hr * 0.46f, head.x, head.y + hr * 0.3f)
            quadraticTo(head.x + hr * 0.1f, head.y + hr * 0.46f, head.x + hr * 0.22f, head.y + hr * 0.3f)
        }
        drawPath(m, Color(0xFF3E2723), style = Stroke(2.5f, cap = StrokeCap.Round))
        for (s in intArrayOf(-1, 1)) for (k in -1..1) {
            drawLine(Color(0xAA5D4037), Offset(head.x + s * hr * 0.5f, head.y + hr * 0.28f + k * 5f), Offset(head.x + s * hr * 1.05f, head.y + hr * 0.2f + k * 11f), 2f, StrokeCap.Round)
        }
        // paws, left one waves while the child paints
        val wave = if (state.painting > 0.5f || jump.value > 0.1f) sin(t * 14f) * 12f else 0f
        drawOval(Color(0xFFFFE0B2), Offset(head.x - hr * 0.95f, head.y + hr * 0.78f - wave), Size(hr * 0.7f, hr * 0.5f))
        drawOval(Color(0xFFFFE0B2), Offset(head.x + hr * 0.25f, head.y + hr * 0.78f), Size(hr * 0.7f, hr * 0.5f))
        drawOval(line, Offset(head.x - hr * 0.95f, head.y + hr * 0.78f - wave), Size(hr * 0.7f, hr * 0.5f), style = Stroke(2f))
        drawOval(line, Offset(head.x + hr * 0.25f, head.y + hr * 0.78f), Size(hr * 0.7f, hr * 0.5f), style = Stroke(2f))
    }
}

/** Tiny decorative critters that bob on the map (staggered by [phase]). Filled stars are drawn as
 *  glossy 3D gold medals — a drop shadow, a bright-to-deep gradient and a specular highlight. */
@Composable
fun BobbingStar(modifier: Modifier = Modifier, phase: Float = 0f, filled: Boolean, sizeDp: Dp = 26.dp, outline: Color? = null) {
    val clock = rememberClock()
    Canvas(modifier.size(sizeDp)) {
        val t = clock()
        val s = if (filled) 1f + 0.12f * sin(t * 3f + phase) else 1f
        val r = size.width / 2f * s
        val c = Offset(size.width / 2f, size.height / 2f)
        fun star(radius: Float, cx: Float, cy: Float): Path {
            val p = Path()
            for (i in 0 until 10) {
                val rad = if (i % 2 == 0) radius else radius * 0.46f
                val a = (-90f + i * 36f) * PI.toFloat() / 180f
                if (i == 0) p.moveTo(cx + rad * cos(a), cy + rad * sin(a)) else p.lineTo(cx + rad * cos(a), cy + rad * sin(a))
            }
            p.close(); return p
        }
        val body = star(r, c.x, c.y)
        if (filled) {
            // Raised look without any offset: a concentric amber rim, a vertical gold gradient, and
            // a soft sheen clipped to a centred inner star (brightest at the top, fading down).
            drawPath(star(r * 1.05f, c.x, c.y), Color(0xFFE65100))
            drawPath(
                body,
                Brush.verticalGradient(
                    listOf(Color(0xFFFFF59D), Color(0xFFFFD54F), Color(0xFFFFB300), Color(0xFFFF8F00)),
                    startY = c.y - r, endY = c.y + r
                )
            )
            clipPath(star(r * 0.72f, c.x, c.y)) {
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.6f),
                        0.65f to Color.White.copy(alpha = 0f),
                        startY = c.y - r * 0.72f, endY = c.y + r * 0.72f
                    )
                )
            }
            // Optional dark border so the gold star stays visible on a light (e.g. yellow) background.
            outline?.let { drawPath(star(r * 1.05f, c.x, c.y), it, style = Stroke(size.width * 0.035f, join = StrokeJoin.Round)) }
        } else {
            drawPath(body, Color(0x40FFFFFF))
            drawPath(body, Color(0x88FFFFFF), style = Stroke(size.width * 0.08f))
        }
    }
}

internal fun DrawScope.unused() = Unit
