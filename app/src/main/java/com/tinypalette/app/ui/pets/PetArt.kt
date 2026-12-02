package com.tinypalette.app.ui.pets

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import com.tinypalette.app.data.pets.PetType
import com.tinypalette.app.ui.fx.rememberClock
import kotlin.math.abs
import kotlin.math.sin

private val INK = Color(0xFF3E2723)
private val WHITE = Color.White
private val SILHOUETTE = Color(0xFF90A4AE)

/**
 * Pets are drawn in code (SPEC P-6). [alive] makes them bounce, blink and flap; [silhouette] shows
 * the not-yet-earned grey shape; [hop] is a 0..1 jump impulse used when the child taps the buddy.
 */
@Composable
fun PetArt(pet: PetType, modifier: Modifier = Modifier, alive: Boolean = true, silhouette: Boolean = false, hop: Float = 0f) {
    val clock = rememberClock()
    Canvas(modifier) {
        val t = if (alive && !silhouette) clock() else 0f
        val bounce = if (alive && !silhouette) abs(sin(t * 3.2f)) * size.height * 0.035f + hop * size.height * 0.16f else 0f
        val blink = alive && !silhouette && (t % 3.4f) > 3.25f
        val unit = size.minDimension
        translate(0f, -bounce) {
            when (pet) {
                PetType.DOG -> dog(unit, t, blink, silhouette)
                PetType.BIRD -> bird(unit, t, blink, silhouette)
                PetType.BUNNY -> bunny(unit, t, blink, silhouette)
                PetType.FISH -> fish(unit, t, blink, silhouette)
                PetType.CAT -> cat(unit, t, blink, silhouette)
                PetType.ALIEN -> alien(unit, t, blink, silhouette)
            }
        }
    }
}

private fun c(color: Color, sil: Boolean) = if (sil) SILHOUETTE else color

private fun DrawScope.eye(x: Float, y: Float, r: Float, blink: Boolean, sil: Boolean) {
    if (sil) return
    if (blink) {
        drawLine(INK, Offset(x - r, y), Offset(x + r, y), r * 0.5f)
    } else {
        drawCircle(WHITE, r, Offset(x, y))
        drawCircle(INK, r * 0.62f, Offset(x + r * 0.1f, y + r * 0.05f))
        drawCircle(WHITE, r * 0.2f, Offset(x + r * 0.25f, y - r * 0.2f))
    }
}

