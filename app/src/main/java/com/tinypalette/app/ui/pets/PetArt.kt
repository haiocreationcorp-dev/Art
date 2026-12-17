package com.tinypalette.app.ui.pets

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import com.tinypalette.app.data.pets.PetType
import com.tinypalette.app.ui.fx.rememberClock
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val INK = Color(0xFF3E2723)
private val WHITE = Color.White
private val SILHOUETTE = Color(0xFF90A4AE)

/**
 * Pets are drawn in code (SPEC P-6) — one simple pet per playable world, each with its own shape.
 * [alive] makes them bounce, blink and flap; [silhouette] shows the not-yet-earned grey shape;
 * [hop] is a 0..1 jump impulse used when the child taps the buddy.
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
                PetType.DOG     -> dog(unit, t, blink, silhouette)
                PetType.BIRD    -> bird(unit, t, blink, silhouette)
                PetType.FISH    -> fish(unit, t, blink, silhouette)
                PetType.FROG    -> frog(unit, t, blink, silhouette)
                PetType.BUNNY   -> bunny(unit, t, blink, silhouette)
                PetType.LAMB    -> lamb(unit, t, blink, silhouette)
                PetType.HAMSTER -> hamster(unit, t, blink, silhouette)
                PetType.CAT     -> cat(unit, t, blink, silhouette)
                PetType.LION    -> lion(unit, t, blink, silhouette)
                PetType.DINO    -> dino(unit, t, blink, silhouette)
                PetType.ALIEN   -> alien(unit, t, blink, silhouette)
                PetType.PIG     -> pig(unit, t, blink, silhouette)
                PetType.SQUIRREL -> squirrel(unit, t, blink, silhouette)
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
    drawPath(p, INK, style = Stroke(w * 0.22f, cap = StrokeCap.Round))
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
    drawPath(Path().apply { moveTo(cx + u * 0.2f, cy + u * 0.28f); quadraticTo(cx + u * 0.5f + sway, cy + u * 0.18f, cx + u * 0.38f + sway, cy - u * 0.12f) }, fur, style = Stroke(u * 0.09f, cap = StrokeCap.Round))
    // hind legs peeking out at the base (drawn before the body so they tuck under)
    drawOval(fur, Offset(cx - u * 0.26f, cy + u * 0.26f), Size(u * 0.22f, u * 0.14f))
    drawOval(fur, Offset(cx + u * 0.04f, cy + u * 0.26f), Size(u * 0.22f, u * 0.14f))
    drawOval(fur, Offset(cx - u * 0.26f, cy - u * 0.02f), Size(u * 0.52f, u * 0.4f))
    drawOval(c(Color(0xFFFFE0B2), sil), Offset(cx - u * 0.12f, cy + u * 0.08f), Size(u * 0.24f, u * 0.26f))
    // front paws (hands) resting at the base
    drawOval(fur, Offset(cx - u * 0.12f, cy + u * 0.28f), Size(u * 0.12f, u * 0.13f))
    drawOval(fur, Offset(cx + u * 0.0f, cy + u * 0.28f), Size(u * 0.12f, u * 0.13f))
    if (!sil) for (px in listOf(cx - u * 0.06f, cx + u * 0.06f)) {
        drawLine(stripe, Offset(px - u * 0.022f, cy + u * 0.39f), Offset(px - u * 0.022f, cy + u * 0.34f), u * 0.012f)
        drawLine(stripe, Offset(px + u * 0.022f, cy + u * 0.39f), Offset(px + u * 0.022f, cy + u * 0.34f), u * 0.012f)
    }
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

private fun DrawScope.frog(u: Float, t: Float, blink: Boolean, sil: Boolean) {
    val cx = size.width / 2; val cy = size.height / 2
    val green = c(Color(0xFF66BB6A), sil); val dark = c(Color(0xFF43A047), sil); val belly = c(Color(0xFFDCEDC8), sil)
    val hop = abs(sin(t * 4f)) * u * 0.02f
    drawOval(dark, Offset(cx - u * 0.36f, cy + u * 0.24f), Size(u * 0.22f, u * 0.11f)) // feet
    drawOval(dark, Offset(cx + u * 0.14f, cy + u * 0.24f), Size(u * 0.22f, u * 0.11f))
    drawOval(green, Offset(cx - u * 0.34f, cy - u * 0.16f), Size(u * 0.68f, u * 0.5f)) // body
    drawOval(belly, Offset(cx - u * 0.19f, cy + u * 0.04f), Size(u * 0.38f, u * 0.24f))
    drawCircle(green, u * 0.15f, Offset(cx - u * 0.15f, cy - u * 0.22f - hop)) // eye bumps
    drawCircle(green, u * 0.15f, Offset(cx + u * 0.15f, cy - u * 0.22f - hop))
    eye(cx - u * 0.15f, cy - u * 0.24f - hop, u * 0.075f, blink, sil)
    eye(cx + u * 0.15f, cy - u * 0.24f - hop, u * 0.075f, blink, sil)
    smile(cx, cy - u * 0.04f, u * 0.17f, sil)
    blush(cx - u * 0.22f, cy + u * 0.02f, u * 0.05f, sil); blush(cx + u * 0.22f, cy + u * 0.02f, u * 0.05f, sil)
}

private fun DrawScope.lamb(u: Float, t: Float, blink: Boolean, sil: Boolean) {
    val cx = size.width / 2; val cy = size.height / 2
    val wool = c(Color(0xFFFFFFFF), sil); val face = c(Color(0xFF9E9E9E), sil); val dark = c(Color(0xFF616161), sil); val ear = c(Color(0xFF757575), sil)
    val bob = sin(t * 3f) * u * 0.015f
    drawOval(dark, Offset(cx - u * 0.16f, cy + u * 0.28f), Size(u * 0.08f, u * 0.14f)) // legs
    drawOval(dark, Offset(cx + u * 0.08f, cy + u * 0.28f), Size(u * 0.08f, u * 0.14f))
    val r = u * 0.16f // fluffy wool body (overlapping puffs)
    drawCircle(wool, r, Offset(cx - u * 0.18f, cy + u * 0.06f))
    drawCircle(wool, r, Offset(cx + u * 0.18f, cy + u * 0.06f))
    drawCircle(wool, r, Offset(cx - u * 0.1f, cy + u * 0.22f))
    drawCircle(wool, r, Offset(cx + u * 0.1f, cy + u * 0.22f))
    drawCircle(wool, u * 0.23f, Offset(cx, cy + u * 0.1f))
    drawCircle(face, u * 0.17f, Offset(cx, cy - u * 0.16f - bob)) // head
    drawOval(ear, Offset(cx - u * 0.27f, cy - u * 0.2f - bob), Size(u * 0.13f, u * 0.08f)) // floppy ears
    drawOval(ear, Offset(cx + u * 0.14f, cy - u * 0.2f - bob), Size(u * 0.13f, u * 0.08f))
    drawCircle(wool, u * 0.07f, Offset(cx - u * 0.08f, cy - u * 0.28f - bob)) // wool fringe
    drawCircle(wool, u * 0.08f, Offset(cx, cy - u * 0.31f - bob))
    drawCircle(wool, u * 0.07f, Offset(cx + u * 0.08f, cy - u * 0.28f - bob))
    eye(cx - u * 0.07f, cy - u * 0.16f - bob, u * 0.04f, blink, sil); eye(cx + u * 0.07f, cy - u * 0.16f - bob, u * 0.04f, blink, sil)
    if (!sil) drawCircle(INK, u * 0.025f, Offset(cx, cy - u * 0.09f - bob))
    smile(cx, cy - u * 0.05f - bob, u * 0.045f, sil)
    blush(cx - u * 0.12f, cy - u * 0.1f - bob, u * 0.04f, sil); blush(cx + u * 0.12f, cy - u * 0.1f - bob, u * 0.04f, sil)
}

private fun DrawScope.hamster(u: Float, t: Float, blink: Boolean, sil: Boolean) {
    val cx = size.width / 2; val cy = size.height / 2
    val fur = c(Color(0xFFFFCC80), sil); val dark = c(Color(0xFFFFB74D), sil); val belly = c(Color(0xFFFFF3E0), sil)
    drawCircle(dark, u * 0.09f, Offset(cx - u * 0.18f, cy - u * 0.28f)) // ears
    drawCircle(dark, u * 0.09f, Offset(cx + u * 0.18f, cy - u * 0.28f))
    drawCircle(fur, u * 0.34f, Offset(cx, cy)) // round body
    drawOval(belly, Offset(cx - u * 0.16f, cy - u * 0.02f), Size(u * 0.32f, u * 0.3f))
    drawCircle(fur, u * 0.12f, Offset(cx - u * 0.24f, cy + u * 0.02f)) // cheeks
    drawCircle(fur, u * 0.12f, Offset(cx + u * 0.24f, cy + u * 0.02f))
    eye(cx - u * 0.1f, cy - u * 0.08f, u * 0.045f, blink, sil); eye(cx + u * 0.1f, cy - u * 0.08f, u * 0.045f, blink, sil)
    if (!sil) drawCircle(INK, u * 0.03f, Offset(cx, cy))
    smile(cx, cy + u * 0.03f, u * 0.05f, sil)
    blush(cx - u * 0.22f, cy + u * 0.05f, u * 0.045f, sil); blush(cx + u * 0.22f, cy + u * 0.05f, u * 0.045f, sil)
    if (!sil) drawOval(Color(0xFFFFEE58), Offset(cx - u * 0.04f, cy + u * 0.13f), Size(u * 0.08f, u * 0.1f)) // seed
    drawOval(fur, Offset(cx - u * 0.1f, cy + u * 0.2f), Size(u * 0.08f, u * 0.06f)) // paws
    drawOval(fur, Offset(cx + u * 0.02f, cy + u * 0.2f), Size(u * 0.08f, u * 0.06f))
}

private fun DrawScope.lion(u: Float, t: Float, blink: Boolean, sil: Boolean) {
    val cx = size.width / 2; val cy = size.height / 2
    val fur = c(Color(0xFFFFB74D), sil); val mane = c(Color(0xFFBF6F1A), sil); val muzzle = c(Color(0xFFFFE0B2), sil)
    val swish = sin(t * 4f) * u * 0.05f
    drawPath(Path().apply { moveTo(cx + u * 0.22f, cy + u * 0.2f); quadraticTo(cx + u * 0.46f + swish, cy + u * 0.1f, cx + u * 0.4f + swish, cy - u * 0.14f) }, mane, style = Stroke(u * 0.045f, cap = StrokeCap.Round)) // tail
    drawCircle(mane, u * 0.06f, Offset(cx + u * 0.4f + swish, cy - u * 0.16f)) // tail tuft
    drawOval(fur, Offset(cx - u * 0.24f, cy - u * 0.02f), Size(u * 0.48f, u * 0.4f)) // body
    drawOval(mane, Offset(cx - u * 0.2f, cy + u * 0.3f), Size(u * 0.14f, u * 0.1f)) // paws
    drawOval(mane, Offset(cx + u * 0.06f, cy + u * 0.3f), Size(u * 0.14f, u * 0.1f))
    for (a in 0..9) { // mane ring
        val ang = a * 36f * (3.14159f / 180f)
        drawCircle(mane, u * 0.1f, Offset(cx + cos(ang) * u * 0.26f, cy - u * 0.14f + sin(ang) * u * 0.26f))
    }
    drawCircle(fur, u * 0.24f, Offset(cx, cy - u * 0.14f)) // head
    drawCircle(fur, u * 0.06f, Offset(cx - u * 0.18f, cy - u * 0.32f)) // ears
    drawCircle(fur, u * 0.06f, Offset(cx + u * 0.18f, cy - u * 0.32f))
    drawOval(muzzle, Offset(cx - u * 0.12f, cy - u * 0.12f), Size(u * 0.24f, u * 0.18f)) // muzzle
    if (!sil) drawCircle(INK, u * 0.04f, Offset(cx, cy - u * 0.1f)) // nose
    eye(cx - u * 0.1f, cy - u * 0.2f, u * 0.045f, blink, sil); eye(cx + u * 0.1f, cy - u * 0.2f, u * 0.045f, blink, sil)
    smile(cx, cy - u * 0.04f, u * 0.06f, sil)
}

private fun DrawScope.dino(u: Float, t: Float, blink: Boolean, sil: Boolean) {
    val cx = size.width / 2; val cy = size.height / 2
    val body = c(Color(0xFFEF5350), sil); val dark = c(Color(0xFFC62828), sil); val belly = c(Color(0xFFFFE0B2), sil); val plate = c(Color(0xFFFFCA28), sil)
    val sway = sin(t * 4f) * u * 0.02f
    // tail curling out to one side at the base (front-facing body)
    drawPath(Path().apply {
        moveTo(cx + u * 0.16f, cy + u * 0.28f)
        quadraticTo(cx + u * 0.46f + sway, cy + u * 0.22f, cx + u * 0.42f + sway, cy + u * 0.02f)
        quadraticTo(cx + u * 0.3f, cy + u * 0.2f, cx + u * 0.16f, cy + u * 0.32f)
        close()
    }, body)
    // feet
    drawOval(dark, Offset(cx - u * 0.2f, cy + u * 0.3f), Size(u * 0.18f, u * 0.1f))
    drawOval(dark, Offset(cx + u * 0.02f, cy + u * 0.3f), Size(u * 0.18f, u * 0.1f))
    // crest spikes along the top centre
    for (i in -1..1) drawPath(Path().apply {
        val sx = cx + i * u * 0.12f
        moveTo(sx - u * 0.055f, cy - u * 0.3f); lineTo(sx, cy - u * 0.45f); lineTo(sx + u * 0.055f, cy - u * 0.3f); close()
    }, plate)
    // body (big egg, facing forward)
    drawOval(body, Offset(cx - u * 0.3f, cy - u * 0.34f), Size(u * 0.6f, u * 0.68f))
    // belly (centred)
    drawOval(belly, Offset(cx - u * 0.17f, cy - u * 0.06f), Size(u * 0.34f, u * 0.36f))
    // tiny arms, one each side
    drawOval(body, Offset(cx - u * 0.36f, cy - u * 0.02f), Size(u * 0.12f, u * 0.09f))
    drawOval(body, Offset(cx + u * 0.24f, cy - u * 0.02f), Size(u * 0.12f, u * 0.09f))
    // eyes (front, symmetric)
    eye(cx - u * 0.11f, cy - u * 0.16f, u * 0.055f, blink, sil); eye(cx + u * 0.11f, cy - u * 0.16f, u * 0.055f, blink, sil)
    if (!sil) { drawCircle(dark, u * 0.016f, Offset(cx - u * 0.04f, cy - u * 0.02f)); drawCircle(dark, u * 0.016f, Offset(cx + u * 0.04f, cy - u * 0.02f)) } // nostrils
    smile(cx, cy + u * 0.03f, u * 0.08f, sil)
    blush(cx - u * 0.19f, cy - u * 0.03f, u * 0.045f, sil); blush(cx + u * 0.19f, cy - u * 0.03f, u * 0.045f, sil)
}

private fun DrawScope.alien(u: Float, t: Float, blink: Boolean, sil: Boolean) {
    val cx = size.width / 2; val cy = size.height / 2
    val skin = c(Color(0xFF9CCC65), sil); val dark = c(Color(0xFF558B2F), sil)
    val wob = sin(t * 3f) * u * 0.03f
    drawLine(dark, Offset(cx - u * 0.1f, cy - u * 0.32f), Offset(cx - u * 0.18f + wob, cy - u * 0.5f), u * 0.025f) // antennae
    drawLine(dark, Offset(cx + u * 0.1f, cy - u * 0.32f), Offset(cx + u * 0.18f - wob, cy - u * 0.5f), u * 0.025f)
    drawCircle(c(Color(0xFFFFEE58), sil), u * 0.035f, Offset(cx - u * 0.18f + wob, cy - u * 0.5f))
    drawCircle(c(Color(0xFFFFEE58), sil), u * 0.035f, Offset(cx + u * 0.18f - wob, cy - u * 0.5f))
    // arms with little hands, waving gently (drawn behind the body so they attach at the sides)
    val wave = sin(t * 5f) * u * 0.05f
    drawLine(skin, Offset(cx - u * 0.16f, cy + u * 0.12f), Offset(cx - u * 0.3f, cy + u * 0.16f - wave), u * 0.055f, cap = StrokeCap.Round)
    drawLine(skin, Offset(cx + u * 0.16f, cy + u * 0.12f), Offset(cx + u * 0.3f, cy + u * 0.16f + wave), u * 0.055f, cap = StrokeCap.Round)
    drawCircle(skin, u * 0.05f, Offset(cx - u * 0.31f, cy + u * 0.16f - wave))
    drawCircle(skin, u * 0.05f, Offset(cx + u * 0.31f, cy + u * 0.16f + wave))
    drawOval(skin, Offset(cx - u * 0.2f, cy + u * 0.02f), Size(u * 0.4f, u * 0.36f)) // body
    drawOval(skin, Offset(cx - u * 0.3f, cy - u * 0.34f), Size(u * 0.6f, u * 0.5f)) // head
    if (!sil) {
        drawOval(Color(0xFF1B5E20), Offset(cx - u * 0.2f, cy - u * 0.24f), Size(u * 0.16f, u * 0.2f))
        drawOval(Color(0xFF1B5E20), Offset(cx + u * 0.04f, cy - u * 0.24f), Size(u * 0.16f, u * 0.2f))
        val lid = if (blink) u * 0.1f else 0f
        drawCircle(WHITE, u * 0.03f, Offset(cx - u * 0.12f, cy - u * 0.18f + lid * 0.4f))
        drawCircle(WHITE, u * 0.03f, Offset(cx + u * 0.12f, cy - u * 0.18f + lid * 0.4f))
    }
    smile(cx, cy - u * 0.01f, u * 0.06f, sil)
    drawOval(dark, Offset(cx - u * 0.15f, cy + u * 0.34f), Size(u * 0.12f, u * 0.07f)) // feet
    drawOval(dark, Offset(cx + u * 0.03f, cy + u * 0.34f), Size(u * 0.12f, u * 0.07f))
}

private fun DrawScope.pig(u: Float, t: Float, blink: Boolean, sil: Boolean) {
    val cx = size.width / 2; val cy = size.height / 2
    val body = c(Color(0xFFF48FB1), sil); val dark = c(Color(0xFFF06292), sil); val snout = c(Color(0xFFF8BBD0), sil)
    val wiggle = sin(t * 7f) * u * 0.02f
    drawPath(Path().apply { moveTo(cx - u * 0.22f, cy - u * 0.28f); lineTo(cx - u * 0.1f, cy - u * 0.44f); lineTo(cx - u * 0.04f, cy - u * 0.26f); close() }, dark) // ears
    drawPath(Path().apply { moveTo(cx + u * 0.22f, cy - u * 0.28f); lineTo(cx + u * 0.1f, cy - u * 0.44f); lineTo(cx + u * 0.04f, cy - u * 0.26f); close() }, dark)
    drawOval(body, Offset(cx - u * 0.3f, cy - u * 0.14f), Size(u * 0.6f, u * 0.5f)) // body
    drawOval(dark, Offset(cx - u * 0.2f, cy + u * 0.3f), Size(u * 0.12f, u * 0.1f)) // legs
    drawOval(dark, Offset(cx + u * 0.08f, cy + u * 0.3f), Size(u * 0.12f, u * 0.1f))
    drawCircle(dark, u * 0.06f, Offset(cx + u * 0.3f + wiggle, cy + u * 0.06f)) // curly tail
    drawCircle(body, u * 0.26f, Offset(cx, cy - u * 0.08f)) // head
    eye(cx - u * 0.1f, cy - u * 0.14f, u * 0.045f, blink, sil); eye(cx + u * 0.1f, cy - u * 0.14f, u * 0.045f, blink, sil)
    drawOval(snout, Offset(cx - u * 0.1f, cy - u * 0.04f), Size(u * 0.2f, u * 0.14f)) // snout
    if (!sil) { drawCircle(dark, u * 0.025f, Offset(cx - u * 0.04f, cy + u * 0.03f)); drawCircle(dark, u * 0.025f, Offset(cx + u * 0.04f, cy + u * 0.03f)) }
    blush(cx - u * 0.18f, cy - u * 0.02f, u * 0.045f, sil); blush(cx + u * 0.18f, cy - u * 0.02f, u * 0.045f, sil)
}

/** The welcome squirrel — chestnut-orange, round body, big fluffy curled tail, holding an acorn.
 *  Drawn a little smaller than the other pets so its big tail doesn't crowd the card. */
