package com.tinypalette.app.ui.pets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinypalette.app.core.audio.GameAudio
import com.tinypalette.app.core.audio.Sfx
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.pets.PetType
import com.tinypalette.app.data.pets.PetsRepository
import com.tinypalette.app.ui.fx.AmbientScene
import com.tinypalette.app.ui.fx.ParticleField
import com.tinypalette.app.ui.fx.ParticleLayer
import com.tinypalette.app.ui.fx.SoundToggle
import com.tinypalette.app.ui.fx.bouncyClickable
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Hurdle Hop — a tap-to-jump runner (single + double jump). The playable characters ARE the pets the
 * child has unlocked in the colouring app: the roster is read straight from [PetsRepository.earned]
 * (the single source of truth). Locked pets are silhouettes that cannot be chosen; a pet unlocked
 * later simply appears, with no separate unlock. The runner uses the pet's own [PetArt] artwork.
 */
@Composable
fun HurdleGameScreen(
    pets: PetsRepository,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onHome: () -> Unit,
    loadBest: (PetType) -> Int = { 0 },
    saveBest: (PetType, Int) -> Unit = { _, _ -> }
) {
    BackHandler { onHome() }

    val earned by pets.earned.collectAsState()
    val buddy by pets.buddy.collectAsState()
    val roster = PetType.entries.filter { it in earned }

    var phase by remember { mutableStateOf(GamePhase.PICK) }
    var selected by remember { mutableStateOf(buddy?.takeIf { it in earned } ?: roster.firstOrNull()) }
    var lastPoints by remember { mutableIntStateOf(0) }
    var lastCoins by remember { mutableIntStateOf(0) }
    var best by remember { mutableIntStateOf(0) }
    // Snapshot of the best score the pet HELD before this run — used by the Game Over card to
    // decide whether to celebrate a new personal best or just show the existing best.
    var priorBest by remember { mutableIntStateOf(0) }
    var isNewBest by remember { mutableStateOf(false) }

    if (selected != null && selected !in earned) selected = roster.firstOrNull()

    Box(Modifier.fillMaxSize()) {
        AmbientScene((selected ?: buddy)?.world ?: WorldType.GARDEN)

        when (phase) {
            GamePhase.PICK -> CharacterPicker(
                earned = earned,
                buddy = buddy,
                selected = selected,
                soundOn = soundOn,
                onToggleSound = onToggleSound,
                onSelect = { if (it in earned) { selected = it; GameAudio.animal(it) } },
                onStart = { if (selected != null) phase = GamePhase.RUN },
                onHome = onHome
            )
            GamePhase.RUN -> {
                val pet = selected
                if (pet == null) phase = GamePhase.PICK
                else RunScene(
                    pet = pet,
                    onHome = onHome,
                    onGameOver = { coins, points ->
                        lastCoins = coins; lastPoints = points
                        // Compare against this pet's persisted best (not a session-only value) so
                        // the "new best!" celebration fires only when the child truly beats their
                        // all-time best for this specific pet.
                        val savedBest = loadBest(pet)
                        priorBest = savedBest
                        isNewBest = points > savedBest
                        best = maxOf(savedBest, points)
                        if (isNewBest) saveBest(pet, points)
                        phase = GamePhase.OVER
                    }
                )
            }
            GamePhase.OVER -> GameOverCard(
                pet = selected,
                score = lastPoints,
                best = best,
                priorBest = priorBest,
                isNewBest = isNewBest,
                onRetry = { phase = GamePhase.RUN },
                onChangePet = { phase = GamePhase.PICK },
                onHome = onHome
            )
        }
    }
}

private enum class GamePhase { PICK, RUN, OVER }

private val DUST_TINTS = intArrayOf(0xFFD7CCC8.toInt(), 0xFFBCAAA4.toInt())
private val CONFETTI = intArrayOf(
    0xFFFF5252.toInt(), 0xFF40C4FF.toInt(), 0xFFFFD740.toInt(), 0xFF69F0AE.toInt(), 0xFFE040FB.toInt()
)

// ───────────────────────── Character picker (gated by unlock) ─────────────────────────

@Composable
private fun CharacterPicker(
    earned: Set<PetType>,
    buddy: PetType?,
    selected: PetType?,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onSelect: (PetType) -> Unit,
    onStart: () -> Unit,
    onHome: () -> Unit
) {
    // Two-pane layout: big hero of the chosen pet on the left, 4 × 3 grid of pets on the right.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isPhone    = maxHeight < 500.dp
        val cardPadH   = if (isPhone) 10.dp else 18.dp
        val cardPadV   = if (isPhone) 8.dp  else 18.dp
        val playPadV   = if (isPhone) 7.dp  else 15.dp
        val nameFontSp = if (isPhone) 18    else 28
        val playFontSp = if (isPhone) 13    else 18
        val playIconSz = if (isPhone) 16.dp else 22.dp

    Row(
        Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // ── Left hero panel ─────────────────────────────────────────────
        Column(
            Modifier.fillMaxHeight().weight(0.38f),
            verticalArrangement = Arrangement.spacedBy(if (isPhone) 8.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header: home button + "Game Zone" title banner
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(if (isPhone) 40.dp else 52.dp)
                        .bouncyClickable(onClick = onHome)
                        .background(Color(0xFF43A047), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Home, "Home", tint = Color.White, modifier = Modifier.size(if (isPhone) 22.dp else 28.dp)) }
                Spacer(Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF546E7A),
                    shadowElevation = 6.dp,
                    border = BorderStroke(3.dp, Color(0xFFFFEB3B))
                ) {
                    Box(Modifier.padding(horizontal = if (isPhone) 12.dp else 18.dp, vertical = if (isPhone) 5.dp else 8.dp)) {
                        Text("Game Zone", fontSize = if (isPhone) 16.sp else 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                }
            }

            if (isPhone) {
                // ── Phone: square white card (name + yellow only), play button outside below ──
                // weight(1f) lets BoxWithConstraints fill remaining column height so we know maxHeight
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    val playBtnSz = 48.dp
                    val gap = 8.dp
                    // Card fits width OR remaining height after button+gap, whichever is smaller
                    val cardSz = minOf(maxWidth, maxHeight - playBtnSz - gap)
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        // Square white card — name + yellow square only
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.White,
                            shadowElevation = 12.dp,
                            border = BorderStroke(2.dp, Color(0xFFE0E0E0)),
                            modifier = Modifier.size(cardSz)
                        ) {
                            Column(
                                Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Title +20%: 16 * 1.2 = 19sp
                                Text(
                                    selected?.petName ?: "",
                                    fontSize = 19.sp, fontWeight = FontWeight.Black, color = Color(0xFF37474F)
                                )
                                // Yellow square with pet art + play button at bottom
                                val canGo = selected != null
                                Box(
                                    Modifier.weight(1f).aspectRatio(1f, matchHeightConstraintsFirst = true)
                                        .padding(8.dp)
                                        .shadow(4.dp, RoundedCornerShape(18.dp))
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFFFFF59D))
                                        .border(3.dp, Color(0xFFFFB300), RoundedCornerShape(18.dp))
                                ) {
                                    val pet = selected
                                    if (pet != null)
                                        PetArt(pet, Modifier.fillMaxSize(0.72f).align(Alignment.Center), alive = true)
                                    else
                                        Text("Pick a pet", fontSize = 14.sp, color = Color(0xFF90A4AE),
                                            modifier = Modifier.align(Alignment.Center))
                                    // Play button at bottom-centre inside yellow card
                                    Row(
                                        Modifier.align(Alignment.BottomCenter)
                                            .padding(bottom = 8.dp)
                                            .bouncyClickable(enabled = canGo, onClick = onStart)
                                            .shadow(3.dp, RoundedCornerShape(50.dp))
                                            .background(if (canGo) Color(0xFF43A047) else Color(0xFFBDBDBD), RoundedCornerShape(50.dp))
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, "Play", tint = Color.White, modifier = Modifier.size(18.dp))
                                        Text("Play", fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // ── Tablet: centred card with fixed-fraction yellow square ──
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = Color.White,
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth().weight(6f)
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(horizontal = cardPadH, vertical = cardPadV),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(selected?.petName ?: "", fontSize = nameFontSp.sp, fontWeight = FontWeight.Black, color = Color(0xFF37474F))
                        Box(
                            Modifier.fillMaxWidth(0.82f).aspectRatio(1f)
                                .shadow(4.dp, RoundedCornerShape(22.dp))
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xFFFFF59D))
                                .border(3.dp, Color(0xFFFFB300), RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val pet = selected
                            if (pet != null) PetArt(pet, Modifier.fillMaxSize(0.88f), alive = true)
                            else Text("Pick a pet", fontSize = 20.sp, color = Color(0xFF90A4AE))
                        }
                        val canGo = selected != null
                        Box(
                            Modifier.fillMaxWidth(0.82f)
                                .bouncyClickable(enabled = canGo, onClick = onStart)
                                .shadow(4.dp, RoundedCornerShape(18.dp))
                                .background(if (canGo) Color(0xFF43A047) else Color(0xFFBDBDBD), RoundedCornerShape(18.dp))
                                .padding(vertical = playPadV),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.PlayArrow, "Play", tint = Color.White, modifier = Modifier.size(playIconSz))
                                Text(if (canGo) "Play" else "No pets yet", fontSize = playFontSp.sp, fontWeight = FontWeight.Black, color = Color.White)
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
            }
        }

        // ── Right 3-col scrollable grid (fits all 13 pets) ─────────────
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxHeight().weight(0.62f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(PetType.entries.toList()) { pet ->
                RosterCard(
                    pet = pet,
                    isEarned = pet in earned,
                    isSelected = selected == pet,
                    isBuddy = buddy == pet,
                    onTap = { onSelect(pet) },
                    modifier = Modifier.aspectRatio(1f)
                )
            }
        }
    } // end Row
    } // end BoxWithConstraints
}

