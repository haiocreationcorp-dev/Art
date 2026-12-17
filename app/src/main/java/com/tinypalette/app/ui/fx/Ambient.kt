package com.tinypalette.app.ui.fx

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import com.tinypalette.app.core.theme.WorldType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Looping clock in seconds, advanced on the frame clock. Read it only inside draw lambdas. */
@Composable
fun rememberClock(): () -> Float {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { t = (it - start) / 1_000_000_000f }
    }
    return { t }
}

/** Living world backdrop: sky gradient + per-world animated scenery (at most 24 moving items). */
@Composable
fun AmbientScene(world: WorldType, modifier: Modifier = Modifier) {
    val clock = rememberClock()
    val path = remember { Path() }
    Canvas(modifier.fillMaxSize().graphicsLayer()) {
        val t = clock()
        drawRect(Brush.verticalGradient(world.sky))
        when (world) {
            WorldType.SAFARI    -> { sun(t); clouds(t, 4, path); hills(t, 0xFF7CB342, 0xFF558B2F); grass(t, path); birds(t, 3, path) }
            WorldType.SKY       -> { clouds(t, 6, path); birds(t, 6, path); balloons(t) }
            WorldType.OCEAN     -> { clouds(t, 3, path); hills(t, 0xFF006064, 0xFF004D40); fireflies(t, 10) }
            WorldType.CRITTERS  -> { stars(t, 18); fireflies(t, 16); hills(t, 0xFF1B5E20, 0xFF0D3B12) }
            WorldType.GARDEN    -> { clouds(t, 3, path); hills(t, 0xFFA5D6A7, 0xFF81C784); petals(t, 16, path) }
            WorldType.FRUITY    -> { sun(t); clouds(t, 3, path); hills(t, 0xFF8BC34A, 0xFF558B2F); petals(t, 10, path) }
            WorldType.KITCHEN   -> { sun(t); clouds(t, 4, path); hills(t, 0xFFFFCC80, 0xFFFFA726) }
            WorldType.NATURE    -> { clouds(t, 5, path); hills(t, 0xFF33691E, 0xFF1B5E20); birds(t, 4, path) }
            WorldType.CHIBI     -> floaters(t, 18, path)
            WorldType.FANTASY   -> { stars(t, 14); floaters(t, 10, path); petals(t, 8, path) }
            WorldType.DINO      -> { sun(t); clouds(t, 3, path); hills(t, 0xFF827717, 0xFF558B2F) }
            WorldType.COSMIC    -> { stars(t, 24); shootingStar(t); planetGlow(t) }
            WorldType.WHEELS    -> { clouds(t, 4, path); hills(t, 0xFF90A4AE, 0xFF607D8B) }
            WorldType.HEROES    -> { sun(t); clouds(t, 5, path); hills(t, 0xFF42A5F5, 0xFF1976D2) }
            WorldType.WORLD_TRIP-> { clouds(t, 4, path); birds(t, 5, path); hills(t, 0xFF26A69A, 0xFF004D40) }
            WorldType.FESTIVAL  -> { stars(t, 20); floaters(t, 14, path); petals(t, 12, path) }
            WorldType.SPORTS    -> { sun(t); clouds(t, 3, path); hills(t, 0xFF4CAF50, 0xFF2E7D32) }
            WorldType.TOYS      -> { clouds(t, 4, path); balloons(t); floaters(t, 8, path) }
            WorldType.PATTERN   -> { stars(t, 16); floaters(t, 12, path) }
            WorldType.FUTURE    -> { stars(t, 24); shootingStar(t); fireflies(t, 10) }
        }
    }
}

private fun rnd(i: Int, salt: Int): Float {
    val v = (i * 7919 + salt * 104729 + 13) % 1000
    return (if (v < 0) v + 1000 else v) / 1000f
}

private fun DrawScope.sun(t: Float) {
    val c = Offset(size.width * 0.86f, size.height * 0.16f)
    val pulse = 1f + 0.06f * sin(t * 2f)
    drawCircle(Color(0x33FFF59D), 120f * pulse, c)
    drawCircle(Color(0x55FFF176), 80f * pulse, c)
    drawCircle(Color(0xFFFFF176), 46f, c)
}

