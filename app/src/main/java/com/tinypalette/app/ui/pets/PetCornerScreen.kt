package com.tinypalette.app.ui.pets

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinypalette.app.core.audio.GameAudio
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.pets.PetType
import com.tinypalette.app.data.pets.PetsRepository
import com.tinypalette.app.ui.fx.AmbientScene
import com.tinypalette.app.ui.fx.bouncyClickable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Book-shelf style palette for the pet cards: deep, saturated gradients that read against the
 *  garden ambient background, with each pet getting its own family of hues. */
private val petPalette = listOf(
    Color(0xFFEF5350) to Color(0xFFB71C1C),  // red
    Color(0xFF66BB6A) to Color(0xFF1B5E20),  // green
    Color(0xFF26C6DA) to Color(0xFF006064),  // cyan
    Color(0xFF42A5F5) to Color(0xFF0D47A1),  // blue
    Color(0xFF7E57C2) to Color(0xFF311B92),  // deep purple
    Color(0xFFEC407A) to Color(0xFF880E4F),  // pink
    Color(0xFF26A69A) to Color(0xFF004D40),  // teal
    Color(0xFF9CCC65) to Color(0xFF33691E),  // lime
    Color(0xFFBA68C8) to Color(0xFF4A148C),  // purple
    Color(0xFF4FC3F7) to Color(0xFF01579B),  // light blue
    Color(0xFFF06292) to Color(0xFF880E4F),  // light pink
    Color(0xFFAED581) to Color(0xFF33691E),  // light green
    Color(0xFFFF8A80) to Color(0xFFB71C1C),  // light red
)

/**
 * Pet Corner (SPEC P-4/P-5): earned pets are alive, the rest are silhouettes with progress.
 * Tapping an earned pet plays its voice and chooses it as the buddy that follows the child on the
 * map. The selected buddy is drawn with a strong embossed highlight (lifted shadow, bright ring,
 * slight scale up) and extra space around each card so the lift feels natural.
 *
 * Layout: welcome pets (just Nutty the squirrel for now) sit at the top centre as a hero card, and
 * the twelve world pets fill a 4 × 3 grid of book-cover style cards below — gradient backdrop, gold
 * title banner, white cover tile with the pet art, status row at the bottom. If [reveal] is
 * non-null (a pet just unlocked by finishing a book), its card briefly scales in and glows.
 */
