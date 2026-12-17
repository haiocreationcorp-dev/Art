package com.tinypalette.app.ui.dialogs

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import com.tinypalette.app.ui.fx.bouncyClickable
import com.tinypalette.app.ui.mascot.BobbingStar
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The finish screen: a glossy blue sunburst panel with a red "Great Job!" ribbon, the picture's name,
 * three gold stars that pop in one by one, and three glossy buttons — replay (back to colouring),
 * next picture, and home. [stars] = 0 means "colour a bit more".
 */
@Composable
fun ResultOverlay(
    stars: Int,
    hasNext: Boolean,
    title: String,
    onNext: () -> Unit,
    onKeep: () -> Unit,
    onHome: () -> Unit
) {
    val success = stars > 0
    val pops = remember { List(3) { Animatable(0f) } }
    val card = remember { Animatable(0.6f) }
    LaunchedEffect(stars) {
        card.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
        for (i in 0 until stars) {
            delay(180)
            pops[i].animateTo(1f, spring(dampingRatio = 0.32f, stiffness = Spring.StiffnessLow))
        }
    }
    Box(
        Modifier.fillMaxSize().background(Color(0x99000000))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {},
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.72f).widthIn(max = 600.dp)
                .graphicsLayer { scaleX = card.value; scaleY = card.value }
                .shadow(22.dp, RoundedCornerShape(36.dp))
                .clip(RoundedCornerShape(36.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF7FC6F3), Color(0xFFBBE3FB), Color(0xFFE9F6FE))))
                .border(10.dp, Color(0xFF42A5F5), RoundedCornerShape(36.dp)),
            contentAlignment = Alignment.TopCenter
        ) {
            // Soft sunburst rays behind the content.
            Canvas(Modifier.matchParentSize()) {
                val c = Offset(size.width / 2f, size.height * 0.4f)
                val r = size.width
                val rays = 18
                for (i in 0 until rays) {
                    val a0 = (i.toFloat() / rays) * 2f * PI.toFloat()
                    val a1 = ((i + 0.5f) / rays) * 2f * PI.toFloat()
                    val p = Path().apply {
                        moveTo(c.x, c.y)
                        lineTo(c.x + cos(a0) * r, c.y + sin(a0) * r)
                        lineTo(c.x + cos(a1) * r, c.y + sin(a1) * r)
                        close()
                    }
                    drawPath(p, Color.White.copy(alpha = 0.12f))
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RibbonBanner(if (success) "Great Job!" else "Almost!")
                Text(
                    if (success) "You finished the $title!" else "Colour a little more of the $title, then tap Done.",
                    fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1565C0), textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (i in 0 until 3) {
                        val filled = i < stars
                        val p = if (filled) pops[i].value else 1f
                        val sc = if (filled) 0.35f + p * 0.65f else 1f
                        Box(Modifier.graphicsLayer { scaleX = sc; scaleY = sc; rotationZ = if (filled) (1f - p) * -35f else 0f }) {
                            BobbingStar(Modifier.size(72.dp), phase = i * 0.9f, filled = filled, sizeDp = 72.dp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Retry = orange, Next = blue, Home = green.
                    ResultIconButton(Icons.Filled.Refresh, listOf(Color(0xFFFFB74D), Color(0xFFFF9800), Color(0xFFF57C00)), onKeep)
                    if (success && hasNext) ResultIconButton(Icons.Filled.FastForward, listOf(Color(0xFF64B5F6), Color(0xFF42A5F5), Color(0xFF1E88E5)), onNext)
                    ResultIconButton(Icons.Filled.Home, listOf(Color(0xFF81C784), Color(0xFF4CAF50), Color(0xFF388E3C)), onHome)
                }
            }

            // Red round close — inset enough to clear the panel's rounded corner and glow border so
            // the whole circle is visible.
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 20.dp, end = 20.dp).size(40.dp)
                    .bouncyClickable(onClick = onKeep)
                    .shadow(6.dp, CircleShape).clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFFFF6B6B), Color(0xFFE53935), Color(0xFFC62828))))
                    .border(3.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, "Close", tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
    }
}

/** A red celebration ribbon with fishtail ends and the given text. It drops in with a bouncy swing,
 *  then keeps a gentle idle sway so it feels alive. */