@Composable
private fun RosterCard(
    pet: PetType,
    isEarned: Boolean,
    isSelected: Boolean,
    isBuddy: Boolean,
    onTap: () -> Unit,
    modifier: Modifier
) {
    Box(
        modifier
            .background(if (isEarned) Color(0xF2FFFFFF) else Color(0x99FFFFFF), RoundedCornerShape(22.dp))
            .border(
                width = if (isSelected) 4.dp else 0.dp,
                color = Color(0xFFFF7043),
                shape = RoundedCornerShape(22.dp)
            )
            .bouncyClickable(enabled = isEarned, onClick = onTap)
            .padding(6.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth(0.72f).aspectRatio(1f).background(pet.world.primaryColor.copy(alpha = 0.16f), CircleShape))
            PetArt(pet, Modifier.fillMaxWidth(0.82f).aspectRatio(1f), alive = isEarned, silhouette = !isEarned)
            if (!isEarned) {
                Box(Modifier.size(32.dp).background(Color(0x66263238), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Lock, "Locked", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
        // Green ✓ badge in the top-right when this card is the chosen runner (matches mockup).
        if (isSelected) {
            Box(
                Modifier.align(Alignment.TopEnd)
                    .size(30.dp)
                    .shadow(4.dp, CircleShape)
                    .background(Color(0xFF43A047), CircleShape)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Check, "Selected", tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
    }
}

// ───────────────────────── The running game ─────────────────────────

@Composable
private fun RunScene(pet: PetType, onHome: () -> Unit, onGameOver: (Int, Int) -> Unit) {
    val density = LocalDensity.current
    val fx = remember { ParticleField(260) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }

        val backdrop = remember(pet) { backdropFor(pet.world) }
        val hStyle = remember(pet) { hurdleStyleFor(pet.world) }
        val measurer = rememberTextMeasurer()
        val game = remember(pet, wPx, hPx) { HurdleGame(wPx, hPx, backdrop.coinTints, backdrop.hLow, backdrop.hHigh, hStyle) }
        var frame by remember { mutableLongStateOf(0L) }
        var jumpY by remember { mutableFloatStateOf(0f) }
        var coins by remember { mutableIntStateOf(0) }
        var liveScore by remember { mutableIntStateOf(0) }
        var hearts by remember { mutableIntStateOf(3) }
        var boostOn by remember { mutableStateOf(false) }
        var petAlpha by remember { mutableFloatStateOf(1f) }
        var cheer by remember { mutableIntStateOf(0) }       // bumps on each milestone (for the popup)
        var paused by remember { mutableStateOf(false) }

        Box(
            Modifier.fillMaxSize().pointerInput(game, paused) {
                detectTapGestures(onTap = {
                    // Ignore canvas taps while paused so the child doesn't accidentally jump.
                    if (paused) return@detectTapGestures
                    when (game.jump()) {
                        1 -> GameAudio.play(Sfx.SELECT, volume = 0.9f)
                        2 -> GameAudio.play(Sfx.TAP, volume = 0.9f)
                        3 -> GameAudio.play(Sfx.SPARKLE_2, volume = 0.9f)
                    }
                })
            }
        ) {
            // Scenery + obstacles + coins, redrawn each frame.
            Canvas(Modifier.fillMaxSize()) {
                frame // redraw trigger
                val groundY = game.groundY
                val w = size.width
                val t = frame / 1_000_000_000f          // seconds, for coin spin + fire flicker
                // Themed parallax backdrop (mountains / planet / reef / cloud banks) + horizon haze.
                drawBackdrop(backdrop, game.bgScroll, groundY, w)
                // Ground.
                drawRect(Color(0xFF8BC34A), topLeft = Offset(0f, groundY), size = Size(w, size.height - groundY))
                drawRect(Color(0xFF7CB342), topLeft = Offset(0f, groundY), size = Size(w, 10f))
                // Pet shadow — grounds the runner and lifts it clearly off the backdrop.
                val lift = (jumpY / game.maxJump).coerceIn(0f, 1f)
                val sScale = 1f - lift * 0.55f
                drawOval(
                    Color.Black.copy(alpha = 0.22f * (1f - lift * 0.4f)),
                    topLeft = Offset(game.petX - game.petSize * 0.3f * sScale, groundY + 2f),
                    size = Size(game.petSize * 0.6f * sScale, game.petSize * 0.15f * sScale)
                )
                // Hurdles — per-theme shapes + an optional fire/spike/snake hazard on top,
                // plus bare hazards that sit straight on the ground.
                for (h in game.hurdles) {
                    if (h.bare) drawGroundHazard(h.hazard, h.x, h.width, h.height, groundY, t)
                    else drawHurdle(hStyle, h.x, h.width, h.height, h.hazard, groundY, t, backdrop.accent)
                }
                // Pickups — solid spinning coins, health hearts, and 2× magic gems.
                for (s in game.items) if (!s.taken) {
                    val c = Offset(s.x, groundY - s.y)
                    when (s.kind) {
                        // Coin radius: bigger while the 2× boost is active, normal otherwise.
                        // Spin speed: slow and gentle (t * 1f) so the coin reads as a clear shape
                        // instead of a blur.
                        HurdleGame.Pickup.COIN  -> drawCoin(c, game.petSize * (if (game.boostActive) 0.26f else 0.17f), Color(s.color), t * 1f + s.x * 0.02f)
                        HurdleGame.Pickup.HEART -> drawHeart(c, game.petSize * 0.15f, t)
                        HurdleGame.Pickup.MAGIC -> drawMagic(c, game.petSize * 0.18f, t, measurer)
                    }
                }
            }

            // The runner — the pet's own artwork, lifted by the jump arc.
            val petPx = game.petSize
            val petDp = with(density) { petPx.toDp() }
            Box(
                Modifier.offset {
                    IntOffset(
                        (game.petX - petPx / 2f).roundToInt(),
                        (game.groundY - petPx - jumpY).roundToInt()
                    )
                }.size(petDp).alpha(petAlpha)
            ) {
                PetArt(pet, Modifier.fillMaxSize(), alive = true, hop = (jumpY / game.maxJump).coerceIn(0f, 1f) * 0.3f)
            }

            ParticleLayer(fx, Modifier.fillMaxSize())

            // HUD top-left: escape button + 3 hearts.
            Row(
                Modifier.align(Alignment.TopStart).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.size(48.dp).bouncyClickable(onClick = onHome).background(Color(0xE6E53935), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Close, "Escape", tint = Color.White, modifier = Modifier.size(28.dp)) }
                // Pause / Resume toggle — sits next to the Close so parents and kids can freeze
                // the game to answer a question or hand the tablet off, and resume exactly where
                // they stopped. Icon flips between pause-bars and play-arrow.
                Box(
                    Modifier.size(48.dp).bouncyClickable(onClick = { paused = !paused })
                        .background(Color(0xE61E88E5), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        if (paused) "Resume" else "Pause",
                        tint = Color.White, modifier = Modifier.size(28.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(18.dp), color = Color(0x66FFFFFF)) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (i in 0 until 3) {
                            if (i < hearts) Icon(Icons.Filled.Favorite, null, tint = Color(0xFFE53935), modifier = Modifier.size(26.dp))
                            else Icon(Icons.Filled.FavoriteBorder, null, tint = Color(0x99880E4F), modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }

            // HUD top-right: live total score + 2× badge while the magic is active.
            Column(
                Modifier.align(Alignment.TopEnd).padding(14.dp),
                horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(20.dp), color = Color(0xCCFFFFFF)) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("⭐", fontSize = 20.sp)
                        Text("$liveScore", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Color(0xFF37474F))
                    }
                }
                if (boostOn) Surface(shape = RoundedCornerShape(16.dp), color = Color(0xF27C4DFF)) {
                    Text("2× COINS", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                }
            }



            if (cheer > 0) MilestonePop(cheer)

            // Pause overlay — a translucent panel with a big Resume button, shown while paused.
            // The underlying scene stays visible so the child can see where they froze.
            if (paused) {
                Box(
                    Modifier.fillMaxSize().background(Color(0x99000000))
                        .pointerInput(Unit) { detectTapGestures { /* swallow taps on the overlay */ } },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Text("Paused", fontSize = 56.sp, fontWeight = FontWeight.Black, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                Modifier.bouncyClickable(onClick = { paused = false })
                                    .shadow(8.dp, RoundedCornerShape(28.dp))
                                    .background(Color(0xFF43A047), RoundedCornerShape(28.dp))
                                    .border(3.dp, Color.White, RoundedCornerShape(28.dp))
                                    .padding(horizontal = 24.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, "Resume", tint = Color.White, modifier = Modifier.size(32.dp))
                                Text("Resume", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Game loop.
        LaunchedEffectGameLoop(
            onFrame = { nanos, dt ->
                // While paused: don't advance physics, hazards, scrolling or spawns. Still refresh
                // the frame counter so the particle layer keeps rendering its current state.
                if (paused) {
                    frame = nanos
                    return@LaunchedEffectGameLoop !game.dead
                }
                val prevScore = game.score
                val prevCoinPings = game.coinPings
                val prevHeartPings = game.heartPings
                val prevMagicPings = game.magicPings
                val prevHits = game.hits
                val prevMilestone = game.milestones
                game.update(dt)

                jumpY = game.jumpY
                frame = nanos
                boostOn = game.boostActive
                petAlpha = if (game.invulnerable && sin(nanos / 1_000_000_000f * 30f) > 0f) 0.3f else 1f

                if (game.score > prevScore) GameAudio.play(Sfx.TAP, varyPitch = true)
                liveScore = game.points
                if (game.coinPings > prevCoinPings) {
                    coins = game.coinsGot
                    GameAudio.play(Sfx.SPARKLE_2, varyPitch = true)
                    fx.burst(game.lastPickX, game.groundY - game.lastPickY, intArrayOf(game.lastCoinColor, 0xFFFFFFFF.toInt()), count = 10, speed = 240f, scale = 0.9f)
                }
                if (game.heartPings > prevHeartPings) {
                    hearts = game.hearts
                    GameAudio.play(Sfx.SPARKLE_2, varyPitch = true)
                    fx.burst(game.lastPickX, game.groundY - game.lastPickY, intArrayOf(0xFFFF5252.toInt(), 0xFFFFFFFF.toInt()), count = 12, speed = 260f, scale = 0.9f)
                }
                if (game.magicPings > prevMagicPings) {
                    boostOn = true
                    GameAudio.cheer()
                    fx.burst(game.lastPickX, game.groundY - game.lastPickY, intArrayOf(0xFF7C4DFF.toInt(), 0xFFFFD740.toInt(), 0xFFFFFFFF.toInt()), count = 20, speed = 320f, scale = 1.1f)
                }
                if (game.hits > prevHits) {
                    hearts = game.hearts
                    GameAudio.play(Sfx.TAP, volume = 1f)
                    fx.burst(game.petX, game.groundY - game.petSize * 0.5f, intArrayOf(0xFFEF5350.toInt(), 0xFFB71C1C.toInt()), count = 14, speed = 300f, scale = 1f)
                }
                if (game.milestones > prevMilestone) {
                    cheer = game.milestones
                    GameAudio.cheer()
                    fx.burst(wPx * 0.5f, hPx * 0.35f, CONFETTI, count = 28, speed = 360f, scale = 1.2f)
                }
                // Running dust.
                if (game.emitDust()) fx.burst(game.petX - game.petSize * 0.22f, game.groundY - 6f, DUST_TINTS, count = 3, speed = 90f, scale = 0.5f)

                if (game.dead) {
                    GameAudio.animal(pet)
                    onGameOver(game.coinsGot, game.points)
                    false
                } else true
            }
        )
    }
}

@Composable
private fun MilestonePop(key: Int) {
    val a = remember(key) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(key) {
        a.snapTo(0f)
        a.animateTo(1f, androidx.compose.animation.core.tween(220))
        a.animateTo(0f, androidx.compose.animation.core.tween(520, delayMillis = 480))
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Surface(shape = RoundedCornerShape(26.dp), color = Color(0xF2FFFFFF), modifier = Modifier.offset(y = (-60).dp)) {
            Text(
                "Great! x${key * 10}", fontSize = (20 + 18 * a.value).sp, fontWeight = FontWeight.Black,
                color = Color(0xFFFF7043), modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun LaunchedEffectGameLoop(onFrame: (nanos: Long, dt: Float) -> Boolean) {
    LaunchedEffect(Unit) {
        var last = 0L
        var running = true
        while (running) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000.0).toFloat().coerceAtMost(0.05f)
                    running = onFrame(now, dt)
                }
                last = now
            }
        }
    }
}

/**
 * Pure game state: jump physics (single/double/triple), a randomized stream of hurdles + pickups
 * (coins, health hearts, 2× magic), 3 hearts of health, parallax scroll. Some hurdles carry a
 * fire / spike / snake hazard on top that raises the height you must clear. Shapes/colours = theme.
 */
private class HurdleGame(
    val wPx: Float,
    val hPx: Float,
    private val coinTints: IntArray,
    private val hLow: Float,                     // theme hurdle height range (fractions of hPx)
    private val hHigh: Float,
    private val hStyle: HurdleStyle              // shape → sets how wide each hurdle is
) {
    val groundY = hPx * 0.82f
    val petSize = hPx * 0.26f
    val petX = wPx * 0.20f

    private val gravity = hPx * 2.6f
    private val jumpV = hPx * 1.2f
    val maxJump = jumpV * jumpV / (2f * gravity)

    private var speed = wPx * 0.30f             // easy: gentle start
    private val speedMax = wPx * 0.58f          // easy: lower top speed

    var jumpY = 0f; private set
    var bgScroll = 0f; private set              // distance the parallax backdrop has travelled
    private var vy = 0f
    private var jumps = 0                       // jumps used since last grounded (0,1,2,3)

    var score = 0; private set                  // hurdles cleared (feeds difficulty + points)
    var coinsGot = 0; private set               // coins collected (doubled while 2× is active)
    var milestones = 0; private set             // every 10 hurdles
    var hearts = 3; private set                 // health — a hurdle/hazard hit costs one
    var dead = false; private set

    val points get() = coinsGot * 10 + score * 5

    // Event counters — the composable loop reads these to fire sounds + particles.
    var coinPings = 0; private set
    var heartPings = 0; private set
    var magicPings = 0; private set
    var hits = 0; private set
    var lastPickX = 0f; private set
    var lastPickY = 0f; private set
    var lastCoinColor = coinTints.first(); private set

    private var boostTimer = 0f
    val boostActive get() = boostTimer > 0f
    val boostLeft get() = boostTimer
    private val multiplier get() = if (boostActive) 2 else 1
    // The bonus coin stream fired during the 2× boost. When the magic is picked a target
    // count in [10, 15] is rolled and those N coins are evenly spaced across BOOST_SECS.
    private var boostCoinsRemaining = 0
    private var boostCoinInterval = 0f
    private var boostCoinTimer = 0f
    private var invuln = 0f                       // brief immunity after a hit
    val invulnerable get() = invuln > 0f

    enum class Pickup { COIN, HEART, MAGIC }
    enum class Hazard { NONE, FIRE, SPIKE, SNAKE }
    // bare = a fire/spike/snake sitting straight on the ground (no post under it), jumped clean over.
    class Hurdle(var x: Float, val width: Float, val height: Float, val hazard: Hazard, val bare: Boolean = false, var passed: Boolean = false)
    class Item(var x: Float, val y: Float, val kind: Pickup, val color: Int, var taken: Boolean = false)

    val hurdles = mutableListOf<Hurdle>()
    val items = mutableListOf<Item>()
    private var nextGap = wPx * 0.9f
    private var sinceSpawn = -wPx * 0.9f        // easy: longer head start before the first feature
    private var dustTimer = 0f

    private val grounded get() = jumpY <= 0.5f && vy <= 0f

    /** Base height, with ~30% noticeably taller for variety. */
    private fun randHeight(): Float {
        val hi = if (Random.nextFloat() < 0.3f) hHigh * 1.35f else hHigh
        return hPx * (hLow + Random.nextFloat() * (hi - hLow))
    }
    private fun widthFor(h: Float) = when (hStyle) {   // shape sets the footprint
        HurdleStyle.POST -> wPx * 0.05f                // post
        HurdleStyle.FIRE -> h * 0.8f                    // narrow flame
        else -> h * 1.05f                              // round rock / asteroid
    }
    /** Fire themes are already flame; other themes sometimes top a hurdle with a hazard. */
    private fun randHazard(): Hazard {
        if (hStyle == HurdleStyle.FIRE || Random.nextFloat() >= 0.33f) return Hazard.NONE
        return when (Random.nextInt(3)) { 0 -> Hazard.FIRE; 1 -> Hazard.SPIKE; else -> Hazard.SNAKE }
    }
    /** Clearance a hurdle demands: a bare ground hazard is its own height; a topper adds ~40%. */
    private fun clearHeight(h: Hurdle) = when {
        h.bare -> h.height
        h.hazard != Hazard.NONE -> h.height * 1.4f
        else -> h.height
    }

    private fun addHurdle(x: Float) { val h = randHeight(); hurdles.add(Hurdle(x, widthFor(h), h, randHazard())) }
    /** A fire / spike / snake alone on the ground (jumpable) — any theme can throw one. */
    private fun addGroundHazard(x: Float) {
        val hz = when (Random.nextInt(3)) { 0 -> Hazard.FIRE; 1 -> Hazard.SPIKE; else -> Hazard.SNAKE }
        val h = hPx * (0.085f + Random.nextFloat() * 0.05f)
        hurdles.add(Hurdle(x, petSize * 0.8f, h, hz, bare = true))
    }
    private fun addCoin(x: Float, y: Float) { items.add(Item(x, y, Pickup.COIN, coinTints[Random.nextInt(coinTints.size)])) }
    private fun addHeart(x: Float, y: Float) { items.add(Item(x, y, Pickup.HEART, 0xFFFF5252.toInt())) }
    private fun addMagic(x: Float, y: Float) { items.add(Item(x, y, Pickup.MAGIC, 0xFF7C4DFF.toInt())) }

    private val coinTiers = floatArrayOf(petSize * 0.25f, maxJump * 0.5f, maxJump * 0.78f)
    private fun jumpTier() = coinTiers[intArrayOf(0, 1, 1, 2, 2)[Random.nextInt(5)]]   // ~80% airborne
    /** Pickup height band. The standing pet's collision circle reaches up to [petSize] above
     *  the ground, so pickups ABOVE petSize require a jump, pickups BELOW it do not. */
    private val pickupFloor get() = petSize * 1.02f                     // just above standing head
    private val pickupCeil  get() = (maxJump + petSize) * 0.7f          // comfortable tap-jump band

    /** Easier mode: 70 % of single pickups spawn on the GROUND (walk-through, no jump needed),
     *  30 % spawn HIGH (a deliberate jump required). Flips the challenge balance so the
     *  typical coin is a freebie and jumping is the occasional bonus reward. */
    private fun airTier(): Float =
        if (Random.nextFloat() < 0.7f) lowWalkTier() else highTier()

    private fun highTier() = pickupFloor + Random.nextFloat() * (pickupCeil - pickupFloor)

    /** Low walk-through: between the ground and the pet's head, grabbable while standing.
     *  Also used by the outer shoulders of a coin-arc so the arc traces a real jump path. */
    private fun lowWalkTier() = petSize * (0.15f + Random.nextFloat() * 0.4f)
    private fun lowTier() = lowWalkTier()

    /** Randomly pick the next feature so the hurdle/coin/pickup sequence never feels patterned. */
    private fun spawnFeature() {
        val x0 = wPx * 1.05f
        when (Random.nextInt(100)) {
            in 0 until 25  -> addHurdle(x0)                                  // single hurdle
            in 25 until 34 -> { addHurdle(x0); addHurdle(x0 + petSize * 2.8f) }  // hurdle combo
            in 34 until 46 -> addCoin(x0, airTier())                         // single coin (jump for it)
            in 46 until 62 -> {                                             // coin arc (jump-shaped)
                val step = petSize * 1.1f
                // Peak sits near the apex (upper band of the jumpable range).
                val peak = pickupFloor + (pickupCeil - pickupFloor) * (0.7f + Random.nextFloat() * 0.3f)
                // Outer coins ride a jittered low tier so each arc has unique shoulders.
                val base = lowTier()
                addCoin(x0, base)
                addCoin(x0 + step, peak)
                addCoin(x0 + step * 2f, base + Random.nextFloat() * (pickupCeil - pickupFloor) * 0.1f)
            }
            in 62 until 72 -> { addHurdle(x0); addCoin(x0 + petSize * 2.0f, airTier()) }      // hurdle + high reward
            in 72 until 82 -> addGroundHazard(x0)                            // bare snake/fire/spike on the ground
            in 82 until 88 -> { addGroundHazard(x0); addCoin(x0 + petSize * 1.9f, airTier()) } // hazard + reward coin
            in 88 until 94 -> addHeart(x0, airTier())                        // health potion (jump for it)
            else           -> addMagic(x0, airTier())                        // 2× magic (jump for it)
        }
    }

    /** Returns which jump this was: 1 = first, 2 = double, 3 = triple, 0 = none (all used / dead). */
    fun jump(): Int {
        if (dead || jumps >= 3) return 0
        vy = when (jumps) { 0 -> jumpV; 1 -> jumpV * 0.9f; else -> jumpV * 0.82f }
        jumps++
        return jumps
    }

    /** True a few times per second while grounded — the composable turns these into dust puffs. */
    fun emitDust(): Boolean {
        if (!grounded || dead) return false
        return dustTimer <= 0f
    }

    fun update(dt: Float) {
        if (dead) return

        vy -= gravity * dt
        jumpY += vy * dt
        if (jumpY <= 0f) { jumpY = 0f; vy = 0f; jumps = 0 }

        speed = (wPx * 0.30f + score * wPx * 0.007f).coerceAtMost(speedMax)   // easy: slow ramp
        bgScroll += speed * dt
        if (boostTimer > 0f) boostTimer -= dt
        if (invuln > 0f) invuln -= dt
        dustTimer -= dt
        if (dustTimer <= 0f) dustTimer = 0.14f

        // Hurdles.
        run {
            val it = hurdles.iterator()
            while (it.hasNext()) {
                val h = it.next()
                h.x -= speed * dt
                if (!h.passed && h.x + h.width < petX) {
                    h.passed = true; score++
                    if (score % 10 == 0) milestones = score / 10
                }
                if (h.x + h.width < -wPx * 0.15f) it.remove()
            }
        }
        // Pickups (coins / hearts / 2× magic).
        run {
            val petCy = groundY - petSize * 0.5f - jumpY
            val it = items.iterator()
            while (it.hasNext()) {
                val s = it.next()
                s.x -= speed * dt
                if (!s.taken) {
                    val sy = groundY - s.y
                    val dx = s.x - petX
                    val dyv = sy - petCy
                    if (dx * dx + dyv * dyv < (petSize * 0.5f) * (petSize * 0.5f)) {
                        s.taken = true; lastPickX = s.x; lastPickY = s.y
                        when (s.kind) {
                            Pickup.COIN  -> { coinsGot += multiplier; lastCoinColor = s.color; coinPings++ }
                            Pickup.HEART -> { if (hearts < 3) hearts++; heartPings++ }
                            Pickup.MAGIC -> {
                                boostTimer = BOOST_SECS
                                // Pick N (10–15) bonus coins for this boost and spread them
                                // evenly across its duration; the first coin fires immediately.
                                boostCoinsRemaining = 10 + Random.nextInt(6)   // 10..15
                                boostCoinInterval = BOOST_SECS / boostCoinsRemaining
                                boostCoinTimer = 0f
                                magicPings++
                            }
                        }
                    }
                }
                if (s.x < -wPx * 0.15f) it.remove()
            }
        }

        // Bonus coin stream while the 2× boost is active: spawn exactly [10, 15] coins across
        // the whole boost. Each coin is a walk-through freebie at the pet's running height.
        if (boostActive && boostCoinsRemaining > 0) {
            boostCoinTimer -= dt
            if (boostCoinTimer <= 0f) {
                addCoin(wPx * 1.05f, lowWalkTier())
                boostCoinsRemaining--
                boostCoinTimer = boostCoinInterval
            }
        } else if (!boostActive) {
            boostCoinTimer = 0f
            boostCoinsRemaining = 0
        }

        // One randomized spawn stream, with varied wide gaps (easy pacing).
        sinceSpawn += speed * dt
        val rightmost = maxOf(hurdles.maxOfOrNull { it.x } ?: -1f, items.maxOfOrNull { it.x } ?: -1f)
        if (sinceSpawn >= nextGap && rightmost < wPx * 0.95f) {
            spawnFeature(); sinceSpawn = 0f
            nextGap = speed * (1.5f + Random.nextFloat() * 1.0f)
        }

        // Collision: a hurdle (or its hazard top) costs one heart; brief immunity follows; 0 = over.
        if (invuln <= 0f) {
            val petHalf = petSize * 0.26f
            val petLeft = petX - petHalf
            val petRight = petX + petHalf
            for (h in hurdles) {
                val overlapX = h.x < petRight && h.x + h.width > petLeft
                if (overlapX && jumpY < clearHeight(h) * 0.92f) {
                    hearts--; hits++; invuln = 1.2f
                    if (hearts <= 0) dead = true
                    break
                }
            }
        }
    }

    companion object { const val BOOST_SECS = 8f }
}

// ───────────────────────── Scenery drawing ─────────────────────────

// ── Themed parallax backdrop ────────────────────────────────────────────────
// Each world gets a scrolling mid-ground layer so the child feels the run as motion.
// Most worlds show mountains; special worlds swap in a planet / reef / cloud banks.

private enum class BackStyle { MOUNTAINS, PLANET, REEF, CLOUDS }

private class Backdrop(
    val style: BackStyle,
    val cFar: Color,         // far layer / planet body
    val cNear: Color,        // near layer / planet shade
    val accent: Color,       // snow cap / ring / bubble highlight
    val haze: Color,         // horizon haze (fades the backdrop base so the runner pops)
    val coinTints: IntArray, // themed coin colours (picked at random per coin)
    val hLow: Float,         // hurdle height range for this theme (fractions of hPx, kept easy)
    val hHigh: Float
)

// Coin colours are chosen to CONTRAST each world's background (warm coins on cool/dark worlds,
// bold cool coins on warm worlds) so they never blend into the scenery.
private fun backdropFor(world: WorldType): Backdrop {
    val haze = world.sky.last()
    return when (world) {
        WorldType.COSMIC    -> Backdrop(BackStyle.PLANET, Color(0xFF7E57C2), Color(0xFF4527A0), Color(0xFF00E5FF), haze,
            intArrayOf(0xFF00E5FF.toInt(), 0xFFFFD740.toInt(), 0xFFFFFFFF.toInt(), 0xFFFF4081.toInt(), 0xFFB2FF59.toInt()), 0.09f, 0.14f)   // vs dark navy
        WorldType.FANTASY   -> Backdrop(BackStyle.PLANET, Color(0xFF8E24AA), Color(0xFF6A1B9A), Color(0xFFFFD54F), haze,
            intArrayOf(0xFFFFD54F.toInt(), 0xFF00E5FF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFF7043.toInt(), 0xFFB2FF59.toInt()), 0.08f, 0.13f)   // vs dark purple
        WorldType.FUTURE    -> Backdrop(BackStyle.PLANET, Color(0xFF1E88E5), Color(0xFF1565C0), Color(0xFF00E5FF), haze,
            intArrayOf(0xFF00E5FF.toInt(), 0xFFFFD740.toInt(), 0xFFFFFFFF.toInt(), 0xFFFF4081.toInt(), 0xFFB2FF59.toInt()), 0.09f, 0.14f)   // vs dark blue
        WorldType.PATTERN   -> Backdrop(BackStyle.PLANET, Color(0xFF26C6DA), Color(0xFF00838F), Color(0xFFF06292), haze,
            intArrayOf(0xFFE91E63.toInt(), 0xFF7C4DFF.toInt(), 0xFFFFC107.toInt(), 0xFF00BCD4.toInt(), 0xFFF44336.toInt()), 0.07f, 0.12f)   // bold vs bright
        WorldType.FESTIVAL  -> Backdrop(BackStyle.PLANET, Color(0xFFEC407A), Color(0xFFAD1457), Color(0xFFFFCA28), haze,
            intArrayOf(0xFFFFD740.toInt(), 0xFF00E5FF.toInt(), 0xFFFFFFFF.toInt(), 0xFFB2FF59.toInt(), 0xFFFF7043.toInt()), 0.08f, 0.13f)   // vs magenta
        WorldType.OCEAN     -> Backdrop(BackStyle.REEF, Color(0xFF00838F), Color(0xFF00695C), Color(0xFFB2EBF2), haze,
            intArrayOf(0xFFFFC107.toInt(), 0xFFFF7043.toInt(), 0xFFFF4081.toInt(), 0xFFFFD740.toInt(), 0xFFF44336.toInt()), 0.08f, 0.125f)  // warm vs teal
        WorldType.SKY       -> Backdrop(BackStyle.CLOUDS, Color(0xFFEAF6FF), Color(0xFFFFFFFF), Color(0xFFBBDEFB), haze,
            intArrayOf(0xFFFFC107.toInt(), 0xFFFF5722.toInt(), 0xFFEC407A.toInt(), 0xFF7C4DFF.toInt(), 0xFFF44336.toInt()), 0.06f, 0.095f)  // warm vs light blue
        WorldType.TOYS      -> Backdrop(BackStyle.CLOUDS, Color(0xFFFFF0F5), Color(0xFFFFFFFF), Color(0xFFFFCDD2), haze,
            intArrayOf(0xFFF44336.toInt(), 0xFF2196F3.toInt(), 0xFFFFC107.toInt(), 0xFF4CAF50.toInt(), 0xFF9C27B0.toInt()), 0.07f, 0.11f)   // bold vs pale
        WorldType.SAFARI    -> Backdrop(BackStyle.MOUNTAINS, Color(0xFF9FB36A), Color(0xFF7C9048), Color(0xFFF6F3E0), haze,
            intArrayOf(0xFFFFC107.toInt(), 0xFFFF8F00.toInt(), 0xFFF4511E.toInt(), 0xFFE53935.toInt(), 0xFFFF4081.toInt()), 0.07f, 0.11f)   // warm vs green
        WorldType.CRITTERS  -> Backdrop(BackStyle.MOUNTAINS, Color(0xFF5C6BC0), Color(0xFF3949AB), Color(0xFFE8EAF6), haze,
            intArrayOf(0xFFFFCA28.toInt(), 0xFFFFD740.toInt(), 0xFFB2FF59.toInt(), 0xFFFF7043.toInt(), 0xFFFF4081.toInt()), 0.07f, 0.11f)   // bright vs indigo
        WorldType.GARDEN    -> Backdrop(BackStyle.MOUNTAINS, Color(0xFF9CCC9F), Color(0xFF66BB6A), Color(0xFFF1FBF1), haze,
            intArrayOf(0xFFFF4081.toInt(), 0xFFFFC107.toInt(), 0xFFFFFFFF.toInt(), 0xFF7C4DFF.toInt(), 0xFFF44336.toInt()), 0.065f, 0.10f)  // pink/gold vs green
        WorldType.FRUITY    -> Backdrop(BackStyle.MOUNTAINS, Color(0xFFAED581), Color(0xFF7CB342), Color(0xFFF6FBE8), haze,
            intArrayOf(0xFFFF5722.toInt(), 0xFFFFC107.toInt(), 0xFFE91E63.toInt(), 0xFFF44336.toInt(), 0xFF7C4DFF.toInt()), 0.07f, 0.11f)   // warm vs green
        WorldType.KITCHEN   -> Backdrop(BackStyle.MOUNTAINS, Color(0xFFF0B27A), Color(0xFFD98E4E), Color(0xFFFFF3E0), haze,
            intArrayOf(0xFFE91E63.toInt(), 0xFF00BCD4.toInt(), 0xFFAB47BC.toInt(), 0xFF2196F3.toInt(), 0xFF4CAF50.toInt()), 0.07f, 0.115f)  // cool pop vs cream
        WorldType.DINO      -> Backdrop(BackStyle.MOUNTAINS, Color(0xFF9E9D5A), Color(0xFF6E7B3E), Color(0xFFF4F4E0), haze,
            intArrayOf(0xFFFF6F00.toInt(), 0xFFFFCA28.toInt(), 0xFFE53935.toInt(), 0xFFFF4081.toInt(), 0xFF00E5FF.toInt()), 0.085f, 0.135f) // warm vs olive
        WorldType.SPORTS    -> Backdrop(BackStyle.MOUNTAINS, Color(0xFF81C784), Color(0xFF4CAF50), Color(0xFFF1F8E9), haze,
            intArrayOf(0xFFFFD740.toInt(), 0xFFFFFFFF.toInt(), 0xFFF44336.toInt(), 0xFF2196F3.toInt(), 0xFFFF7043.toInt()), 0.07f, 0.115f)  // gold/red vs green
        WorldType.CHIBI     -> Backdrop(BackStyle.MOUNTAINS, Color(0xFFCBA6E0), Color(0xFFA678C0), Color(0xFFF7EEFC), haze,
            intArrayOf(0xFFFFD740.toInt(), 0xFFFF4081.toInt(), 0xFF00E5FF.toInt(), 0xFFFF7043.toInt(), 0xFF69F0AE.toInt()), 0.065f, 0.10f)  // vs lavender
        else                -> Backdrop(BackStyle.MOUNTAINS, Color(0xFFA7B0D6), Color(0xFF8893C2), Color(0xFFF8FAFF), haze,
            intArrayOf(0xFFFFC107.toInt(), 0xFFFF7043.toInt(), 0xFFE91E63.toInt(), 0xFF00E5FF.toInt(), 0xFF7C4DFF.toInt()), 0.075f, 0.11f)
    }
}

// Each theme gets its own obstacle shape so hurdles feel part of the world.
private enum class HurdleStyle { POST, ROCK, ASTEROID, FIRE }

private fun hurdleStyleFor(world: WorldType): HurdleStyle = when (world) {
    WorldType.FANTASY, WorldType.FESTIVAL, WorldType.CRITTERS -> HurdleStyle.FIRE        // dark/magical worlds
    WorldType.COSMIC, WorldType.FUTURE, WorldType.PATTERN     -> HurdleStyle.ASTEROID    // space rocks
    WorldType.OCEAN, WorldType.NATURE, WorldType.DINO, WorldType.WHEELS -> HurdleStyle.ROCK
    else -> HurdleStyle.POST
}

private fun DrawScope.drawBackdrop(b: Backdrop, scroll: Float, groundY: Float, w: Float) {
    when (b.style) {
        BackStyle.MOUNTAINS -> drawMountainRange(scroll, groundY, w, b.cFar, b.cNear, b.accent)
        BackStyle.PLANET    -> drawPlanetScape(scroll, groundY, w, b.cFar, b.cNear, b.accent)
        BackStyle.REEF      -> drawReef(scroll, groundY, w, b.cFar, b.cNear, b.accent)
        BackStyle.CLOUDS    -> drawCloudBanks(scroll, groundY, w, b.cFar, b.cNear)
    }
    // Atmospheric haze: fade the backdrop's base into the horizon so foreground reads clearly.
    val hazeTop = groundY - size.height * 0.24f
    drawRect(
        Brush.verticalGradient(listOf(Color.Transparent, b.haze.copy(alpha = 0.55f)), startY = hazeTop, endY = groundY),
        topLeft = Offset(0f, hazeTop), size = Size(w, groundY - hazeTop)
    )
}

/** Two tiling layers of snow-capped peaks at different parallax speeds. */
private fun DrawScope.drawMountainRange(scroll: Float, groundY: Float, w: Float, far: Color, near: Color, snow: Color) {
    fun peak(cx: Float, peakY: Float, halfW: Float, body: Color, cap: Color) {
        val base = groundY + 4f
        val total = base - peakY
        drawPath(Path().apply { moveTo(cx - halfW, base); lineTo(cx, peakY); lineTo(cx + halfW, base); close() }, body)
        val capDrop = total * 0.24f
        val capHalf = halfW * (capDrop / total)
        val capY = peakY + capDrop
        drawPath(Path().apply {
            moveTo(cx - capHalf, capY); lineTo(cx, peakY); lineTo(cx + capHalf, capY)
            lineTo(cx + capHalf * 0.35f, capY + capDrop * 0.45f)
            lineTo(cx - capHalf * 0.1f, capY + capDrop * 0.2f); close()
        }, cap)
    }
    fun layer(period: Float, parallax: Float, peakH: Float, body: Color, cap: Color, half: Float, phase: Float) {
        val off = (scroll * parallax + phase) % period
        var x = -off - period
        while (x < w + period) { peak(x + period * 0.5f, groundY - peakH, period * half, body, cap); x += period }
    }
    layer(w * 0.98f, 0.12f, size.height * 0.40f, far.copy(alpha = 0.92f), snow.copy(alpha = 0.85f), 0.34f, w * 0.4f)
    layer(w * 0.70f, 0.22f, size.height * 0.52f, near, snow, 0.32f, 0f)
}

/** A big ringed planet drifting slowly past, with a faster little moon for depth. */
private fun DrawScope.drawPlanetScape(scroll: Float, groundY: Float, w: Float, planet: Color, shade: Color, ring: Color) {
    val h = size.height
    // Little moon — faster parallax.
    run {
        val period = w * 1.4f
        var x = w * 0.78f - (scroll * 0.30f) % period
        while (x < -period) x += period
        val cy = groundY - h * 0.44f
        val r = h * 0.09f
        drawCircle(ring.copy(alpha = 0.18f), r * 1.4f, Offset(x, cy))
        drawCircle(shade, r, Offset(x, cy))
        drawCircle(Color.White.copy(alpha = 0.25f), r * 0.38f, Offset(x - r * 0.35f, cy - r * 0.35f))
    }
    // Hero planet — slow parallax, large, with a ring.
    run {
        val period = w * 2.4f
        var cx = w * 0.58f - (scroll * 0.14f) % period
        while (cx < -period * 0.5f) cx += period
        val cy = groundY - h * 0.08f
        val r = h * 0.40f
        drawCircle(ring.copy(alpha = 0.16f), r * 1.18f, Offset(cx, cy))
        drawCircle(planet, r, Offset(cx, cy))
        drawCircle(shade.copy(alpha = 0.5f), r, Offset(cx + r * 0.3f, cy + r * 0.12f))   // night side
        drawCircle(shade.copy(alpha = 0.45f), r * 0.16f, Offset(cx - r * 0.32f, cy - r * 0.2f))
        drawCircle(shade.copy(alpha = 0.35f), r * 0.1f, Offset(cx + r * 0.1f, cy - r * 0.34f))
        rotate(-20f, Offset(cx, cy)) {
            drawOval(ring.copy(alpha = 0.8f), topLeft = Offset(cx - r * 1.7f, cy - r * 0.28f), size = Size(r * 3.4f, r * 0.56f), style = Stroke(width = r * 0.1f))
        }
    }
}

/** Rounded coral mounds + a few drifting bubbles — an underwater horizon. */
private fun DrawScope.drawReef(scroll: Float, groundY: Float, w: Float, far: Color, near: Color, bubble: Color) {
    fun mounds(period: Float, parallax: Float, rise: Float, body: Color) {
        val off = (scroll * parallax) % period
        var x = -off - period
        while (x < w + period) {
            drawCircle(body, period * 0.6f, Offset(x + period * 0.5f, groundY + period * 0.6f - rise)); x += period
        }
    }
    mounds(w * 0.92f, 0.12f, size.height * 0.26f, far)
    mounds(w * 0.60f, 0.22f, size.height * 0.18f, near)
    val period = w + 80f
    for (i in 0 until 7) {
        var x = w * (i / 7f) - (scroll * 0.22f) % period
        x = ((x % period) + period) % period
        val y = groundY - size.height * (0.14f + 0.14f * ((i * 3) % 5) / 5f)
        drawCircle(bubble.copy(alpha = 0.22f), 10f + (i % 3) * 3f, Offset(x, y))
        drawCircle(bubble.copy(alpha = 0.5f), 5f + (i % 3) * 3f, Offset(x, y))
    }
}

/** Big fluffy cloud banks sitting on the horizon. */
private fun DrawScope.drawCloudBanks(scroll: Float, groundY: Float, w: Float, c1: Color, c2: Color) {
    fun bank(period: Float, parallax: Float, rise: Float, body: Color) {
        val off = (scroll * parallax) % period
        var x = -off - period
        while (x < w + period) {
            val cx = x + period * 0.5f
            val cy = groundY - rise
            val r = period * 0.33f
            drawRect(body, topLeft = Offset(cx - period * 0.5f, cy), size = Size(period, groundY - cy + 6f))
            drawCircle(body, r * 0.8f, Offset(cx - r, cy + r * 0.25f))
            drawCircle(body, r, Offset(cx, cy))
            drawCircle(body, r * 0.8f, Offset(cx + r, cy + r * 0.25f))
            x += period
        }
    }
    bank(w * 0.95f, 0.12f, size.height * 0.16f, c1)
    bank(w * 0.66f, 0.22f, size.height * 0.10f, c2)
}

/** Dispatch to the theme's obstacle shape, then stack any hazard on top. */
private fun DrawScope.drawHurdle(style: HurdleStyle, x: Float, width: Float, height: Float, hazard: HurdleGame.Hazard, groundY: Float, t: Float, accent: Color) {
    when (style) {
        HurdleStyle.POST     -> drawPost(x, width, height, groundY)
        HurdleStyle.ROCK     -> drawRock(x, width, height, groundY, Color(0xFF9E9E9E), Color(0xFF616161), accent, false)
        HurdleStyle.ASTEROID -> drawRock(x, width, height, groundY, Color(0xFF8475A8), Color(0xFF4A3F66), accent, true)
        HurdleStyle.FIRE     -> drawFire(x, width, height, groundY, t)
    }
    if (hazard != HurdleGame.Hazard.NONE) drawHazard(hazard, x, width, groundY - height, height * 0.4f, t)
}

/** A fire / spike / snake standing alone on the ground — a jumpable obstacle (costs a heart on touch). */
private fun DrawScope.drawGroundHazard(hazard: HurdleGame.Hazard, x: Float, width: Float, height: Float, groundY: Float, t: Float) {
    drawOval(Color.Black.copy(alpha = 0.18f), topLeft = Offset(x - width * 0.1f, groundY - 3f), size = Size(width * 1.2f, width * 0.32f))
    drawHazard(hazard, x, width, groundY, height, t)
}

/** Fire / spike / snake sitting on top of a hurdle — touching it costs a heart. */
private fun DrawScope.drawHazard(hazard: HurdleGame.Hazard, x: Float, width: Float, hurdleTop: Float, hh: Float, t: Float) {
    val cx = x + width / 2f
    when (hazard) {
        HurdleGame.Hazard.FIRE -> {
            val f = sin(t * 13f + x * 0.06f)
            drawCircle(Color(0x44FF7043), width * 0.7f, Offset(cx, hurdleTop - hh * 0.3f))
            fun flame(scale: Float, c: Color, sway: Float) {
                val w2 = width * 0.42f * scale
                val tipY = hurdleTop - hh * scale * (1f + 0.08f * f)
                drawPath(Path().apply {
                    moveTo(cx - w2, hurdleTop)
                    cubicTo(cx - w2, hurdleTop - hh * 0.5f * scale, cx - w2 * 0.2f + sway, tipY + hh * 0.25f * scale, cx + sway * 0.6f, tipY)
                    cubicTo(cx + w2 * 0.2f + sway, tipY - hh * 0.0f, cx + w2, hurdleTop - hh * 0.5f * scale, cx + w2, hurdleTop)
                    close()
                }, c)
            }
            flame(1f, Color(0xFFFF5722), f * width * 0.08f)
            flame(0.62f, Color(0xFFFFB300), f * width * 0.05f)
            flame(0.3f, Color(0xFFFFF176), f * width * 0.03f)
        }
        HurdleGame.Hazard.SPIKE -> {
            val n = 3
            val sw = width / n
            for (i in 0 until n) {
                val sx = x + i * sw
                drawPath(Path().apply {
                    moveTo(sx, hurdleTop); lineTo(sx + sw * 0.5f, hurdleTop - hh); lineTo(sx + sw, hurdleTop); close()
                }, Color(0xFFB0BEC5))
                drawPath(Path().apply {
                    moveTo(sx + sw * 0.5f, hurdleTop - hh); lineTo(sx + sw, hurdleTop); lineTo(sx + sw * 0.72f, hurdleTop); close()
                }, Color(0xFF78909C))
            }
            drawRect(Color(0xFF546E7A), topLeft = Offset(x, hurdleTop - hh * 0.1f), size = Size(width, hh * 0.12f))
        }
        HurdleGame.Hazard.SNAKE -> {
            val wobble = sin(t * 6f + x * 0.05f) * hh * 0.12f
            val body = Color(0xFF66BB6A)
            val headC = Offset(cx + width * 0.1f + wobble, hurdleTop - hh * 0.72f)
            // coiled body
            drawPath(Path().apply {
                moveTo(x + width * 0.1f, hurdleTop)
                cubicTo(x - width * 0.1f, hurdleTop - hh * 0.5f, x + width * 0.5f, hurdleTop - hh * 0.4f, cx, hurdleTop - hh * 0.5f)
                cubicTo(x + width * 1.1f, hurdleTop - hh * 0.6f, headC.x, hurdleTop - hh * 0.2f, headC.x, headC.y)
            }, Color.Transparent, style = Stroke(width = hh * 0.32f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            drawPath(Path().apply {
                moveTo(x + width * 0.1f, hurdleTop)
                cubicTo(x - width * 0.1f, hurdleTop - hh * 0.5f, x + width * 0.5f, hurdleTop - hh * 0.4f, cx, hurdleTop - hh * 0.5f)
                cubicTo(x + width * 1.1f, hurdleTop - hh * 0.6f, headC.x, hurdleTop - hh * 0.2f, headC.x, headC.y)
            }, body, style = Stroke(width = hh * 0.3f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            // head + eye + tongue
            drawCircle(body, hh * 0.24f, headC)
            drawCircle(Color.White, hh * 0.07f, Offset(headC.x + hh * 0.08f, headC.y - hh * 0.06f))
            drawCircle(Color.Black, hh * 0.035f, Offset(headC.x + hh * 0.1f, headC.y - hh * 0.06f))
            drawLine(Color(0xFFE53935), headC + Offset(hh * 0.22f, 0f), headC + Offset(hh * 0.42f, 0f), 3f)
        }
        HurdleGame.Hazard.NONE -> {}
    }
}

/** A red health heart (collectible) with a shine and a gentle pulse. */
private fun DrawScope.drawHeart(center: Offset, radius: Float, t: Float) {
    val s = radius * (1f + 0.07f * sin(t * 5f))
    val cx = center.x; val cy = center.y
    val p = Path().apply {
        moveTo(cx, cy + s * 0.7f)
        cubicTo(cx - s * 1.0f, cy + s * 0.08f, cx - s * 0.72f, cy - s * 0.72f, cx, cy - s * 0.28f)
        cubicTo(cx + s * 0.72f, cy - s * 0.72f, cx + s * 1.0f, cy + s * 0.08f, cx, cy + s * 0.7f)
        close()
    }
    drawCircle(Color(0x33FF5252), s * 1.4f, center)                       // soft glow (so it reads as a pickup)
    drawPath(p, Color(0xFFFF5252))
    drawPath(p, Color(0x55B71C1C), style = Stroke(width = radius * 0.1f))  // outline
    drawCircle(Color.White.copy(alpha = 0.7f), s * 0.2f, Offset(cx - s * 0.3f, cy - s * 0.22f))  // shine
}

/** A 2× magic gem: purple body + gold rim + sparkles + a "2×" label. */
private fun DrawScope.drawMagic(center: Offset, radius: Float, t: Float, measurer: androidx.compose.ui.text.TextMeasurer) {
    val r = radius * (1f + 0.08f * sin(t * 4f))
    drawCircle(Color(0x557C4DFF), r * 1.5f, center)                 // magic glow
    drawCircle(Color(0xFF7C4DFF), r, center)                        // gem body
    drawCircle(Color(0xFFFFD740), r, center, style = Stroke(width = r * 0.14f))  // gold rim
    drawCircle(Color.White, r * 0.08f, Offset(center.x + r * 0.55f, center.y - r * 0.5f))
    drawCircle(Color.White, r * 0.06f, Offset(center.x - r * 0.5f, center.y + r * 0.45f))
    val layout = measurer.measure("2×", style = TextStyle(color = Color.White, fontWeight = FontWeight.Black, fontSize = (r * 0.95f).toSp()))
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

/** A bold wooden post: outlined rounded bar + warning stripe + ground shadow. */
private fun DrawScope.drawPost(x: Float, width: Float, height: Float, groundY: Float) {
    val top = groundY - height
    val cr = CornerRadius(width * 0.3f, width * 0.3f)
    drawOval(Color.Black.copy(alpha = 0.18f), topLeft = Offset(x - width * 0.3f, groundY - 3f), size = Size(width * 1.6f, width * 0.5f))
    drawRoundRect(Color(0xFF6D4C41), topLeft = Offset(x, top), size = Size(width, height), cornerRadius = cr)
    drawRect(Color(0xFFFFCA28), topLeft = Offset(x, top + height * 0.2f), size = Size(width, height * 0.14f))
    drawRoundRect(Color.White.copy(alpha = 0.22f), topLeft = Offset(x, top), size = Size(width, height * 0.16f), cornerRadius = cr)
    drawRoundRect(Color.Black.copy(alpha = 0.33f), topLeft = Offset(x, top), size = Size(width, height), cornerRadius = cr, style = Stroke(width = 3f))
}

/** A lumpy rock (grey) or space asteroid (tinted, with a faint glow + extra craters). */
private fun DrawScope.drawRock(x: Float, width: Float, height: Float, groundY: Float, body: Color, shade: Color, glow: Color, asteroid: Boolean) {
    val top = groundY - height
    val cx = x + width / 2f
    drawOval(Color.Black.copy(alpha = 0.18f), topLeft = Offset(cx - width * 0.55f, groundY - 3f), size = Size(width * 1.1f, width * 0.3f))
    if (asteroid) drawCircle(glow.copy(alpha = 0.2f), width * 0.72f, Offset(cx, top + height * 0.5f))
    // Lumpy body from an ellipse plus a few bumps.
    drawOval(body, topLeft = Offset(x, top + height * 0.08f), size = Size(width, height * 0.92f))
    drawCircle(body, height * 0.3f, Offset(cx - width * 0.2f, top + height * 0.32f))
    drawCircle(body, height * 0.24f, Offset(cx + width * 0.26f, top + height * 0.42f))
    drawCircle(body, height * 0.26f, Offset(cx, top + height * 0.18f))
    // Shaded underside + craters/spots.
    drawOval(shade.copy(alpha = 0.5f), topLeft = Offset(x + width * 0.12f, top + height * 0.56f), size = Size(width * 0.76f, height * 0.4f))
    drawCircle(shade, height * 0.12f, Offset(cx - width * 0.12f, top + height * 0.46f))
    drawCircle(shade, height * 0.08f, Offset(cx + width * 0.18f, top + height * 0.6f))
    if (asteroid) {
        drawCircle(shade, height * 0.07f, Offset(cx + width * 0.02f, top + height * 0.3f))
        drawCircle(glow.copy(alpha = 0.6f), height * 0.05f, Offset(cx - width * 0.24f, top + height * 0.26f))
    }
}

/** A flickering flame of layered colours — size comes from the (randomised) hurdle height. */
private fun DrawScope.drawFire(x: Float, width: Float, height: Float, groundY: Float, t: Float) {
    val cx = x + width / 2f
    val base = groundY
    val f1 = sin(t * 11f + x * 0.05f)
    val f2 = sin(t * 7f + x * 0.03f)
    drawOval(Color.Black.copy(alpha = 0.16f), topLeft = Offset(cx - width * 0.5f, base - 4f), size = Size(width, width * 0.3f))
    drawCircle(Color(0x44FF7043), width * 0.7f, Offset(cx, base - height * 0.3f))   // ember glow
    fun flame(scale: Float, c: Color, sway: Float) {
        val w2 = width * 0.5f * scale
        val tipY = base - height * scale * (1f + 0.06f * f1)
        val p = Path().apply {
            moveTo(cx - w2, base)
            cubicTo(cx - w2, base - height * 0.45f * scale, cx - w2 * 0.2f + sway, tipY + height * 0.25f * scale, cx + sway * 0.6f, tipY)
            cubicTo(cx + w2 * 0.2f + sway, tipY + height * 0.25f * scale, cx + w2, base - height * 0.45f * scale, cx + w2, base)
            close()
        }
        drawPath(p, c)
    }
    flame(1f, Color(0xFFFF5722), f1 * width * 0.1f)       // outer
    flame(0.72f, Color(0xFFFF9800), f2 * width * 0.08f)   // mid
    flame(0.44f, Color(0xFFFFEB3B), f1 * width * 0.05f)   // inner
    flame(0.2f, Color(0xFFFFF9C4), f2 * width * 0.03f)    // core
}

/** A solid coin (no glow, no star) that spins — its width squashes to fake a rotation. */
private fun DrawScope.drawCoin(center: Offset, radius: Float, color: Color, spin: Float) {
    val w = abs(cos(spin)).coerceAtLeast(0.2f)        // 1 = face-on, ~0.2 = edge-on
    val rx = radius * w
    val rim = lerp(color, Color.Black, 0.3f)
    val face = lerp(color, Color.White, 0.16f)
    val shine = lerp(color, Color.White, 0.65f)
    fun disc(c: Color, hr: Float, vr: Float) = drawOval(c, topLeft = Offset(center.x - hr, center.y - vr), size = Size(hr * 2f, vr * 2f))
    disc(rim, rx, radius)                   // rim
    disc(face, rx * 0.74f, radius * 0.74f)  // inner face
    drawOval(shine.copy(alpha = 0.75f), topLeft = Offset(center.x - rx * 0.52f, center.y - radius * 0.52f), size = Size(rx * 0.5f, radius * 0.4f))  // shine streak
}

/** Small solid coin chip for the HUD / game-over summary (no star). */
@Composable
private fun CoinIcon(color: Color, modifier: Modifier) {
    Box(modifier.background(color, CircleShape).border(2.dp, lerp(color, Color.White, 0.5f), CircleShape))
}

// ───────────────────────── Game over ─────────────────────────

@Composable
private fun GameOverCard(
    pet: PetType?,
    score: Int,
    best: Int,
    priorBest: Int,
    isNewBest: Boolean,
    onRetry: () -> Unit,
    onChangePet: () -> Unit,
    onHome: () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0x66000000))) {
        val isPhone = maxHeight < 500.dp

        if (isPhone) {
            // ── Phone: square card — title top, pet left, score+buttons right ──
            val cardSide = maxHeight * 0.90f

            // Pet-themed gradient background — mirrors petPalette from PetCornerScreen
            val petCardColors = listOf(
                Color(0xFFEF5350) to Color(0xFFB71C1C),
                Color(0xFF66BB6A) to Color(0xFF1B5E20),
                Color(0xFF26C6DA) to Color(0xFF006064),
                Color(0xFF42A5F5) to Color(0xFF0D47A1),
                Color(0xFF7E57C2) to Color(0xFF311B92),
                Color(0xFFEC407A) to Color(0xFF880E4F),
                Color(0xFF26A69A) to Color(0xFF004D40),
                Color(0xFF9CCC65) to Color(0xFF33691E),
                Color(0xFFBA68C8) to Color(0xFF4A148C),
                Color(0xFF4FC3F7) to Color(0xFF01579B),
                Color(0xFFF06292) to Color(0xFF880E4F),
                Color(0xFFAED581) to Color(0xFF33691E),
                Color(0xFFFF8A80) to Color(0xFFB71C1C),
            )
            val petIdx = (pet?.ordinal ?: 0) % petCardColors.size
            val (cardTopRaw, cardBotRaw) = petCardColors[petIdx]
            val cardTopColor = cardTopRaw.copy(alpha = 0.18f)
            val cardBotColor = cardBotRaw.copy(alpha = 0.12f)

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                shadowElevation = 12.dp,
                modifier = Modifier.align(Alignment.Center).size(cardSide)
            ) {
                val titleText = when {
                    isNewBest && score > 0 -> "New best!"
                    score >= 60 -> "Amazing!"
                    score >= 20 -> "Nice run!"
                    score > 0  -> "Good try!"
                    else       -> "Try again!"
                }
                Box(Modifier.fillMaxSize()
                    .background(Color.White)
                    .background(Brush.verticalGradient(listOf(cardTopColor, cardBotColor)))
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                    // Title — centred, +30% font, padding on all sides
                    Text(titleText, fontSize = 31.sp, fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                        color = if (isNewBest && score > 0) Color(0xFFFF6F00) else Color(0xFF37474F))

                    // Pet LEFT (+30% weight) + score RIGHT
                    Row(
                        Modifier.fillMaxWidth().weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Left: pet art — weight bumped to 0.57f for +30% size
                        Box(Modifier.weight(0.57f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            if (pet != null) PetArt(pet, Modifier.fillMaxSize(1.0f), alive = true)
                        }
                        // Right: score + best centred
                        Column(
                            Modifier.weight(0.43f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Stars row above score — 25sp (20sp * 1.25), horizontal
                            if (isNewBest && score > 0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("⭐", fontSize = 25.sp)
                                    Text("⭐", fontSize = 25.sp)
                                    Text("⭐", fontSize = 25.sp)
                                }
                            }
                            // Score number
                            Text("$score", fontSize = 58.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF7043))
                            Text("score", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF546E7A))
                            Spacer(Modifier.height(4.dp))
                            if (isNewBest && score > 0)
                                Text("Best: $best", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF6F00))
                            else
                                Text("Best  $best", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF546E7A))
                        }
                    }

                    // Buttons — 75% width (−25% size), centred, square icon-only
                    Row(
                        Modifier.fillMaxWidth(0.75f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for ((bg, ic, act) in listOf(
                            Triple(Color(0xFF43A047), Icons.Filled.Home,    onHome      as () -> Unit),
                            Triple(Color(0xFFFF7043), Icons.Filled.Pets,    onChangePet as () -> Unit),
                            Triple(Color(0xFF1976D2), Icons.Filled.Refresh, onRetry     as () -> Unit)
                        )) {
                            Box(
                                Modifier.weight(1f).aspectRatio(1f)
                                    .bouncyClickable(onClick = act)
                                    .shadow(3.dp, RoundedCornerShape(14.dp))
                                    .background(bg, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(ic, null, tint = Color.White, modifier = Modifier.fillMaxSize(0.52f))
                            }
                        }
                    }
                    } // end Column
                } // end gradient Box
            }
        } else {
            // ── Tablet: original layout ───────────────────────────────────
            Box(
                Modifier.align(Alignment.TopEnd).padding(18.dp).size(52.dp)
                    .bouncyClickable(onClick = onHome).background(Color(0xF2FFFFFF), CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Close, "Close", tint = Color(0xFF455A64), modifier = Modifier.size(30.dp)) }

            Surface(shape = RoundedCornerShape(32.dp), color = Color.White, shadowElevation = 12.dp,
                modifier = Modifier.align(Alignment.Center).fillMaxWidth(0.72f)) {
                Column(
                    Modifier.padding(horizontal = 32.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val title = when {
                        isNewBest && score > 0 -> "🎉 New best! 🎉"
                        score >= 60 -> "Amazing run! 🌟"
                        score >= 20 -> "Nice run!"
                        score > 0  -> "Good try!"
                        else       -> "Oops — try again!"
                    }
                    if (pet != null) PetArt(pet, Modifier.size(150.dp))
                    Text(title, fontSize = 30.sp, fontWeight = FontWeight.Black,
                        color = if (isNewBest && score > 0) Color(0xFFFF6F00) else Color(0xFF37474F))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$score", fontSize = 48.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF7043))
                        Text("score", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF546E7A))
                    }
                    if (isNewBest && score > 0)
                        Text("⭐ Best score: $best ⭐", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF6F00))
                    else
                        Text("Best  $best", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF546E7A))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 6.dp)) {
                        PillButton("Home",       Color(0xFF90A4AE), Icons.Filled.Home,          onHome)
                        PillButton("Change pet", Color(0xFFAB47BC), Icons.Filled.DirectionsRun, onChangePet)
                        PillButton("Run again",  Color(0xFF43A047), Icons.Filled.Refresh,       onRetry)
                    }
                }
            }
        }
    }
}

@Composable
private fun PillButton(label: String, color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.bouncyClickable(onClick = onClick).background(color, RoundedCornerShape(28.dp))
            .border(2.dp, Color.White, RoundedCornerShape(28.dp)).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color.White)
    }
}