private fun DrawScope.squirrel(uRaw: Float, t: Float, blink: Boolean, sil: Boolean) {
    val u = uRaw * 0.78f                          // scale the whole squirrel down
    val cx = size.width / 2; val cy = size.height / 2
    val fur = c(Color(0xFFD2691E), sil)          // chestnut body
    val dark = c(Color(0xFF8B4513), sil)         // darker accents
    val belly = c(Color(0xFFFFE0B2), sil)        // cream belly
    val acornCup = c(Color(0xFF6D4C41), sil)
    val acornNut = c(Color(0xFFCD853F), sil)
    val swish = sin(t * 3f) * u * 0.04f

    // Big fluffy curled tail (behind, to the right)
    val tailR = u * 0.3f
    val tx = cx + u * 0.3f + swish
    val ty = cy - u * 0.05f
    drawCircle(fur, tailR, Offset(tx, ty))                                     // tail base
    drawCircle(fur, u * 0.22f, Offset(tx + u * 0.02f, ty - u * 0.22f))         // tail upper curl
    drawCircle(fur, u * 0.15f, Offset(tx - u * 0.12f, ty - u * 0.32f))         // tail tip curl
    // Lighter inner tail stripe to show fluff
    if (!sil) drawCircle(Color(0xFFF4A460), u * 0.18f, Offset(tx - u * 0.03f, ty - u * 0.02f))

    // Body (sit position)
    drawOval(fur, Offset(cx - u * 0.22f, cy - u * 0.05f), Size(u * 0.44f, u * 0.4f))
    drawOval(belly, Offset(cx - u * 0.13f, cy + u * 0.03f), Size(u * 0.26f, u * 0.28f))

    // Feet
    drawOval(dark, Offset(cx - u * 0.18f, cy + u * 0.3f), Size(u * 0.14f, u * 0.08f))
    drawOval(dark, Offset(cx + u * 0.04f, cy + u * 0.3f), Size(u * 0.14f, u * 0.08f))

    // Head
    drawCircle(fur, u * 0.24f, Offset(cx - u * 0.02f, cy - u * 0.2f))

    // Tufted ears (triangular-ish, with inner pink)
    val earY = cy - u * 0.4f
    drawCircle(fur, u * 0.08f, Offset(cx - u * 0.17f, earY))
    drawCircle(fur, u * 0.08f, Offset(cx + u * 0.13f, earY))
    if (!sil) {
        drawCircle(Color(0xFFFFB6A3), u * 0.04f, Offset(cx - u * 0.17f, earY + u * 0.01f))
        drawCircle(Color(0xFFFFB6A3), u * 0.04f, Offset(cx + u * 0.13f, earY + u * 0.01f))
    }
    // Ear tufts (little tips pointing up)
    drawCircle(fur, u * 0.025f, Offset(cx - u * 0.18f, earY - u * 0.07f))
    drawCircle(fur, u * 0.025f, Offset(cx + u * 0.14f, earY - u * 0.07f))

    // Face: eyes, nose, smile
    eye(cx - u * 0.1f, cy - u * 0.24f, u * 0.045f, blink, sil)
    eye(cx + u * 0.06f, cy - u * 0.24f, u * 0.045f, blink, sil)
    if (!sil) drawCircle(INK, u * 0.025f, Offset(cx - u * 0.02f, cy - u * 0.15f)) // nose
    // Classic two front teeth under the smile
    smile(cx - u * 0.02f, cy - u * 0.1f, u * 0.05f, sil)
    if (!sil) {
        drawRect(WHITE, Offset(cx - u * 0.04f, cy - u * 0.08f), Size(u * 0.025f, u * 0.035f))
        drawRect(WHITE, Offset(cx - u * 0.005f, cy - u * 0.08f), Size(u * 0.025f, u * 0.035f))
    }
    blush(cx - u * 0.17f, cy - u * 0.14f, u * 0.04f, sil)
    blush(cx + u * 0.13f, cy - u * 0.14f, u * 0.04f, sil)

    // Little paws holding an acorn in front of the belly
    val ax = cx - u * 0.02f; val ay = cy + u * 0.14f
    drawOval(fur, Offset(ax - u * 0.12f, ay - u * 0.03f), Size(u * 0.08f, u * 0.06f)) // left paw
    drawOval(fur, Offset(ax + u * 0.04f, ay - u * 0.03f), Size(u * 0.08f, u * 0.06f)) // right paw
    // Acorn: nut + cap
    drawOval(acornNut, Offset(ax - u * 0.06f, ay - u * 0.01f), Size(u * 0.12f, u * 0.11f))
    drawOval(acornCup, Offset(ax - u * 0.065f, ay - u * 0.04f), Size(u * 0.13f, u * 0.06f))
    // Tiny stem on the cap
    if (!sil) drawRect(acornCup, Offset(ax - u * 0.005f, ay - u * 0.08f), Size(u * 0.015f, u * 0.04f))
}
