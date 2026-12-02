package com.tinypalette.app.ui.map

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.model.Level
import com.tinypalette.app.ui.art.ArtThumbnail
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.EmojiNature
import com.tinypalette.app.ui.fx.SoundToggle
import com.tinypalette.app.core.audio.GameAudio
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.rememberCoroutineScope
import com.tinypalette.app.data.pets.PetType
import com.tinypalette.app.ui.pets.PetArt
import kotlinx.coroutines.launch
import com.tinypalette.app.ui.fx.AmbientScene
import com.tinypalette.app.ui.fx.bouncyClickable
import com.tinypalette.app.ui.fx.rememberClock
import com.tinypalette.app.ui.mascot.BobbingStar
import kotlin.math.sin

/** Everything the map needs to draw, read once per recomposition. */
class MapState(
    val world: WorldType,
    val levels: List<Level>,
    val starsOf: (Int) -> Int,
    val isLevelOpen: (Int) -> Boolean,
    val isWorldOpen: (WorldType) -> Boolean,
    val starsNeeded: (WorldType) -> Int,
    val nextToPlay: Level?,
    val totalStars: Int,
    val buddy: PetType? = null,
    val petsEarned: Int = 0,
    val soundOn: Boolean = true
)

@Composable
fun WorldMapScreen(
    state: MapState,
    onSelectWorld: (WorldType) -> Unit,
    onSelectLevel: (Level) -> Unit,
    onOpenDoodle: () -> Unit,
    onOpenPets: () -> Unit,
    onOpenPlay: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenParent: () -> Unit
) {
    val world = state.world
    val shownStars = remember { Animatable(state.totalStars.toFloat()) }
    LaunchedEffect(state.totalStars) { shownStars.animateTo(state.totalStars.toFloat(), tween(900)) }

    Box(Modifier.fillMaxSize()) {
        AmbientScene(world)
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = RoundedCornerShape(26.dp), color = world.bannerColor, border = BorderStroke(3.dp, Color(0xFFFFD54F)), shadowElevation = 8.dp) {
                    Row(Modifier.padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("TinyPalette", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White)
                        BobbingStar(filled = true, sizeDp = 34.dp)
                        Text("${shownStars.value.toInt()}", fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color(0xFFFFF176))
                    }
                }
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (w in WorldType.entries) WorldTab(w, selected = w == world, open = state.isWorldOpen(w), onClick = { onSelectWorld(w) })
                }
                PlayButton(onOpenPlay)
                PetsButton(state.petsEarned, onOpenPets)
                DoodleButton(onOpenDoodle)
                SoundToggle(state.soundOn, onToggleSound)
                Box(
                    Modifier.size(56.dp).bouncyClickable(onClick = onOpenParent).shadow(4.dp, CircleShape).background(Color(0xFF5C6BC0), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Shield, "Grown-ups", tint = Color.White, modifier = Modifier.size(30.dp)) }
            }

            if (state.isWorldOpen(world)) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    LevelPath(state, onSelectLevel, Modifier.fillMaxSize())
                    state.buddy?.let { BuddyPet(it, Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 6.dp)) }
                }
            } else {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(shape = RoundedCornerShape(28.dp), color = Color(0xE6FFFFFF), shadowElevation = 10.dp) {
                        Column(Modifier.padding(36.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Lock, null, tint = world.primaryColor, modifier = Modifier.size(64.dp))
                            Text(world.title, fontSize = 30.sp, fontWeight = FontWeight.Black, color = Color(0xFF37474F))
                            Text("Collect ${state.starsNeeded(world)} more stars to open this world", fontSize = 20.sp, color = Color(0xFF546E7A))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldTab(w: WorldType, selected: Boolean, open: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.bouncyClickable(onClick = onClick)
            .shadow(if (selected) 8.dp else 2.dp, RoundedCornerShape(22.dp))
            .background(if (selected) w.primaryColor else Color(0xCCFFFFFF), RoundedCornerShape(22.dp))
            .border(if (selected) 3.dp else 0.dp, Color.White, RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!open) Icon(Icons.Filled.Lock, null, tint = if (selected) Color.White else Color(0xFF78909C), modifier = Modifier.size(18.dp))
        Text(w.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (selected) Color.White else Color(0xFF37474F))
    }
}

/** The pet the child chose follows them on the map and hops when tapped (SPEC P-5). */
@Composable
private fun BuddyPet(pet: PetType, modifier: Modifier) {
    val hop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    PetArt(
        pet,
        modifier.size(130.dp).bouncyClickable {
            GameAudio.animal(pet)
            scope.launch {
                hop.snapTo(1f)
                hop.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow))
            }
        },
        hop = hop.value
    )
}

@Composable
private fun PlayButton(onClick: () -> Unit) {
    Row(
        Modifier.bouncyClickable(onClick = onClick)
            .shadow(8.dp, RoundedCornerShape(26.dp)).background(Color(0xFF26A69A), RoundedCornerShape(26.dp))
            .border(3.dp, Color.White, RoundedCornerShape(26.dp)).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Filled.EmojiNature, null, tint = Color.White, modifier = Modifier.size(28.dp))
        Text("Play", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
    }
}