private fun DrawScope.clouds(t: Float, n: Int, path: Path) {
    for (i in 0 until n) {
        val speed = 14f + rnd(i, 1) * 22f
        val span = size.width + 360f
        val x = ((rnd(i, 2) * span + t * speed) % span) - 180f
        val y = size.height * (0.06f + rnd(i, 3) * 0.34f) + sin(t * 0.6f + i) * 6f
        val s = 0.8f + rnd(i, 4) * 0.9f
        // Opaque so overlapping puffs have no seams; rounded base instead of a hard rectangle.
        val c = Color(0xFFF4FBFF)
        drawCircle(c, 30f * s, Offset(x, y))
        drawCircle(c, 40f * s, Offset(x + 36f * s, y - 14f * s))
        drawCircle(c, 32f * s, Offset(x + 76f * s, y))
        drawRoundRect(
            c, Offset(x - 22f * s, y - 2f * s),
            androidx.compose.ui.geometry.Size(122f * s, 30f * s),
            androidx.compose.ui.geometry.CornerRadius(15f * s)
        )
    }
}

private fun DrawScope.birds(t: Float, n: Int, path: Path) {
    for (i in 0 until n) {
        val span = size.width + 200f
        val x = ((rnd(i, 5) * span + t * (40f + rnd(i, 6) * 40f)) % span) - 100f
        val y = size.height * (0.1f + rnd(i, 7) * 0.4f) + sin(t * 1.4f + i * 2f) * 14f
        val flap = sin(t * 9f + i * 1.7f)
        val s = 15f + rnd(i, 8) * 9f
        path.rewind()
        path.moveTo(x - s, y - flap * s * 0.35f)
        path.quadraticTo(x - s * 0.45f, y - s * (0.5f + 0.5f * flap), x, y)
        path.quadraticTo(x + s * 0.45f, y - s * (0.5f + 0.5f * flap), x + s, y - flap * s * 0.35f)
        drawPath(path, Color(0xCC37474F), style = Stroke(3.5f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.balloons(t: Float) {
    val cols = intArrayOf(0xFFEF5350.toInt(), 0xFFFFCA28.toInt(), 0xFF66BB6A.toInt(), 0xFFAB47BC.toInt())
    for (i in 0 until 4) {
        val x = size.width * (0.1f + i * 0.26f) + sin(t * 0.7f + i) * 18f
        val y = size.height - ((t * (22f + i * 7f) + i * 200f) % (size.height + 200f)) + 40f
        drawLine(Color(0x99FFFFFF), Offset(x, y + 34f), Offset(x + sin(t + i) * 6f, y + 80f), 2f)
        drawOval(Color(cols[i]), Offset(x - 22f, y - 30f), androidx.compose.ui.geometry.Size(44f, 64f))
        drawCircle(Color(0x66FFFFFF), 7f, Offset(x - 9f, y - 14f))
    }
}

private fun DrawScope.hills(t: Float, far: Long, near: Long) {
    drawCircle(Color(far), size.width * 0.55f, Offset(size.width * 0.15f, size.height + size.width * 0.38f))
    drawCircle(Color(near), size.width * 0.6f, Offset(size.width * 0.85f, size.height + size.width * 0.44f))
}

private fun DrawScope.grass(t: Float, path: Path) {
    var x = 0f
    var i = 0
    while (x < size.width) {
        val sway = sin(t * 1.8f + i * 0.7f) * 9f
        path.rewind()
        path.moveTo(x, size.height)
        path.quadraticTo(x + 4f + sway * 0.5f, size.height - 22f, x + 6f + sway, size.height - 40f - rnd(i, 9) * 16f)
        drawPath(path, Color(0xFF33691E), style = Stroke(4f, cap = StrokeCap.Round))
        x += 18f; i++
    }
}

private fun DrawScope.petals(t: Float, n: Int, path: Path) {
    for (i in 0 until n) {
        val span = size.height + 80f
        val y = ((rnd(i, 10) * span + t * (28f + rnd(i, 11) * 32f)) % span) - 40f
        val x = size.width * rnd(i, 12) + sin(t * 1.2f + i) * 40f
        val c = if (i % 3 == 0) Color(0xCCF48FB1) else if (i % 3 == 1) Color(0xCCFFFFFF) else Color(0xCCF8BBD0)
        rotate(t * 80f + i * 40f, Offset(x, y)) {
            drawOval(c, Offset(x - 9f, y - 5f), androidx.compose.ui.geometry.Size(18f, 10f))
        }
    }
}

private fun DrawScope.fireflies(t: Float, n: Int) {
    for (i in 0 until n) {
        val x = size.width * rnd(i, 13) + sin(t * (0.4f + rnd(i, 14) * 0.5f) + i) * 60f
        val y = size.height * (0.2f + rnd(i, 15) * 0.7f) + cos(t * (0.5f + rnd(i, 16) * 0.5f) + i) * 40f
        val glow = (0.5f + 0.5f * sin(t * 2.6f + i * 1.9f)).coerceIn(0f, 1f)
        drawCircle(Color(0xFFFFF59D).copy(alpha = 0.22f * glow), 22f, Offset(x, y))
        drawCircle(Color(0xFFFFF59D).copy(alpha = 0.45f + 0.5f * glow), 5f, Offset(x, y))
    }
}

private fun DrawScope.stars(t: Float, n: Int) {
    for (i in 0 until n) {
        val x = size.width * rnd(i, 17)
        val y = size.height * rnd(i, 18)
        val a = (0.35f + 0.65f * (0.5f + 0.5f * sin(t * (1.4f + rnd(i, 19) * 2f) + i))).coerceIn(0f, 1f)
        val r = 2f + rnd(i, 20) * 3.5f
        drawCircle(Color.White.copy(alpha = a), r, Offset(x, y))
        if (i % 4 == 0) {
            drawLine(Color.White.copy(alpha = a * 0.7f), Offset(x - r * 3f, y), Offset(x + r * 3f, y), 1.5f)
            drawLine(Color.White.copy(alpha = a * 0.7f), Offset(x, y - r * 3f), Offset(x, y + r * 3f), 1.5f)
        }
    }
}

private fun DrawScope.shootingStar(t: Float) {
    val period = 6.5f
    val p = (t % period) / 1.2f
    if (p in 0f..1f) {
        val x = size.width * (0.15f + 0.8f * p)
        val y = size.height * (0.05f + 0.35f * p)
        drawLine(Brush.linearGradient(listOf(Color.Transparent, Color.White), Offset(x - 150f, y - 60f), Offset(x, y)), Offset(x - 150f, y - 60f), Offset(x, y), 4f, StrokeCap.Round)
        drawCircle(Color.White, 5f, Offset(x, y))
    }
}

private fun DrawScope.planetGlow(t: Float) {
    val c = Offset(size.width * 0.9f, size.height * 0.85f)
    drawCircle(Color(0x33B39DDB), 150f + sin(t) * 6f, c)
    drawCircle(Color(0x55673AB7), 96f, c)
}

private fun DrawScope.floaters(t: Float, n: Int, path: Path) {
    val cols = intArrayOf(0xAAFFFFFF.toInt(), 0xAAF48FB1.toInt(), 0xAAFFF176.toInt(), 0xAAB39DDB.toInt())
    for (i in 0 until n) {
        val span = size.height + 100f
        val y = size.height - ((rnd(i, 21) * span + t * (24f + rnd(i, 22) * 34f)) % span) + 30f
        val x = size.width * rnd(i, 23) + sin(t * 1.1f + i) * 26f
        val s = 12f + rnd(i, 24) * 14f
        val c = Color(cols[i % cols.size])
        if (i % 2 == 0) {
            path.rewind()
            val k = s / 70f
            path.moveTo(x, y + 60 * k)
            path.cubicTo(x - 100 * k, y - 10 * k, x - 55 * k, y - 75 * k, x, y - 26 * k)
            path.cubicTo(x + 55 * k, y - 75 * k, x + 100 * k, y - 10 * k, x, y + 60 * k)
            drawPath(path, c)
        } else {
            path.rewind()
            for (j in 0 until 10) {
                val r = if (j % 2 == 0) s else s * 0.45f
                val a = (-90f + j * 36f + t * 40f) * PI.toFloat() / 180f
                val px = x + r * cos(a); val py = y + r * sin(a)
                if (j == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path, c)
        }
    }
}

/** Convenience for screens that need only the gradient while a heavy scene is not wanted. */
@Composable
fun SkyOnly(world: WorldType, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) { drawRect(Brush.verticalGradient(world.sky)) }
}
