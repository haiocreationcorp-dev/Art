package com.tinypalette.app.ui.map

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinypalette.app.R
import com.tinypalette.app.core.audio.GameAudio
import com.tinypalette.app.core.audio.UiSfx
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.ArtStore
import com.tinypalette.app.data.model.Level
import com.tinypalette.app.data.pets.PetType
import com.tinypalette.app.ui.art.CoverReference
import com.tinypalette.app.ui.art.PaintedThumbnail
import com.tinypalette.app.ui.fx.AmbientScene
import com.tinypalette.app.ui.fx.SoundToggle
import com.tinypalette.app.ui.fx.bouncyClickable
import com.tinypalette.app.ui.fx.rememberClock
import com.tinypalette.app.ui.mascot.BobbingStar
import com.tinypalette.app.ui.pets.PetArt
import kotlinx.coroutines.launch
import kotlin.math.sin

/** Vibrant card colors — each level in a world gets its own color.
 *  Yellow, amber and orange hues are intentionally excluded (they wash out the page tiles). */
private val cardPalette = listOf(
    Color(0xFFEF5350) to Color(0xFFB71C1C),  // red
    Color(0xFF66BB6A) to Color(0xFF1B5E20),  // green
    Color(0xFF26C6DA) to Color(0xFF006064),  // cyan
    Color(0xFF42A5F5) to Color(0xFF0D47A1),  // blue
    Color(0xFF7E57C2) to Color(0xFF311B92),  // deep purple
    Color(0xFFEC407A) to Color(0xFF880E4F),  // pink
    Color(0xFF26A69A) to Color(0xFF004D40),  // teal
    Color(0xFF9CCC65) to Color(0xFF33691E),  // lime
    Color(0xFF4DB6AC) to Color(0xFF00695C),  // teal 2
    Color(0xFFBA68C8) to Color(0xFF4A148C),  // purple
    Color(0xFF4FC3F7) to Color(0xFF01579B),  // light blue
    Color(0xFFF06292) to Color(0xFF880E4F),  // light pink
    Color(0xFFAED581) to Color(0xFF33691E),  // light green
    Color(0xFF80CBC4) to Color(0xFF004D40),  // light teal
    Color(0xFFCE93D8) to Color(0xFF4A148C),  // light purple
    Color(0xFFFF8A80) to Color(0xFFB71C1C),  // light red
    Color(0xFF80DEEA) to Color(0xFF006064),  // light cyan
    Color(0xFF90CAF9) to Color(0xFF0D47A1),  // pale blue
    Color(0xFFA5D6A7) to Color(0xFF1B5E20),  // pale green
)

/** The picture (by its stage number) chosen to represent each world on the shelf cover. Worlds not
 *  listed here fall back to their first picture. */
private val worldCoverStage: Map<WorldType, Int> = mapOf(
    WorldType.SAFARI to 9,    // Little Fox
    WorldType.CRITTERS to 3,  // Sleepy Snail
    WorldType.KITCHEN to 2,   // Cupcake
    WorldType.CHIBI to 6,     // Piglet
    WorldType.SPORTS to 4,    // Table Tennis
)