private fun DrawScope.smile(cx: Float, cy: Float, w: Float, sil: Boolean) {
    if (sil) return
    val p = Path().apply { moveTo(cx - w, cy); quadraticTo(cx, cy + w * 0.9f, cx + w, cy) }
    drawPath(p, INK, style = Stroke(w * 0.22f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
}

private fun DrawScope.blush(x: Float, y: Float, r: Float, sil: Boolean) {
    if (!sil) drawCircle(Color(0x66FF8A80), r, Offset(x, y))
}

private fun DrawScope.dog(u: Float, t: Float, blink: Boolean, sil: Boolean) {
    val cx = size.width / 2; val cy = size.height / 2
    val fur = c(Color(0xFFC68E5A), sil); val dark = c(Color(0xFF8D5524), sil)
    val wag = sin(t * 9f) * u * 0.05f
    drawOval(dark, Offset(cx + u * 0.18f + wag, cy + u * 0.14f), Size(u * 0.26f, u * 0.1f)) // tail
    drawOval(fur, Offset(cx - u * 0.27f, cy - u * 0.02f), Size(u * 0.54f, u * 0.4f)) // body
    drawOval(dark, Offset(cx - u * 0.2f, cy + u * 0.3f), Size(u * 0.14f, u * 0.1f)) // paws
    drawOval(dark, Offset(cx + u * 0.06f, cy + u * 0.3f), Size(u * 0.14f, u * 0.1f))
    drawOval(dark, Offset(cx - u * 0.34f, cy - u * 0.34f), Size(u * 0.2f, u * 0.38f)) // ears
    drawOval(dark, Offset(cx + u * 0.14f, cy - u * 0.34f), Size(u * 0.2f, u * 0.38f))
    drawCircle(fur, u * 0.25f, Offset(cx, cy - u * 0.14f)) // head
    drawOval(c(Color(0xFFFFE0B2), sil), Offset(cx - u * 0.12f, cy - u * 0.12f), Size(u * 0.24f, u * 0.17f)) // muzzle
    if (!sil) drawCircle(INK, u * 0.04f, Offset(cx, cy - u * 0.08f))
    eye(cx - u * 0.1f, cy - u * 0.2f, u * 0.045f, blink, sil); eye(cx + u * 0.1f, cy - u * 0.2f, u * 0.045f, blink, sil)
    smile(cx, cy - u * 0.03f, u * 0.06f, sil)
    if (!sil) drawOval(Color(0xFFFF8A80), Offset(cx - u * 0.04f, cy + u * 0.0f), Size(u * 0.08f, u * 0.07f + sin(t * 8f).coerceAtLeast(0f) * u * 0.03f))
}

private fun DrawScope.bird(u: Float, t: Float, blink: Boolean, sil: Boolean) {
    val cx = size.width / 2; val cy = size.height / 2
    val flap = sin(t * 11f) * u * 0.07f
    val body = c(Color(0xFF4FC3F7), sil)
    drawPath(Path().apply { moveTo(cx - u * 0.2f, cy + u * 0.1f); lineTo(cx - u * 0.42f, cy + u * 0.26f); lineTo(cx - u * 0.18f, cy + u * 0.22f); close() }, c(Color(0xFF0288D1), sil))
    drawOval(body, Offset(cx - u * 0.28f, cy - u * 0.24f), Size(u * 0.56f, u * 0.52f))
    drawOval(c(Color(0xFFE1F5FE), sil), Offset(cx - u * 0.14f, cy - u * 0.02f), Size(u * 0.3f, u * 0.26f))
    drawOval(c(Color(0xFF0288D1), sil), Offset(cx - u * 0.12f, cy - u * 0.08f - flap), Size(u * 0.28f, u * 0.2f)) // wing
    drawPath(Path().apply { moveTo(cx + u * 0.24f, cy - u * 0.1f); lineTo(cx + u * 0.4f, cy - u * 0.03f); lineTo(cx + u * 0.24f, cy + u * 0.02f); close() }, c(Color(0xFFFFB300), sil))
    eye(cx + u * 0.12f, cy - u * 0.12f, u * 0.045f, blink, sil)
    blush(cx + u * 0.04f, cy - u * 0.04f, u * 0.04f, sil)
    drawLine(c(Color(0xFFFFB300), sil), Offset(cx - u * 0.05f, cy + u * 0.27f), Offset(cx - u * 0.05f, cy + u * 0.36f), u * 0.025f)
    drawLine(c(Color(0xFFFFB300), sil), Offset(cx + u * 0.07f, cy + u * 0.27f), Offset(cx + u * 0.07f, cy + u * 0.36f), u * 0.025f)
}

private fun DrawScope.bunny(u: Float, t: Float, blink: Boolean, sil: Boolean) {
    val cx = size.width / 2; val cy = size.height / 2
    val fur = c(Color(0xFFF5F5F5), sil); val pink = c(Color(0xFFF8BBD0), sil)
    val twitch = sin(t * 5f) * u * 0.02f
    drawOval(fur, Offset(cx - u * 0.12f + twitch, cy - u * 0.5f), Size(u * 0.11f, u * 0.4f)) // ears
    drawOval(fur, Offset(cx + u * 0.02f - twitch, cy - u * 0.5f), Size(u * 0.11f, u * 0.4f))
    drawOval(pink, Offset(cx - u * 0.1f + twitch, cy - u * 0.44f), Size(u * 0.07f, u * 0.28f))
    drawOval(pink, Offset(cx + u * 0.04f - twitch, cy - u * 0.44f), Size(u * 0.07f, u * 0.28f))
    drawOval(fur, Offset(cx - u * 0.26f, cy - u * 0.02f), Size(u * 0.52f, u * 0.42f)) // body
    drawCircle(fur, u * 0.04f, Offset(cx + u * 0.27f, cy + u * 0.25f)) // tail puff
    drawCircle(fur, u * 0.22f, Offset(cx, cy - u * 0.1f)) // head
    eye(cx - u * 0.09f, cy - u * 0.14f, u * 0.04f, blink, sil); eye(cx + u * 0.09f, cy - u * 0.14f, u * 0.04f, blink, sil)
    if (!sil) drawCircle(Color(0xFFF06292), u * 0.03f, Offset(cx, cy - u * 0.06f))
    smile(cx, cy - u * 0.03f, u * 0.05f, sil)
    blush(cx - u * 0.15f, cy - u * 0.06f, u * 0.04f, sil); blush(cx + u * 0.15f, cy - u * 0.06f, u * 0.04f, sil)
    drawOval(fur, Offset(cx - u * 0.2f, cy + u * 0.32f), Size(u * 0.15f, u * 0.09f))
    drawOval(fur, Offset(cx + u * 0.05f, cy + u * 0.32f), Size(u * 0.15f, u * 0.09f))
}

private fun DrawScope.fish(u: Float, t: Float, blink: Boolean, sil: Boolean) {
    val cx = size.width / 2; val cy = size.height / 2
    val swim = sin(t * 4f) * u * 0.03f
    val body = c(Color(0xFFFF9800), sil); val fin = c(Color(0xFFE65100), sil)
    val tailWag = sin(t * 8f) * u * 0.05f
    drawPath(Path().apply { moveTo(cx - u * 0.18f + swim, cy); lineTo(cx - u * 0.42f + swim, cy - u * 0.17f + tailWag); lineTo(cx - u * 0.42f + swim, cy + u * 0.17f + tailWag); close() }, fin)
    drawPath(Path().apply { moveTo(cx - u * 0.05f + swim, cy - u * 0.2f); lineTo(cx + u * 0.08f + swim, cy - u * 0.34f); lineTo(cx + u * 0.15f + swim, cy - u * 0.18f); close() }, fin)
    drawOval(body, Offset(cx - u * 0.3f + swim, cy - u * 0.22f), Size(u * 0.68f, u * 0.44f))
    drawOval(c(Color(0xFFFFE0B2), sil), Offset(cx - u * 0.12f + swim, cy - u * 0.02f), Size(u * 0.4f, u * 0.16f))
    if (!sil) for (i in 0..2) drawLine(Color(0xFFFFFFFF), Offset(cx - u * 0.12f + i * u * 0.08f + swim, cy - u * 0.18f), Offset(cx - u * 0.12f + i * u * 0.08f + swim, cy + u * 0.16f), u * 0.025f)
    eye(cx + u * 0.24f + swim, cy - u * 0.06f, u * 0.05f, blink, sil)
    smile(cx + u * 0.3f + swim, cy + u * 0.07f, u * 0.035f, sil)
    if (!sil) for (i in 0..2) {
        val rise = ((t * 0.6f + i * 0.33f) % 1f)
        drawCircle(Color(0x88B3E5FC), u * (0.025f + i * 0.01f), Offset(cx + u * 0.36f + i * u * 0.04f, cy - u * 0.12f - rise * u * 0.32f))
    }
}

private fun DrawScope.cat(u: Float, t: Float, blink: Boolean, sil: Boolean) {
    val cx = size.width / 2; val cy = size.height / 2
    val fur = c(Color(0xFFFFA726), sil); val stripe = c(Color(0xFFEF6C00), sil)
    val sway = sin(t * 2.6f) * u * 0.06f
    drawPath(Path().apply { moveTo(cx + u * 0.2f, cy + u * 0.28f); quadraticTo(cx + u * 0.5f + sway, cy + u * 0.18f, cx + u * 0.38f + sway, cy - u * 0.12f) }, fur, style = Stroke(u * 0.09f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    drawOval(fur, Offset(cx - u * 0.26f, cy - u * 0.02f), Size(u * 0.52f, u * 0.4f))
    drawOval(c(Color(0xFFFFE0B2), sil), Offset(cx - u * 0.12f, cy + u * 0.08f), Size(u * 0.24f, u * 0.26f))
    drawPath(Path().apply { moveTo(cx - u * 0.24f, cy - u * 0.2f); lineTo(cx - u * 0.2f, cy - u * 0.46f); lineTo(cx - u * 0.04f, cy - u * 0.3f); close() }, fur)
    drawPath(Path().apply { moveTo(cx + u * 0.24f, cy - u * 0.2f); lineTo(cx + u * 0.2f, cy - u * 0.46f); lineTo(cx + u * 0.04f, cy - u * 0.3f); close() }, fur)
    drawCircle(fur, u * 0.25f, Offset(cx, cy - u * 0.14f))
    if (!sil) for (i in -1..1) drawLine(stripe, Offset(cx + i * u * 0.07f, cy - u * 0.38f), Offset(cx + i * u * 0.07f, cy - u * 0.3f), u * 0.025f)
    eye(cx - u * 0.1f, cy - u * 0.17f, u * 0.05f, blink, sil); eye(cx + u * 0.1f, cy - u * 0.17f, u * 0.05f, blink, sil)
    if (!sil) drawCircle(Color(0xFFF06292), u * 0.025f, Offset(cx, cy - u * 0.09f))
    smile(cx, cy - u * 0.07f, u * 0.05f, sil)
    if (!sil) for (s in listOf(-1f, 1f)) {
        drawLine(INK, Offset(cx + s * u * 0.09f, cy - u * 0.08f), Offset(cx + s * u * 0.3f, cy - u * 0.12f), u * 0.012f)
        drawLine(INK, Offset(cx + s * u * 0.09f, cy - u * 0.06f), Offset(cx + s * u * 0.3f, cy - u * 0.04f), u * 0.012f)
    }
    blush(cx - u * 0.16f, cy - u * 0.08f, u * 0.04f, sil); blush(cx + u * 0.16f, cy - u * 0.08f, u * 0.04f, sil)
}

private fun DrawScope.alien(u: Float, t: Float, blink: Boolean, sil: Boolean) {
    val cx = size.width / 2; val cy = size.height / 2
    val skin = c(Color(0xFF9CCC65), sil); val dark = c(Color(0xFF558B2F), sil)
    val wob = sin(t * 3f) * u * 0.03f
    drawLine(dark, Offset(cx - u * 0.1f, cy - u * 0.32f), Offset(cx - u * 0.18f + wob, cy - u * 0.5f), u * 0.025f)
    drawLine(dark, Offset(cx + u * 0.1f, cy - u * 0.32f), Offset(cx + u * 0.18f - wob, cy - u * 0.5f), u * 0.025f)
    drawCircle(c(Color(0xFFFFEE58), sil), u * 0.035f, Offset(cx - u * 0.18f + wob, cy - u * 0.5f))
    drawCircle(c(Color(0xFFFFEE58), sil), u * 0.035f, Offset(cx + u * 0.18f - wob, cy - u * 0.5f))
    drawOval(skin, Offset(cx - u * 0.2f, cy + u * 0.02f), Size(u * 0.4f, u * 0.36f))
    drawOval(skin, Offset(cx - u * 0.3f, cy - u * 0.34f), Size(u * 0.6f, u * 0.5f))
    if (!sil) {
        drawOval(Color(0xFF1B5E20), Offset(cx - u * 0.2f, cy - u * 0.24f), Size(u * 0.16f, u * 0.2f))
        drawOval(Color(0xFF1B5E20), Offset(cx + u * 0.04f, cy - u * 0.24f), Size(u * 0.16f, u * 0.2f))
        val lid = if (blink) u * 0.1f else 0f
        drawCircle(WHITE, u * 0.03f, Offset(cx - u * 0.12f, cy - u * 0.18f + lid * 0.4f))
        drawCircle(WHITE, u * 0.03f, Offset(cx + u * 0.12f, cy - u * 0.18f + lid * 0.4f))
    }
    smile(cx, cy - u * 0.01f, u * 0.06f, sil)
    drawOval(dark, Offset(cx - u * 0.15f, cy + u * 0.34f), Size(u * 0.12f, u * 0.07f))
    drawOval(dark, Offset(cx + u * 0.03f, cy + u * 0.34f), Size(u * 0.12f, u * 0.07f))
}
