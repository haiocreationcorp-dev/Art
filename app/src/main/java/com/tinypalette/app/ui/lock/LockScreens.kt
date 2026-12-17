package com.tinypalette.app.ui.lock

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.pets.PetType
import com.tinypalette.app.ui.fx.AmbientScene
import com.tinypalette.app.ui.fx.bouncyClickable
import com.tinypalette.app.ui.fx.rememberClock
import com.tinypalette.app.ui.pets.PetArt
import kotlin.math.sin

/** Swallows every touch so nothing underneath can be painted while a lock screen is up. */
private fun Modifier.blockTouches(): Modifier = composed {
    clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
}

/** Shown while the tablet is plugged in (SPEC C-1). No button on purpose: unplug to paint. */
@Composable
fun ChargingScreen() {
    val clock = rememberClock()
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1A237E), Color(0xFF3949AB), Color(0xFF7986CB))))
            .blockTouches(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(
                Icons.Filled.BatteryChargingFull, null, tint = Color(0xFFFFEE58),
                modifier = Modifier.size(150.dp).graphicsLayer {
                    val s = 1f + 0.08f * sin(clock() * 3f); scaleX = s; scaleY = s
                }.alpha(0.75f + 0.25f * sin(clock() * 3f))
            )
            Text("Charging time", fontSize = 46.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text("The tablet is resting. Unplug it to paint again!", fontSize = 24.sp, color = Color(0xFFE8EAF6))
        }
    }
}

/**
 * Shown while the child rests (SPEC S-2). It counts down; a grown-up can open the gate with the
 * shield button (S-3). When the countdown reaches zero the caller removes this screen, no password.
 */
@Composable
fun RestScreen(remainingMs: Long, onGrownUp: () -> Unit) {
    val clock = rememberClock()
    val totalSec = (remainingMs / 1000).coerceAtLeast(0)
    val mm = totalSec / 60
    val ss = totalSec % 60
    Box(
        Modifier.fillMaxSize().blockTouches(),
        contentAlignment = Alignment.Center
    ) {
        AmbientScene(WorldType.SKY)
        Box(Modifier.fillMaxSize().background(Color(0x66102027)))
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.graphicsLayer { translationY = sin(clock() * 2.2f) * 10f }) {
                PetArt(PetType.CAT, Modifier.size(220.dp), alive = true)
            }
            Text("Rest time", fontSize = 46.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text("Great painting! Let your eyes rest for a little while.", fontSize = 22.sp, color = Color(0xFFE3F2FD))
            Text("%d:%02d".format(mm, ss), fontSize = 64.sp, fontWeight = FontWeight.Black, color = Color(0xFFFFEE58))
            Text("Ask a grown-up if you want to play now", fontSize = 16.sp, color = Color(0xCCFFFFFF))
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(18.dp).size(60.dp)
                .bouncyClickable(onClick = onGrownUp).background(Color(0xFF5C6BC0), CircleShape),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Shield, "Grown-ups", tint = Color.White, modifier = Modifier.size(32.dp)) }
    }
}

/** Celebration shown after the result card when a world's pet is earned (SPEC P-3). */
@Composable
fun NewPetOverlay(pet: PetType, onThanks: () -> Unit, onSeeInPetCorner: () -> Unit = onThanks) {
    val clock = rememberClock()
    Box(
        Modifier.fillMaxSize().background(Color(0xCC000000)).blockTouches(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .background(Color(0xFFFFF8E1), RoundedCornerShape(32.dp))
                .padding(horizontal = 36.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("You've unlocked a pet!", fontSize = 30.sp, fontWeight = FontWeight.Black, color = Color(0xFFE65100))
            Box(Modifier.graphicsLayer { val s = 1f + 0.05f * sin(clock() * 5f); scaleX = s; scaleY = s }) {
                PetArt(pet, Modifier.size(170.dp), alive = true)
            }
            Text(
                "${pet.petName} wants to stay with you!",
                fontSize = 18.sp, color = Color(0xFF5D4037),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier
                        .bouncyClickable(onClick = onThanks)
                        .background(Color(0xFF90A4AE), RoundedCornerShape(22.dp))
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text("Yay!", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                }
                Box(
                    Modifier
                        .bouncyClickable(onClick = onSeeInPetCorner)
                        .background(Color(0xFF43A047), RoundedCornerShape(22.dp))
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text("See in Pet Corner", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}