@Composable
private fun PetsButton(earned: Int, onClick: () -> Unit) {
    Row(
        Modifier.bouncyClickable(onClick = onClick)
            .shadow(8.dp, RoundedCornerShape(26.dp)).background(Color(0xFFAB47BC), RoundedCornerShape(26.dp))
            .border(3.dp, Color.White, RoundedCornerShape(26.dp)).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Filled.Pets, null, tint = Color.White, modifier = Modifier.size(28.dp))
        Text("Pets $earned/${PetType.entries.size}", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
    }
}

@Composable
private fun DoodleButton(onClick: () -> Unit) {
    val clock = rememberClock()
    Row(
        Modifier
            .graphicsLayer { rotationZ = sin(clock() * 3.2f) * 4f; val s = 1f + 0.03f * sin(clock() * 4f); scaleX = s; scaleY = s }
            .bouncyClickable(onClick = onClick)
            .shadow(8.dp, RoundedCornerShape(26.dp)).background(Color(0xFFFF7043), RoundedCornerShape(26.dp))
            .border(3.dp, Color.White, RoundedCornerShape(26.dp)).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Filled.Brush, null, tint = Color.White, modifier = Modifier.size(28.dp))
        Text("Doodle", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
    }
}

/** Winding trail with one node per picture. The next picture to play pulses and hops. */
@Composable
private fun LevelPath(state: MapState, onSelect: (Level) -> Unit, modifier: Modifier) {
    val clock = rememberClock()
    val nodes = state.levels
    BoxWithConstraints(modifier) {
        val w = maxWidth
        val h = maxHeight
        val n = nodes.size
        fun pos(i: Int): Pair<Dp, Dp> {
            val t = if (n == 1) 0.5f else i / (n - 1f)
            val x = w * (0.1f + 0.8f * t)
            val y = h * (0.5f + 0.27f * (if (i % 2 == 0) -1f else 1f))
            return x to y
        }
        Canvas(Modifier.fillMaxSize()) {
            val path = Path()
            for (i in 0 until n) {
                val (x, y) = pos(i)
                val p = Offset(x.toPx(), y.toPx())
                if (i == 0) path.moveTo(p.x, p.y) else {
                    val (px, py) = pos(i - 1)
                    val prev = Offset(px.toPx(), py.toPx())
                    path.cubicTo((prev.x + p.x) / 2f, prev.y, (prev.x + p.x) / 2f, p.y, p.x, p.y)
                }
            }
            drawPath(path, Color(0x66FFFFFF), style = Stroke(22f, cap = StrokeCap.Round))
            drawPath(path, Color(0xFFFFF8E1), style = Stroke(8f, cap = StrokeCap.Round, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(18f, 16f), (clock() * 24f))))
        }
        nodes.forEachIndexed { i, level ->
            val (x, y) = pos(i)
            val open = state.isLevelOpen(level.id)
            val stars = state.starsOf(level.id)
            val isNext = state.nextToPlay?.id == level.id
            val nodeSize = 132.dp
            Box(
                Modifier.offset(x - nodeSize / 2, y - nodeSize / 2).size(nodeSize)
                    .graphicsLayer {
                        val t = clock()
                        val hop = if (isNext) -kotlin.math.abs(sin(t * 3.4f)) * 14f else sin(t * 1.6f + i * 0.9f) * 4f
                        translationY = hop
                        if (isNext) { val s = 1f + 0.05f * sin(t * 6.8f); scaleX = s; scaleY = s }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isNext) {
                    Canvas(Modifier.fillMaxSize()) {
                        val t = clock()
                        val p = (t * 0.9f) % 1f
                        drawCircle(state.world.secondaryColor.copy(alpha = (1f - p) * 0.7f), size.width * (0.38f + 0.14f * p), center, style = Stroke(6f))
                    }
                }
                LevelNode(level, state.world, open, stars) { if (open) onSelect(level) }
            }
        }
    }
}

@Composable
private fun LevelNode(level: Level, world: WorldType, open: Boolean, stars: Int, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(92.dp).bouncyClickable(onClick = onClick).shadow(10.dp, CircleShape)
                .background(if (open) Color.White else Color(0xFFCFD8DC), CircleShape)
                .border(5.dp, if (open) world.frameColor else Color(0xFF90A4AE), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (open) ArtThumbnail(level.templateId, Modifier.size(76.dp).padding(2.dp), if (stars > 0) level.palette else null)
            else Icon(Icons.Filled.Lock, "Locked", tint = Color(0xFF78909C), modifier = Modifier.size(38.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
            repeat(3) { BobbingStar(phase = level.id * 0.7f + it, filled = it < stars, sizeDp = 24.dp) }
        }
    }
}
