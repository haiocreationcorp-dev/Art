package com.tinypalette.app.ui.pets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.pets.PetType
import com.tinypalette.app.data.pets.PetsRepository
import com.tinypalette.app.ui.fx.AmbientScene
import com.tinypalette.app.ui.fx.bouncyClickable
import kotlinx.coroutines.launch

/**
 * Pet Corner (SPEC P-4/P-5): earned pets are alive, the rest are silhouettes with progress.
 * Tapping an earned pet makes it hop and chooses it as the buddy that follows the child on the map.
 */
@Composable
fun PetCornerScreen(pets: PetsRepository, onHome: () -> Unit) {
    val earned by pets.earned.collectAsState()
    val buddy by pets.buddy.collectAsState()
    Box(Modifier.fillMaxSize()) {
        AmbientScene(WorldType.GARDEN)
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp).bouncyClickable(onClick = onHome).background(Color(0xFF43A047), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Home, "Home", tint = Color.White, modifier = Modifier.size(30.dp)) }
                Column(Modifier.padding(start = 20.dp)) {
                    Text("Pet Corner", fontSize = 36.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text(
                        "${earned.size} of ${PetType.entries.size} friends. Finish every picture in a world to meet its pet!",
                        fontSize = 17.sp, color = Color(0xFFF1F8E9)
                    )
                }
            }
            for (row in PetType.entries.chunked(3)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    for (pet in row) {
                        PetCard(
                            pet = pet, isEarned = pet in earned, isBuddy = buddy == pet,
                            progress = pets.progress(pet.world),
                            onTap = { if (pet in earned) pets.setBuddy(if (buddy == pet) null else pet) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PetCard(
    pet: PetType, isEarned: Boolean, isBuddy: Boolean, progress: Pair<Int, Int>,
    onTap: () -> Unit, modifier: Modifier
) {
    val hop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Column(
        modifier.background(if (isEarned) Color(0xF2FFFFFF) else Color(0xB3FFFFFF), RoundedCornerShape(28.dp))
            .border(if (isBuddy) 5.dp else 0.dp, Color(0xFFFFB300), RoundedCornerShape(28.dp))
            .bouncyClickable {
                onTap()
                if (isEarned) scope.launch {
                    hop.snapTo(1f)
                    hop.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow))
                }
            }
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        PetArt(pet, Modifier.size(150.dp), alive = isEarned, silhouette = !isEarned, hop = hop.value)
        Text(if (isEarned) pet.petName else "???", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color(0xFF37474F))
        val (done, total) = progress
        Text(
            if (isEarned) (if (isBuddy) "My buddy" else "Tap to keep me with you") else "${pet.world.title}: $done / $total pictures",
            fontSize = 14.sp, color = Color(0xFF546E7A)
        )
        Box(Modifier.width(150.dp).size(width = 150.dp, height = 8.dp).background(Color(0xFFCFD8DC), CircleShape)) {
            Box(Modifier.size(width = (150f * done / total.coerceAtLeast(1)).dp, height = 8.dp).background(pet.world.primaryColor, CircleShape))
        }
    }
}