@Composable
private fun RibbonBanner(text: String) {
    val pop = remember { Animatable(0f) }
    val swing = remember { Animatable(-1f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)) }
    LaunchedEffect(Unit) { swing.animateTo(0f, spring(dampingRatio = 0.26f, stiffness = Spring.StiffnessLow)) }
    val sway = rememberInfiniteTransition(label = "ribbonSway").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Reverse), label = "sway"
    )
    Box(
        Modifier
            .graphicsLayer {
                scaleX = pop.value; scaleY = pop.value
                transformOrigin = TransformOrigin(0.5f, 0.1f)
                rotationZ = swing.value * 9f + (sway.value - 0.5f) * 3f
            }
            .drawBehind { drawRibbon() }
            .padding(horizontal = 54.dp, vertical = 15.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Black)
    }
}

private fun DrawScope.drawRibbon() {
    val w = size.width; val h = size.height
    val notch = h * 0.42f
    val body = Path().apply {
        moveTo(0f, 0f); lineTo(w, 0f); lineTo(w - notch, h / 2f); lineTo(w, h); lineTo(0f, h); lineTo(notch, h / 2f); close()
    }
    // Drop shadow lifts the band off the panel.
    translate(0f, h * 0.1f) { drawPath(body, Color(0x40000000)) }
    // Solid base red.
    drawPath(body, Color(0xFFE02B2B))
    clipPath(body) {
        // Convex bulge: dark along the top & bottom edges, bright across the middle, so the band
        // reads as a rounded tube swelling toward the viewer.
        drawRect(
            Brush.verticalGradient(
                0f to Color(0x66000000),
                0.12f to Color(0x00000000),
                0.42f to Color(0x4DFFFFFF),
                0.70f to Color(0x00000000),
                1f to Color(0x82000000)
            )
        )
        // Crisp top gloss.
        drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.6f), 0.3f to Color.White.copy(alpha = 0f)))
        // Tucked-in, shaded ends.
        drawRect(Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.28f), (notch / w) to Color.Black.copy(alpha = 0f)))
        drawRect(Brush.horizontalGradient((1f - notch / w) to Color.Black.copy(alpha = 0f), 1f to Color.Black.copy(alpha = 0.28f)))
    }
    // Crisp dark edge.
    drawPath(body, color = Color(0xFF7A0C0C), style = Stroke(width = h * 0.05f))
}

/** A glossy rounded-square button with a white icon (used for replay / next / home). */
@Composable
private fun ResultIconButton(icon: ImageVector, colors: List<Color>, onClick: () -> Unit) {
    Box(
        Modifier.size(72.dp).bouncyClickable(onClick = onClick)
            .shadow(8.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(colors))
            .border(3.dp, Color.White, RoundedCornerShape(22.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.align(Alignment.TopCenter).fillMaxWidth(0.72f).fillMaxHeight(0.4f).padding(top = 5.dp)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0f))), RoundedCornerShape(14.dp))
        )
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(38.dp))
    }
}

/** Parent gate: a small sum on a big number pad (no soft keyboard). */
@Composable
fun ParentGateDialog(locked: Boolean, onDismiss: () -> Unit, onToggleLock: () -> Unit) {
    val a = remember { (3..9).random() }
    val b = remember { (3..9).random() }
    val answer = a * b
    val typed = remember { androidx.compose.runtime.mutableStateOf("") }
    val wrong = remember { androidx.compose.runtime.mutableStateOf(false) }

    Box(
        Modifier.fillMaxSize().background(Color(0xBB000000)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp), color = Color.White, shadowElevation = 16.dp,
            modifier = Modifier.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
        ) {
            // Side-by-side so the whole gate (incl. OK) fits the landscape screen.
            Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Grown-ups only", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color(0xFF283593))
                    Text("What is $a x $b ?", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (typed.value.isEmpty()) "?" else typed.value, fontSize = 34.sp, fontWeight = FontWeight.Black,
                        color = if (wrong.value) Color(0xFFD32F2F) else Color(0xFF283593)
                    )
                    Text(
                        if (locked) "Correct answer unlocks the tablet" else "Correct answer locks TinyPalette on screen",
                        fontSize = 13.sp, color = Color(0xFF757575), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.width(150.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "OK")
                    for (row in keys.chunked(3)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (k in row) {
                                Box(
                                    Modifier.size(52.dp).bouncyClickable {
                                        wrong.value = false
                                        when (k) {
                                            "C" -> typed.value = ""
                                            "OK" -> if (typed.value.toIntOrNull() == answer) { onToggleLock(); onDismiss() } else { wrong.value = true; typed.value = "" }
                                            else -> if (typed.value.length < 3) typed.value += k
                                        }
                                    }.background(if (k == "OK") Color(0xFF43A047) else Color(0xFFE8EAF6), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) { Text(k, fontSize = 22.sp, fontWeight = FontWeight.Black, color = if (k == "OK") Color.White else Color(0xFF283593)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