@Composable
fun PetCornerScreen(
    pets: PetsRepository,
    onHome: () -> Unit,
    reveal: PetType? = null,
    onRevealConsumed: () -> Unit = {}
) {
    val earned by pets.earned.collectAsState()
    val buddy by pets.buddy.collectAsState()
    // Welcome pets first (so Nutty leads the shelf), then world pets in enum order.
    val allPets = PetType.entries.sortedBy { if (it.welcome) 0 else 1 }

    // Reveal clears a few seconds after mount so the animation only plays once.
    LaunchedEffect(reveal) {
        if (reveal != null) { delay(3500); onRevealConsumed() }
    }

    Box(Modifier.fillMaxSize()) {
        AmbientScene(WorldType.GARDEN)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // One horizontal shelf — same visual language and sizing as the home-screen book shelf
            // so the two screens feel like one set.
            val screenW = maxWidth
            val sidePad = 28.dp
            val cardWidth = screenW * 0.28f                   // matches BookShelf's cardWidth
            val cardHeight = cardWidth * 1.3f                 // matches BookShelf's cardHeight

            Column(
                Modifier.fillMaxSize().padding(horizontal = sidePad, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ── Header ─────────────────────────────────────────────────────
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).bouncyClickable(onClick = onHome)
                            .shadow(4.dp, CircleShape)
                            .background(Color(0xFF43A047), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Filled.Home, "Home", tint = Color.White, modifier = Modifier.size(30.dp)) }

                    Spacer(Modifier.width(16.dp))

                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        // Neutral grey banner — white type still pops, doesn't fight any pet card colour.
                        color = Color(0xFF546E7A),
                        shadowElevation = 8.dp,
                        border = BorderStroke(3.dp, Color(0xFFFFEB3B))
                    ) {
                        Box(Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) {
                            Text("Pet Corner", fontSize = 30.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }
                    }
                }

                // ── Horizontal book-shelf of pets ──────────────────────────────
                // Cards start flush with the left edge of the screen; the shelf is vertically
                // centred in the available space so the row of cards doesn't stick to the top.
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.CenterStart) {
                    LazyRow(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 8.dp, vertical = 18.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                    items(allPets.size) { idx ->
                        val pet = allPets[idx]
                        PetBookCard(
                            pet = pet,
                            palette = petPalette[idx % petPalette.size],
                            isEarned = pet in earned,
                            isBuddy = buddy == pet,
                            progress = pets.progress(pet.world),
                            reveal = reveal == pet,
                            cardWidth = cardWidth,
                            cardHeight = cardHeight,
                            onTap = {
                                if (pet in earned) {
                                    GameAudio.animal(pet)
                                    pets.setBuddy(if (buddy == pet) null else pet)
                                }
                            }
                        )
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun PetBookCard(
    pet: PetType,
    palette: Pair<Color, Color>,
    isEarned: Boolean,
    isBuddy: Boolean,
    progress: Pair<Int, Int>,
    reveal: Boolean,
    cardWidth: Dp,
    cardHeight: Dp,
    onTap: () -> Unit
) {
    val (topColor, bottomColor) = palette
    val hop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // Reveal animation — fires once per mount when `reveal == true`.
    val revealScale = remember { Animatable(if (reveal) 0.6f else 1f) }
    val glowPulse by rememberInfiniteTransition(label = "reveal_glow").animateFloat(
        initialValue = 0.4f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )
    val revealGlow = if (reveal) glowPulse else 0f
    LaunchedEffect(reveal) {
        if (reveal) revealScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
    }

    // Simple embossing: a thick bright-yellow highlighted border on the chosen buddy, standard
    // shadow depth and card position for everyone. No scale-up, no lift — the thick ring alone
    // signals the selection.
    val shape = RoundedCornerShape(22.dp)
    val ringColor = Color(0xFFFFEB3B)        // bright highlight yellow
    val borderWidth = if (isBuddy) 7.dp else 3.dp
    val borderColor = if (isBuddy) ringColor else Color.White.copy(alpha = 0.65f)

    Box(
        Modifier
            .width(cardWidth)
            .height(cardHeight)
            .graphicsLayer {
                scaleX = revealScale.value; scaleY = revealScale.value
            }
            .bouncyClickable {
                onTap()
                if (isEarned) scope.launch {
                    hop.snapTo(1f)
                    hop.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow))
                }
            }
            .shadow(12.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(borderWidth, borderColor, shape)
    ) {
        Column(
            Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Title banner (book-cover style) — dark pill with a gold rim.
            Box(
                Modifier
                    .padding(top = 6.dp)
                    .shadow(3.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(bottomColor)
                    .border(2.dp, ringColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    if (isEarned) pet.petName else "???",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }

            // Cover tile — a square white tile that holds the pet art. Height-driven (fills the
            // vertical space between title and status) and squared off so the pet art is large and
            // centred rather than stretched across a wide/short rectangle.
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.fillMaxHeight().aspectRatio(1f)
                        .shadow(4.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    // Reveal glow halo pulses behind the pet.
                    if (reveal) {
                        Box(Modifier.fillMaxSize(0.92f).background(
                            Color(0xFFFFEB3B).copy(alpha = 0.35f + 0.35f * revealGlow), CircleShape
                        ))
                    }
                    // Soft world-tinted pad so pale pets stay visible on the white tile.
                    Box(Modifier.fillMaxSize(0.82f).background(pet.world.primaryColor.copy(alpha = 0.16f), CircleShape))
                    PetArt(pet, Modifier.fillMaxSize(0.92f),
                        alive = isEarned, silhouette = !isEarned, hop = hop.value)
                }
            }

            // Status row at bottom — "My buddy" or progress depending on state.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Text(
                    when {
                        pet.welcome && isEarned -> if (isBuddy) "My buddy ★" else "Starter friend"
                        isEarned -> if (isBuddy) "My buddy ★" else "Tap to keep me"
                        else -> "${progress.first} / ${progress.second}"
                    },
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White
                )
                if (!pet.welcome) {
                    val (done, total) = progress
                    Box(
                        Modifier.width(cardWidth * 0.6f).height(6.dp)
                            .background(Color.White.copy(alpha = 0.3f), CircleShape)
                    ) {
                        Box(Modifier
                            .width(cardWidth * 0.6f * (done.toFloat() / total.coerceAtLeast(1)))
                            .height(6.dp)
                            .background(ringColor, CircleShape))
                    }
                }
            }
        }
    }
}
