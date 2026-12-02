package com.tinypalette.app.ui.pets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinypalette.app.core.audio.GameAudio
import com.tinypalette.app.core.audio.words
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.pets.PetType
import com.tinypalette.app.ui.fx.AmbientScene
import com.tinypalette.app.ui.fx.ParticleField
import com.tinypalette.app.ui.fx.ParticleLayer
import com.tinypalette.app.ui.fx.SoundToggle
import com.tinypalette.app.ui.fx.bouncyClickable
import com.tinypalette.app.ui.fx.rememberClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

private val LOVE = intArrayOf(0xFFFF5252.toInt(), 0xFFFF80AB.toInt(), 0xFFFFD740.toInt(), 0xFFFFFFFF.toInt())

/**
 * Animal Park: every animal is here to play with. Tap one and it jumps, says hello in its own voice,
 * shows a speech bubble, throws hearts and gives the tablet a little wiggle.
 */
@Composable
fun AnimalPlayScreen(soundOn: Boolean, onToggleSound: () -> Unit, onHome: () -> Unit) {
    BackHandler { onHome() }
    val hearts = remember { ParticleField(160) }
    Box(Modifier.fillMaxSize()) {
        AmbientScene(WorldType.GARDEN)
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp).bouncyClickable(onClick = onHome).background(Color(0xFF43A047), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Home, "Home", tint = Color.White, modifier = Modifier.size(30.dp)) }
                Column(Modifier.padding(start = 20.dp).weight(1f)) {
                    Text("Animal Park", fontSize = 34.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text("Tap an animal to say hello!", fontSize = 17.sp, color = Color(0xFFF1F8E9))
                }
                SoundToggle(soundOn, onToggleSound)
            }
            for (row in PetType.entries.chunked(3)) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    for (pet in row) AnimalSpot(pet, hearts)
                }
            }
        }
        ParticleLayer(hearts, Modifier.fillMaxSize())
    }
}

@Composable
private fun AnimalSpot(pet: PetType, hearts: ParticleField) {
    val hop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val clock = rememberClock()
    var taps by remember { mutableIntStateOf(0) }
    var talking by remember { mutableStateOf(false) }
    var center by remember { mutableStateOf(Offset.Zero) }
    val phase = pet.ordinal * 1.7f

    // The speech bubble stays for a moment after the last tap.
    LaunchedEffect(taps) {
        if (taps == 0) return@LaunchedEffect
        talking = true
        delay(1_300)
        talking = false
    }

    Box(contentAlignment = Alignment.TopCenter) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PetArt(
                pet = pet,
                modifier = Modifier
                    .size(170.dp)
                    .graphicsLayer { translationX = sin(clock() * 0.9f + phase) * 14f }
                    .onGloballyPositioned { c ->
                        val p = c.positionInRoot()
                        center = Offset(p.x + c.size.width / 2f, p.y + c.size.height / 2f)
                    }
                    .bouncyClickable {
                        taps++
                        GameAudio.animal(pet)
                        hearts.burst(center.x, center.y - 40f, LOVE, count = 12, speed = 300f, scale = 1.2f)
                        scope.launch {
                            hop.snapTo(1f)
                            hop.animateTo(0f, spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessLow))
                        }
                    },
                hop = hop.value
            )
            Surface(shape = RoundedCornerShape(18.dp), color = Color(0xCCFFFFFF)) {
                Text(
                    pet.petName, fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFF37474F),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                )
            }
        }
        AnimatedVisibility(
            visible = talking,
            enter = fadeIn() + scaleIn(initialScale = 0.6f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f)
        ) {
            Surface(shape = RoundedCornerShape(20.dp), color = Color.White, shadowElevation = 6.dp, modifier = Modifier.offset(y = (-22).dp)) {
                Text(
                    pet.words(), fontSize = 22.sp, fontWeight = FontWeight.Black, color = pet.world.primaryColor,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}
