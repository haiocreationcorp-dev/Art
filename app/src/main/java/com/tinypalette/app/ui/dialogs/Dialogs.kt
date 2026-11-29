package com.tinypalette.app.ui.dialogs

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import com.tinypalette.app.ui.fx.bouncyClickable
import com.tinypalette.app.ui.mascot.BobbingStar
import kotlinx.coroutines.delay

/** Stars pop in one after another with an overshoot spring. [stars] = 0 means "colour a bit more". */
@Composable
fun ResultOverlay(
    stars: Int,
    hasNext: Boolean,
    title: String,
    onNext: () -> Unit,
    onKeep: () -> Unit,
    onHome: () -> Unit
) {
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
        Surface(
            shape = RoundedCornerShape(32.dp), color = Color(0xFFFFF8E1), border = BorderStroke(6.dp, Color(0xFFFFB300)),
            shadowElevation = 18.dp, modifier = Modifier.graphicsLayer { scaleX = card.value; scaleY = card.value }
        ) {
            Column(Modifier.padding(horizontal = 40.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (stars == 0) "Keep colouring!" else "Great job!", fontSize = 34.sp, fontWeight = FontWeight.Black, color = Color(0xFFE65100))
                Text(
                    if (stars == 0) "Colour a little more of the $title, then tap Done." else "You finished the $title!",
                    fontSize = 18.sp, color = Color(0xFF5D4037)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (i in 0 until 3) {
                        val p = pops[i].value
                        Box(Modifier.graphicsLayer { scaleX = 0.5f + p * 0.9f; scaleY = 0.5f + p * 0.9f; rotationZ = (1f - p) * -40f }) {
                            BobbingStar(Modifier.size(84.dp), phase = i * 0.9f, filled = i < stars, sizeDp = 84.dp)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    OverlayButton("Keep colouring", Color(0xFF29B6F6), onKeep)
                    if (stars > 0 && hasNext) OverlayButton("Next picture", Color(0xFF43A047), onNext)
                    OverlayButton("Home", Color(0xFFFF7043), onHome)
                }
            }
        }
    }
}

@Composable
private fun OverlayButton(text: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.bouncyClickable(onClick = onClick).background(color, RoundedCornerShape(22.dp)).padding(horizontal = 22.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black) }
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
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Grown-ups only", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Color(0xFF283593))
                Text("What is $a x $b ?", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (typed.value.isEmpty()) "?" else typed.value, fontSize = 34.sp, fontWeight = FontWeight.Black,
                    color = if (wrong.value) Color(0xFFD32F2F) else Color(0xFF283593)
                )
                val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "OK")
                for (row in keys.chunked(3)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (k in row) {
                            Box(
                                Modifier.size(64.dp).bouncyClickable {
                                    wrong.value = false
                                    when (k) {
                                        "C" -> typed.value = ""
                                        "OK" -> if (typed.value.toIntOrNull() == answer) { onToggleLock(); onDismiss() } else { wrong.value = true; typed.value = "" }
                                        else -> if (typed.value.length < 3) typed.value += k
                                    }
                                }.background(if (k == "OK") Color(0xFF43A047) else Color(0xFFE8EAF6), RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) { Text(k, fontSize = 24.sp, fontWeight = FontWeight.Black, color = if (k == "OK") Color.White else Color(0xFF283593)) }
                        }
                    }
                }
                Text(if (locked) "Correct answer unlocks the tablet" else "Correct answer locks TinyPalette on screen", fontSize = 14.sp, color = Color(0xFF757575))
            }
        }
    }
}