/** The level shown on [world]'s shelf cover: its chosen cover picture, else its first picture. */
private fun coverLevelOf(levels: List<Level>, world: WorldType): Level? =
    worldCoverStage[world]?.let { s -> levels.firstOrNull { it.world == world && it.stage == s } }
        ?: levels.firstOrNull { it.world == world }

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

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun WorldMapScreen(
    state: MapState,
    store: ArtStore,
    onSelectWorld: (WorldType) -> Unit,
    onSelectLevel: (Level) -> Unit,
    onOpenDoodle: () -> Unit,
    onOpenPets: () -> Unit,
    onOpenGame: () -> Unit = {},
    onToggleSound: () -> Unit,
    onOpenParent: () -> Unit,
    onExit: () -> Unit = {},
    // Resume state: which book (world) to reopen and which page (level) to scroll to when the child
    // steps back here from a picture. [resumeKey] bumps on every such return so we re-apply it.
    initialOpenWorld: WorldType? = null,
    focusLevelId: Int? = null,
    resumeKey: Int = 0
) {
    val shownStars = remember { Animatable(state.totalStars.toFloat()) }
    LaunchedEffect(state.totalStars) { shownStars.animateTo(state.totalStars.toFloat(), tween(900)) }

    // null = bookshelf view, non-null = inside a world
    var openWorld by remember { mutableStateOf(initialOpenWorld) }
    // Shows a "Are you sure to quit?" confirmation before the red close button exits the app.
    var showExitConfirm by remember { mutableStateOf(false) }
    // Which book to centre in the shelf (the one we last had open).
    var shelfFocusWorld by remember { mutableStateOf(initialOpenWorld) }
    // Re-apply the resume target whenever we come back from a picture (even if this screen's state
    // was kept alive by the screen-switch animation).
    LaunchedEffect(resumeKey) {
        openWorld = initialOpenWorld
        shelfFocusWorld = initialOpenWorld
    }

    // Hardware back: a page list steps out to the book shelf; the shelf itself exits the app.
    BackHandler {
        if (openWorld != null) { shelfFocusWorld = openWorld; openWorld = null } else onExit()
    }

    Box(Modifier.fillMaxSize()) {
        AmbientScene(openWorld ?: state.world)

        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {

            // ── Top bar ──────────────────────────────────────────────────────────
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Back button when inside a world — remember the book so the shelf lands on it.
                if (openWorld != null) {
                    Box(
                        Modifier.size(52.dp).bouncyClickable(sound = UiSfx.CLOSE) { shelfFocusWorld = openWorld; openWorld = null }
                            .shadow(4.dp, CircleShape).background(Color(0xFFFFB300), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(28.dp)) }
                }

                // Title chip — inside a world it takes the world's banner colour; on the home shelf it
                // mirrors the TotoPaint logo (yellow background, blue "Toto", orange "Paint").
                Surface(shape = RoundedCornerShape(26.dp), color = openWorld?.bannerColor ?: Color(0xFFFFF176), shadowElevation = 8.dp) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (openWorld != null) {
                            Text(openWorld!!.title, fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
                        } else {
                            // Logo wordmark: the TotoPaint glossy logo image (blue "Toto" + orange
                            // "Paint" with its own dark outline), sitting on the yellow chip.
                            val outlineNavy = Color(0xFF14264F)
                            Image(
                                painter = painterResource(R.drawable.logo_totopaint),
                                contentDescription = "TotoPaint",
                                modifier = Modifier.height(34.dp).aspectRatio(3.745f),
                                contentScale = ContentScale.Fit
                            )
                            BobbingStar(filled = true, sizeDp = 30.dp, outline = outlineNavy)
                            Text("${shownStars.value.toInt()}", fontSize = 24.sp, fontWeight = FontWeight.Black, color = outlineNavy)
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                GameButton(onOpenGame)
                PetsButton(state.petsEarned, onOpenPets)
                DoodleButton(onOpenDoodle)
                SoundToggle(state.soundOn, onToggleSound)
                // Grown-ups (shield) button temporarily disabled — re-enable to expose the parent gate:
                // Box(
                //     Modifier.size(52.dp).bouncyClickable(onClick = onOpenParent).shadow(4.dp, CircleShape).background(Color(0xFF5C6BC0), CircleShape),
                //     contentAlignment = Alignment.Center
                // ) { Icon(Icons.Filled.Shield, "Grown-ups", tint = Color.White, modifier = Modifier.size(28.dp)) }
                // Red cross: exit the app from home. Only visible on the book shelf (not when
                // inside a world's page list), and tapping it asks "Are you sure to quit?" first.
                if (openWorld == null) {
                    Box(
                        Modifier.size(52.dp).bouncyClickable(sound = UiSfx.CANCEL, onClick = { showExitConfirm = true })
                            .shadow(4.dp, CircleShape).background(Color(0xFFE53935), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Filled.Close, "Exit app", tint = Color.White, modifier = Modifier.size(30.dp)) }
                }
            }

            // ── Main content ─────────────────────────────────────────────────────
            AnimatedContent(
                targetState = openWorld,
                transitionSpec = {
                    (fadeIn(tween(280)) + scaleIn(tween(280), initialScale = 0.92f)) togetherWith
                        (fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 1.06f))
                },
                label = "map_content",
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { world ->
                if (world == null) {
                    // ── Bookshelf: 20 worlds, 4 visible at a time ─────────────
                    BookShelf(
                        state = state,
                        store = store,
                        focusWorld = shelfFocusWorld,
                        onOpenWorld = { w ->
                            shelfFocusWorld = w
                            openWorld = w
                            onSelectWorld(w)
                        }
                    )
                } else {
                    // ── Inside a world: 25 levels as horizontal gallery ────────
                    val levelsInWorld = state.levels.filter { it.world == world }
                    Box(Modifier.fillMaxSize()) {
                        LevelGallery(
                            levels = levelsInWorld,
                            starsOf = state.starsOf,
                            isLevelOpen = state.isLevelOpen,
                            store = store,
                            focusLevelId = focusLevelId,
                            onSelect = onSelectLevel,
                            modifier = Modifier.fillMaxSize()
                        )
                        state.buddy?.let { BuddyPet(it, Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 6.dp)) }
                    }
                }
            }
        }

        // Exit-confirmation dialog — a translucent scrim with a little card: "Are you sure to
        // quit?" and Yes / No buttons. Yes calls onExit, No just dismisses.
        if (showExitConfirm) {
            Box(
                Modifier.fillMaxSize().background(Color(0x99000000))
                    .bouncyClickable(sound = null) { showExitConfirm = false },
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = RoundedCornerShape(26.dp), color = Color.White, shadowElevation = 14.dp) {
                    Column(
                        Modifier.padding(horizontal = 36.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("Are you sure to quit?", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color(0xFF37474F))
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(
                                Modifier.bouncyClickable(sound = UiSfx.CONFIRM, onClick = { showExitConfirm = false; onExit() })
                                    .shadow(4.dp, RoundedCornerShape(22.dp))
                                    .background(Color(0xFFE53935), RoundedCornerShape(22.dp))
                                    .border(2.dp, Color.White, RoundedCornerShape(22.dp))
                                    .padding(horizontal = 26.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) { Text("Yes", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White) }
                            Row(
                                Modifier.bouncyClickable(sound = UiSfx.CANCEL, onClick = { showExitConfirm = false })
                                    .shadow(4.dp, RoundedCornerShape(22.dp))
                                    .background(Color(0xFF43A047), RoundedCornerShape(22.dp))
                                    .border(2.dp, Color.White, RoundedCornerShape(22.dp))
                                    .padding(horizontal = 26.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) { Text("No", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White) }
                        }
                    }
                }
            }
        }
    }
}

// ── Bookshelf ────────────────────────────────────────────────────────────────

@Composable
private fun BookShelf(state: MapState, store: ArtStore, focusWorld: WorldType?, onOpenWorld: (WorldType) -> Unit) {
    // Only show finished worlds (those with real pictures in the catalogue). Worlds whose artwork
    // isn't ready simply have no levels, so they never appear on the shelf.
    val allWorlds = WorldType.entries.filter { w -> state.levels.any { it.world == w } }
    val listState = rememberLazyListState()
    // Resume near the book last open, with one card of context before it.
    LaunchedEffect(focusWorld) {
        val i = allWorlds.indexOf(focusWorld)
        if (i >= 0) listState.scrollToItem((i - 1).coerceAtLeast(0))
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Phone (compact) sizing on all devices, tablets included: ~3 big cards per screen.
        val cardWidth = maxWidth * 0.28f
        // Match the page-list card proportions so the two screens feel like one set.
        val cardHeight = cardWidth * 1.3f
        // Tablets get a bigger title banner and stars (with more padding) than phones.
        val big = maxHeight >= 500.dp

        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(allWorlds.size) { index ->
                    val world = allWorlds[index]
                    BookCard(
                        world = world,
                        colorIndex = index,
                        starsEarned = state.levels.filter { it.world == world }.sumOf { state.starsOf(it.id) },
                        totalLevels = state.levels.count { it.world == world },
                        levelsFinished = state.levels.count { it.world == world && state.starsOf(it.id) >= 1 },
                        coverLevel = coverLevelOf(state.levels, world),
                        store = store,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        big = big,
                        onClick = { onOpenWorld(world) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BookCard(
    world: WorldType,
    colorIndex: Int,
    starsEarned: Int,
    totalLevels: Int,
    levelsFinished: Int,
    coverLevel: Level?,
    store: ArtStore,
    cardWidth: androidx.compose.ui.unit.Dp,
    cardHeight: androidx.compose.ui.unit.Dp,
    big: Boolean = false,
    onClick: () -> Unit
) {
    // Same non-yellow/orange palette as the page list so the two screens feel like one set.
    val (topColor, bottomColor) = cardPalette[colorIndex % cardPalette.size]

    Box(
        Modifier
            .width(cardWidth)
            .height(cardHeight)
            .bouncyClickable(sound = UiSfx.OPEN, onClick = onClick)
            .shadow(12.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(3.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
    ) {
        Column(
            Modifier.fillMaxSize().padding(if (big) 12.dp else 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Title banner — solid dark colour with a gold rim, sitting a little below the top edge.
            Box(
                Modifier
                    .padding(top = if (big) 14.dp else 10.dp)
                    .shadow(4.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(bottomColor)
                    .border(2.5.dp, Color(0xFFFFD54F), RoundedCornerShape(16.dp))
                    .padding(horizontal = if (big) 20.dp else 14.dp, vertical = if (big) 9.dp else 5.dp)
            ) {
                Text(
                    world.title,
                    fontSize = if (big) 20.sp else 14.sp, fontWeight = FontWeight.Black,
                    color = Color.White, textAlign = TextAlign.Center,
                    maxLines = 2, lineHeight = if (big) 23.sp else 16.sp
                )
            }

            // 4:3 art tile showing the world's cover picture (its reference image, or the child's
            // colouring of it if any).
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .shadow(6.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverLevel != null) {
                        // Book covers just show the finished reference WebP — no vector line-art
                        // or painted-layer rendering, so the shelf stays visually clean.
                        CoverReference(
                            artKey = coverLevel.key,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    // Completion marker — when every page in this world has at least one star the
                    // card dims with a soft green tint and a big circular tick appears in the
                    // corner, so finished books are visible at a glance.
                    val allDone = totalLevels > 0 && levelsFinished >= totalLevels
                    if (allDone) {
                        Box(Modifier.fillMaxSize().background(Color(0x3343A047)))
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(if (big) 10.dp else 6.dp)
                                .size(if (big) 44.dp else 32.dp)
                                .shadow(4.dp, CircleShape)
                                .background(Color(0xFF2E7D32), CircleShape)
                                .border(2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Filled.Check, "Finished", tint = Color.White, modifier = Modifier.size(if (big) 28.dp else 22.dp)) }
                    }
                }
            }

            // Progress — finished / total, with a bigger star to match the page list.
            Row(
                Modifier.padding(bottom = if (big) 10.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (big) 8.dp else 5.dp)
            ) {
                BobbingStar(filled = starsEarned > 0, sizeDp = if (big) 38.dp else 26.dp)
                Text("$levelsFinished/$totalLevels", fontSize = if (big) 20.sp else 15.sp, fontWeight = FontWeight.Black, color = Color.White)
            }
        }
    }
}

// ── Level gallery (horizontal swipe) ─────────────────────────────────────────

/** All 25 levels of a world shown as colorful cards in a single horizontal swipe row. */
@Composable
private fun LevelGallery(
    levels: List<Level>,
    starsOf: (Int) -> Int,
    isLevelOpen: (Int) -> Boolean,
    store: ArtStore,
    focusLevelId: Int?,
    onSelect: (Level) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    // Resume near the page last open, with one card of context before it.
    LaunchedEffect(focusLevelId, levels) {
        val i = levels.indexOfFirst { it.id == focusLevelId }
        if (i >= 0) listState.scrollToItem((i - 1).coerceAtLeast(0))
    }
    BoxWithConstraints(modifier) {
        // Phone (compact) sizing on all devices, tablets included: ~3 big cards per screen.
        val cardWidth = maxWidth * 0.28f
        // Shorter than the book covers so the card hugs its contents (title · picture · stars).
        val cardHeight = cardWidth * 1.3f
        // Tablets get a bigger title card and stars (with more padding) than phones.
        val big = maxHeight >= 500.dp

        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(levels.size) { index ->
                    val level = levels[index]
                    LevelCard(
                        level = level,
                        colorIndex = index,
                        open = isLevelOpen(level.id),
                        stars = starsOf(level.id),
                        store = store,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        big = big,
                        onClick = { if (isLevelOpen(level.id)) onSelect(level) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelCard(
    level: Level,
    colorIndex: Int,
    open: Boolean,
    stars: Int,
    store: ArtStore,
    cardWidth: androidx.compose.ui.unit.Dp,
    cardHeight: androidx.compose.ui.unit.Dp,
    big: Boolean = false,
    onClick: () -> Unit
) {
    val (topColor, bottomColor) = if (open) cardPalette[colorIndex % cardPalette.size]
                                  else Color(0xFF90A4AE) to Color(0xFF546E7A)

    Box(
        Modifier
            .width(cardWidth)
            .height(cardHeight)
            .bouncyClickable(sound = if (open) UiSfx.CONFIRM else UiSfx.LOCK, onClick = onClick)
            .shadow(12.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(3.dp, Color.White.copy(alpha = if (open) 0.65f else 0.25f), RoundedCornerShape(22.dp))
    ) {
        Column(
            Modifier.fillMaxSize().padding(if (big) 12.dp else 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Title card — a solid dark banner with a gold rim, sitting a little below the top edge.
            Box(
                Modifier
                    .padding(top = if (big) 14.dp else 10.dp)
                    .shadow(4.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(bottomColor)
                    .border(2.5.dp, Color(0xFFFFD54F), RoundedCornerShape(16.dp))
                    .padding(horizontal = if (big) 20.dp else 14.dp, vertical = if (big) 9.dp else 5.dp)
            ) {
                Text(
                    level.title,
                    fontSize = if (big) 21.sp else 16.sp, fontWeight = FontWeight.Black,
                    color = Color.White, textAlign = TextAlign.Center,
                    maxLines = 1, lineHeight = if (big) 24.sp else 18.sp
                )
            }

            // Art tile — the picture's own 4:3 shape (no white margin); the card colour fills the
            // (now small) space around it.
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)   // matches the painting canvas (1280×960)
                        .shadow(6.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    if (open) {
                        // Show the child's own colouring; an un-coloured page shows the plain
                        // black-and-white outline (not the finished reference) so it reads as "to do".
                        PaintedThumbnail(
                            artKey = level.key,
                            templateId = level.templateId,
                            store = store,
                            palette = if (stars > 0) level.palette else null,
                            modifier = Modifier.fillMaxSize(),
                            referenceWhenUnpainted = false
                        )
                    } else {
                        Icon(Icons.Filled.Lock, "Locked",
                            tint = Color(0xFF90A4AE), modifier = Modifier.size(38.dp))
                    }
                    if (stars >= 1) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .shadow(3.dp, CircleShape)
                                .background(Color(0xFF43A047), CircleShape)
                                .size(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✓", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }
                    }
                }
            }

            // Bigger stars at the bottom, lifted a little off the card's bottom edge.
            Row(Modifier.padding(bottom = if (big) 10.dp else 6.dp), horizontalArrangement = Arrangement.spacedBy(if (big) 4.dp else 2.dp)) {
                repeat(3) { i ->
                    BobbingStar(phase = colorIndex * 0.7f + i, filled = i < stars, sizeDp = if (big) 44.dp else 32.dp)
                }
            }
        }
    }
}

/** The buddy pet follows the child and hops when tapped. */
@Composable
private fun BuddyPet(pet: PetType, modifier: Modifier) {
    val hop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    PetArt(
        pet,
        modifier.size(120.dp).bouncyClickable {
            GameAudio.animal(pet)
            scope.launch {
                hop.snapTo(1f)
                hop.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow))
            }
        },
        hop = hop.value
    )
}

// ── Top bar buttons ──────────────────────────────────────────────────────────

@Composable
private fun GameButton(onClick: () -> Unit) {
    Row(
        Modifier.bouncyClickable(sound = UiSfx.OPEN, onClick = onClick)
            .shadow(8.dp, RoundedCornerShape(26.dp)).background(Color(0xFFFF7043), RoundedCornerShape(26.dp))
            .border(3.dp, Color.White, RoundedCornerShape(26.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Icons.Filled.DirectionsRun, null, tint = Color.White, modifier = Modifier.size(24.dp))
        Text("Play", fontSize = 17.sp, fontWeight = FontWeight.Black, color = Color.White)
    }
}

@Composable
private fun PetsButton(earned: Int, onClick: () -> Unit) {
    Row(
        Modifier.bouncyClickable(sound = UiSfx.OPEN, onClick = onClick)
            .shadow(8.dp, RoundedCornerShape(26.dp)).background(Color(0xFFAB47BC), RoundedCornerShape(26.dp))
            .border(3.dp, Color.White, RoundedCornerShape(26.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Icons.Filled.Pets, null, tint = Color.White, modifier = Modifier.size(24.dp))
        Text("Pets $earned/${PetType.entries.size}", fontSize = 17.sp, fontWeight = FontWeight.Black, color = Color.White)
    }
}

@Composable
private fun DoodleButton(onClick: () -> Unit) {
    val clock = rememberClock()
    Row(
        Modifier
            .graphicsLayer { rotationZ = sin(clock() * 3.2f) * 4f; val s = 1f + 0.03f * sin(clock() * 4f); scaleX = s; scaleY = s }
            .bouncyClickable(sound = UiSfx.OPEN, onClick = onClick)
            .shadow(8.dp, RoundedCornerShape(26.dp)).background(Color(0xFFFF7043), RoundedCornerShape(26.dp))
            .border(3.dp, Color.White, RoundedCornerShape(26.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Icons.Filled.Brush, null, tint = Color.White, modifier = Modifier.size(24.dp))
        Text("Doodle", fontSize = 17.sp, fontWeight = FontWeight.Black, color = Color.White)
    }
}
