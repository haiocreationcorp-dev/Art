package com.tinypalette.app.ui.canvas

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinypalette.app.core.audio.GameAudio
import com.tinypalette.app.core.audio.UiSfx
import com.tinypalette.app.core.canvas.ArtRaster
import com.tinypalette.app.core.canvas.RasterArt
import com.tinypalette.app.core.canvas.RasterCache
import com.tinypalette.app.core.canvas.CanvasEngine
import com.tinypalette.app.core.canvas.CanvasPaperType
import com.tinypalette.app.core.canvas.Scoring
import com.tinypalette.app.core.canvas.StampType
import com.tinypalette.app.core.canvas.ToolType
import com.tinypalette.app.core.theme.ColorPalettes
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.ArtStore
import com.tinypalette.app.data.model.Level
import com.tinypalette.app.data.vector.ArtTemplates
import com.tinypalette.app.data.vector.SvgArtLoader
import com.tinypalette.app.ui.dialogs.ResultOverlay
import com.tinypalette.app.ui.fx.AmbientScene
import com.tinypalette.app.ui.fx.ParticleField
import com.tinypalette.app.ui.fx.ParticleLayer
import com.tinypalette.app.data.pets.PetType
import com.tinypalette.app.ui.fx.bouncyClickable
import com.tinypalette.app.ui.mascot.PeekingKittenMascot
import com.tinypalette.app.ui.mascot.SmilingSunMascot
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import com.tinypalette.app.ui.mascot.rememberMascotState
import com.tinypalette.app.ui.pets.PetArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Tool selections live here (plain observable state), so the canvas gesture never restarts. */
class StudioUi {
    var tool by mutableStateOf(ToolType.BRUSH)
    var color by mutableIntStateOf(0xFFF04438.toInt())
    var sizeIdx by mutableIntStateOf(1)
    var stamp by mutableStateOf(StampType.STAR)
    var showRef by mutableStateOf(false)
    var showSizes by mutableStateOf(false)
    var showStamps by mutableStateOf(false)
    var paper by mutableStateOf(CanvasPaperType.WHITE_PAPER)
    val size: Float get() = ColorPalettes.BrushSizes[sizeIdx]

    // ---- zoom / pan (one finger paints, two fingers or the +/- buttons zoom) -----------------
    // Zoom is off by default: the canvas stays locked at its real size so children paint without
    // nudging it. Turning the zoom toggle on enables pinch-zoom + the +/- buttons; painting works
    // either way. Turning it off snaps straight back to the actual size.
    var zoomEnabled by mutableStateOf(false)
    var zoom by mutableFloatStateOf(1f)
    var panX by mutableFloatStateOf(0f)
    var panY by mutableFloatStateOf(0f)
    var viewW by mutableFloatStateOf(1f)
    var viewH by mutableFloatStateOf(1f)

    fun toggleZoom() {
        zoomEnabled = !zoomEnabled
        if (!zoomEnabled) resetZoom()
    }

    /** Keep the panned view from drifting past the edges of the (scaled) picture. */
    fun clampPan() {
        val mx = (zoom - 1f) * viewW / 2f
        val my = (zoom - 1f) * viewH / 2f
        panX = panX.coerceIn(-mx, mx)
        panY = panY.coerceIn(-my, my)
    }
    fun zoomTo(z: Float) {
        zoom = z.coerceIn(1f, 4f)
        if (zoom <= 1f) { zoom = 1f; panX = 0f; panY = 0f } else clampPan()
    }
    fun resetZoom() { zoom = 1f; panX = 0f; panY = 0f }
}

/**
 * Returns the built line-art raster for [templateId], from the [RasterCache] when warm or building it
 * off the main thread (and caching it) otherwise. Used both to load the current picture and to prefetch
 * its neighbours, so paging between pictures is a cache hit instead of a ~100 ms stall.
 */
private suspend fun rasterFor(appContext: Context, templateId: String?): RasterArt? {
    if (templateId == null) return null
    RasterCache.get(templateId)?.let { return it }
    return withContext(Dispatchers.Default) {
        // Re-check inside the worker in case a prefetch built it meanwhile.
        RasterCache.get(templateId)?.let { return@withContext it }
        val built = if (templateId.startsWith(SvgArtLoader.PREFIX)) {
            SvgArtLoader.load(appContext, templateId)?.let { svg ->
                ArtRaster.buildFromPath(svg.path, svg.srcW, svg.srcH, CanvasEngine.W, CanvasEngine.H)
            }
        } else {
            ArtTemplates.get(templateId)?.let { tpl -> ArtRaster.build(tpl, CanvasEngine.W, CanvasEngine.H) }
        }
        built?.also { RasterCache.put(templateId, it) }
    }
}

/**
 * One studio for both numbered pictures ([level] != null) and the free Doodle Pad (null).
 * [stars] is the best score so far, [onFinished] records a result (stars 1..3).
 */
@OptIn(FlowPreview::class)
@Composable
fun StudioScreen(
    level: Level?,
    world: WorldType,
    stars: Int,
    hasPrev: Boolean,
    hasNext: Boolean,
    store: ArtStore,
    buddy: PetType? = null,
    // Template ids of the neighbouring pictures (if any) so their rasters can be pre-built while the
    // child colours this one — a page flip then lands on a warm cache and shows instantly.
    nextTemplateId: String? = null,
    prevTemplateId: String? = null,
    initialPaper: CanvasPaperType,
    onPaperChanged: (CanvasPaperType) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onFinished: (stars: Int) -> Unit
) {
    val key = level?.let { "level_${it.key}" } ?: "doodle"
    // Tablets (tall landscape) get a deeper undo/redo history (30 steps) than phones (20).
    val bigScreen = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp >= 500
    // One long-lived engine + tool state for the whole time this studio is open. Paging to another
    // picture swaps the canvas CONTENT in place (see the load effect) instead of rebuilding the engine,
    // so the surrounding shell never churns and the tool/colour selection carries over.
    val engine = remember { CanvasEngine(historyDepth = if (bigScreen) 30 else 20) }
    val ui = remember { StudioUi().also { it.paper = initialPaper } }

    val ctx = androidx.compose.ui.platform.LocalContext.current

    // Text-to-speech so tapping the picture's title card reads the name aloud.
    val ttsReady = remember { mutableStateOf(false) }
    val tts = remember {
        var e: android.speech.tts.TextToSpeech? = null
        e = android.speech.tts.TextToSpeech(ctx) { status ->
            if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                e?.language = java.util.Locale.ENGLISH
                // Cheerful young-female read: pick the best-quality female English voice the
                // device has, then dial the pitch up a touch and speak at a near-normal rate.
                // Too-slow rates + default voices read as dreary; this is bright and energetic.
                val voices = runCatching { e?.voices.orEmpty() }.getOrNull().orEmpty()
                val englishVoices = voices.filter { it.locale?.language == "en" }
                val female = englishVoices.firstOrNull { v ->
                    v.features.any { it.contains("female", ignoreCase = true) } ||
                        v.name.contains("female", ignoreCase = true) ||
                        // Google TTS names female voices with -c/-e suffixes (e.g. en-us-x-sfg-local).
                        Regex("(?i)-(c|e|g|h)-").containsMatchIn(v.name)
                } ?: englishVoices.maxByOrNull { it.quality }
                female?.let { runCatching { e?.voice = it } }
                e?.setSpeechRate(1.0f)
                e?.setPitch(1.5f)
                ttsReady.value = true
            }
        }
        e!!
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { tts.stop(); tts.shutdown() } }
    val speakTitle: (String) -> Unit = { text ->
        if (ttsReady.value) tts.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "title")
    }

    val mascot = rememberMascotState()
    val trailFx = remember { ParticleField(200) }
    val screenFx = remember { ParticleField(260) }
    var ready by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Int?>(null) }
    var needMore by remember { mutableStateOf(false) }
    // The picture key whose pixels currently live in the (reused) engine. Used to flush the outgoing
    // picture before loading the next, and to target auto-save, now that the engine outlives a picture.
    // Read DIRECTLY (not via rememberUpdatedState) everywhere a save targets it: the backing MutableState
    // updates synchronously on write, and the engine swap + this write happen with no suspension between
    // them, so no save coroutine (nor the immediate flushHook/onDispose) can ever observe "new pixels,
    // old key" — which is how one picture's colours used to get written under another picture's key.
    var loadedKey by remember { mutableStateOf<String?>(null) }
    // Canvas-only crossfade on a page flip: the live canvas is recorded into [picLayer]; on a swap we
    // snapshot the outgoing picture from it and fade that copy ([ghost]) out over the freshly swapped-in
    // picture, so the flip is a soft dissolve instead of a hard flash — and only the canvas moves.
    val picLayer = rememberGraphicsLayer()
    var ghost by remember { mutableStateOf<ImageBitmap?>(null) }
    val ghostAlpha = remember { Animatable(1f) }
    var screenW by remember { mutableFloatStateOf(1280f) }
    // The painting canvas's on-screen rectangle (root coords) — so the reference can overlay it exactly.
    var canvasRect by remember { mutableStateOf(Rect.Zero) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val appContext = context.applicationContext

    // Swap the canvas CONTENT in place when the picture changes. The raster comes from (or warms) the
    // small LRU, so paging to a pre-built neighbour is a cache hit. The outgoing picture is flushed and
    // the engine is reused, so the shell never rebuilds and there is no "getting ready" flash on a flip
    // (ready stays true: the previous picture holds on screen until the new content is ready, then swaps
    // in a single frame). Only the very first open shows the loading state.
    LaunchedEffect(key) {
        val prev = loadedKey
        val raster = rasterFor(appContext, level?.templateId)
        val saved = withContext(Dispatchers.IO) { store.load(key) }
        val isFlip = prev != null && prev != key
        // Grab the outgoing picture (still on screen) for the crossfade, then flush it.
        val captured = if (isFlip) runCatching { picLayer.toImageBitmap() }.getOrNull() else null
        if (isFlip && prev != null) store.saveAsync(prev, engine.snapshot())
        engine.setArt(raster)
        if (saved != null) {
            engine.load(saved)      // fully replaces the colour layer + clears history
            saved.recycle()
        } else {
            engine.wipe()           // fresh, unpainted picture: clear colours + history
        }
        // A new picture starts clean: reset the view and any open popovers/overlays. Tool + colour carry over.
        ui.resetZoom(); ui.showRef = false; ui.showSizes = false; ui.showStamps = false
        result = null; needMore = false
        loadedKey = key
        ready = true
        // Dissolve the old picture out over the new one (the shell/frame stay put). The clear MUST run
        // even if this effect is cancelled by a quick next flip, or the old snapshot would stay stuck
        // on screen — hence the finally. The identity guard avoids clobbering a newer flip's ghost.
        if (captured != null) {
            ghost = captured
            try {
                ghostAlpha.snapTo(1f)
                ghostAlpha.animateTo(0f, tween(220))
            } finally {
                if (ghost === captured) ghost = null
            }
        }
    }

    // Pre-build the neighbouring pictures' rasters while this one is open, so the next/prev page flip
    // lands on a warm cache. Runs after this picture is ready so it never competes with the first paint.
    LaunchedEffect(key, ready, nextTemplateId, prevTemplateId) {
        if (!ready) return@LaunchedEffect
        nextTemplateId?.let { rasterFor(appContext, it) }
        prevTemplateId?.let { rasterFor(appContext, it) }
    }

    // Auto-save shortly after the child stops painting, when leaving, and when the app stops. Saves
    // target the key whose pixels are actually in the engine (loadedKey), since the engine is reused
    // across pictures — never the just-navigated-to key before its content has been swapped in.
    LaunchedEffect(engine) {
        snapshotFlow { engine.revision }.debounce(1200).collect {
            val k = loadedKey
            if (ready && k != null) store.saveAsync(k, engine.snapshot())
        }
    }
    DisposableEffect(engine) {
        store.flushHook = { loadedKey?.let { if (ready) store.saveAsync(it, engine.snapshot()) } }
        onDispose {
            loadedKey?.let { if (ready) store.saveAsync(it, engine.snapshot()) }
            store.flushHook = null
        }
    }

    BackHandler {
        when {
            ui.showRef -> ui.showRef = false
            result != null -> result = null
            else -> onBack()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AmbientScene(world)

        val doneAction: () -> Unit = {
            val fraction = engine.paintedFraction()
            val s = Scoring.starsFor(fraction)
            if (s == 0) needMore = true
            else {
                onFinished(s); result = s; mascot.cheer(); GameAudio.cheer()
                scope.launch {
                    screenFx.confetti(screenW, 110, ColorPalettes.Rainbow)
                    screenFx.firework(screenW * 0.25f, 220f, ColorPalettes.Rainbow)
                    screenFx.firework(screenW * 0.75f, 180f, ColorPalettes.Rainbow)
                }
            }
        }

        val canUndo = engine.historyVersion >= 0 && engine.canUndo()
        val canRedo = engine.historyVersion >= 0 && engine.canRedo()

        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Use the phone (compact) studio layout on ALL devices, tablets included — the big
            // full-height canvas with a slim tool rail and vertical colour strip is preferred
            // over the old tablet side-panel design.
            val isPhone = true
            // Bump the compact-layout controls up on big screens (tablets) so the slim rail,
            // colour strip and floating buttons aren't tiny next to the large canvas. Phones keep
            // the original sizes.
            val big = maxHeight >= 500.dp
            // Tablet rail is a touch wider so undo + redo fit side by side at the bottom.
            val railW = if (big) 96.dp else 54.dp
            val railTile = if (big) 54.dp else 38.dp
            val stripW = if (big) 128.dp else 86.dp
            // On tablet the floating controls get their own top strip: topBarPad pushes the canvas
            // row down below them so they no longer sit OVER the canvas. The rail/strip then don't
            // need their own top padding to clear the controls.
            val topBarPad = if (big) 72.dp else 0.dp
            // On tablet the rail starts a little lower so its first tile clears the (big) sun mascot.
            val railTop = if (big) 30.dp else 48.dp
            val stripTop = if (big) 4.dp else 50.dp
            // Tablet canvas is 5% smaller (linear) than the available height; phone fills it.
            val canvasFrac = if (big) 0.95f else 1f
            val roundSz = if (big) 50 else 36
            val sunSz = if (big) 80.dp else 38.dp
            val ctrlPad = if (big) 12.dp else 8.dp
            val ctrlGap = if (big) 10.dp else 6.dp

            if (isPhone) {
                // ── Phone layout: the canvas fills the whole area; the controls float at the top
                //    corners (with padding) so no top bar steals height from the picture. ──
                Box(Modifier.fillMaxSize()) {
                    // Main row: tools | ◀ canvas ▶ | colors. On tablet, topBarPad keeps it below the
                    // floating controls so they don't overlap the canvas.
                    Row(
                        Modifier.fillMaxSize().padding(start = 6.dp, end = 6.dp, top = 4.dp + topBarPad, bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // The rail holds the tools plus clear; it starts a little lower so its top
                        // tile clears the floating sun/undo/redo controls.
                        PhoneToolRail(
                            ui, world,
                            onClear = { engine.clear() },
                            modifier = Modifier.width(railW).fillMaxHeight().padding(top = railTop),
                            tile = railTile,
                            expanded = big,
                            canUndo = canUndo, canRedo = canRedo,
                            onUndo = { engine.undo() }, onRedo = { engine.redo() }
                        )
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (level != null) TriangleNavButton(pointsRight = false, enabled = hasPrev, world = world, onClick = onPrev)
                                PaintSurface(engine = engine, ui = ui, world = world, ready = ready,
                                    picLayer = picLayer, ghost = ghost, ghostAlpha = ghostAlpha.value,
                                    fx = trailFx, screenFx = screenFx, modifier = Modifier.fillMaxHeight(canvasFrac),
                                    onTouch = { nx, ny -> mascot.look(nx, ny) },
                                    onRelease = { mascot.rest() },
                                    onCheer = { mascot.cheer() },
                                    onBounds = { canvasRect = it })
                                if (level != null) TriangleNavButton(pointsRight = true, enabled = hasNext, world = world, onClick = onNext)
                            }
                        }
                        ColorStripVertical(ui, world, Modifier.width(stripW).fillMaxHeight(), topInset = stripTop,
                            showControls = big)
                    }

                    // Floating top-LEFT controls: sun + (tablet) the delete button beside it; phones
                    // keep undo/redo here while tablets move those into the tool rail.
                    Row(
                        Modifier.align(Alignment.TopStart).padding(ctrlPad),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ctrlGap)
                    ) {
                        SmilingSunMascot(mascot, sizeDp = sunSz)
                        if (big) {
                            // Tablet: Clear/delete sits beside the sun (freed from the side rail).
                            RoundIcon(Icons.Filled.Delete, "Clear", true, Color(0xFFE53935), { engine.clear() }, roundSz, sound = UiSfx.DELETE)
                        } else {
                            RoundIcon(Icons.AutoMirrored.Filled.Undo, "Undo", canUndo, Color(0xFF1E88E5), { engine.undo() }, roundSz, sound = UiSfx.UNDO)
                            RoundIcon(Icons.AutoMirrored.Filled.Redo, "Redo", canRedo, Color(0xFF1E88E5), { engine.redo() }, roundSz, sound = UiSfx.REDO)
                        }
                    }

                    // Floating top-RIGHT controls: bulb, done, back.
                    Row(
                        Modifier.align(Alignment.TopEnd).padding(ctrlPad),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ctrlGap)
                    ) {
                        if (level != null) GlowingBulbButton({ ui.showRef = true }, roundSz)
                        if (level != null) {
                            Row(
                                Modifier.bouncyClickable { doneAction() }.shadow(6.dp, RoundedCornerShape(22.dp))
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Brush.verticalGradient(listOf(Color(0xFF66BB6A), Color(0xFF43A047), Color(0xFF2E7D32))))
                                    .border(2.dp, Color.White, RoundedCornerShape(22.dp))
                                    .padding(horizontal = if (big) 16.dp else 11.dp, vertical = if (big) 9.dp else 6.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Check, "Done", tint = Color.White, modifier = Modifier.size(if (big) 26.dp else 20.dp))
                                Text("Done", color = Color.White, fontWeight = FontWeight.Black, fontSize = if (big) 20.sp else 15.sp)
                            }
                        }
                        // Back leaves this book (returns to the map).
                        RoundIcon(Icons.AutoMirrored.Filled.ArrowBack, "Back", true, Color(0xFFFB8C00), onBack, roundSz)
                    }

                    // Title. Tablet: a persistent card that reads the name aloud when tapped.
                    // Phone: the old fading greeting banner. Hidden while the reference overlay
                    // (the bulb hint) is open so the finished picture is unobstructed.
                    if (level != null && !ui.showRef) {
                        if (big) SpeakingTitleCard(level.title, world, onSpeak = { speakTitle(level.title) },
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 22.dp))
                        else TitleFadeBanner(level.title, world, Modifier.align(Alignment.TopCenter).padding(top = 10.dp))
                    }
                }
            } else {
                // ── Tablet layout: original side-panel design ───────────────
                Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TopBar(
                        level = level, world = world, ui = ui,
                        mascotState = mascot, onBack = onBack,
                        onPaper = { ui.paper = it; onPaperChanged(it) }
                    )
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        ToolPanel(
                            ui = ui, level = level, world = world,
                            canUndo = canUndo, canRedo = canRedo,
                            onUndo = { engine.undo() }, onRedo = { engine.redo() }, onClear = { engine.clear() },
                            modifier = Modifier.fillMaxHeight()
                        )
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (level != null) TriangleNavButton(pointsRight = false, enabled = hasPrev, world = world, onClick = onPrev)
                                PaintSurface(engine = engine, ui = ui, world = world, ready = ready,
                                    picLayer = picLayer, ghost = ghost, ghostAlpha = ghostAlpha.value,
                                    fx = trailFx, screenFx = screenFx, modifier = Modifier.fillMaxHeight(),
                                    onTouch = { nx, ny -> mascot.look(nx, ny) },
                                    onRelease = { mascot.rest() },
                                    onCheer = { mascot.cheer() },
                                    onBounds = { canvasRect = it })
                                if (level != null) TriangleNavButton(pointsRight = true, enabled = hasNext, world = world, onClick = onNext)
                            }
                        }
                        Column(Modifier.width(112.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                            if (level != null) DoneButton(onClick = doneAction) else Box(Modifier.size(1.dp))
                            if (buddy != null) {
                                val jump = remember { Animatable(0f) }
                                LaunchedEffect(mascot.cheerTick) {
                                    if (mascot.cheerTick > 0f) { jump.snapTo(1f); jump.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow)) }
                                }
                                PetArt(buddy, Modifier.size(104.dp).bouncyClickable { mascot.cheer() }, alive = true, hop = jump.value)
                            } else {
                                PeekingKittenMascot(mascot)
                            }
                        }
                    }
                    ColorDock(ui, world)
                }
            }
        }

        if (needMore) {
            ResultOverlay(stars = 0, hasNext = false, title = level?.title.orEmpty(), onNext = {}, onKeep = { needMore = false }, onHome = { needMore = false; onHome() })
        }
        result?.let { s ->
            ResultOverlay(
                stars = s, hasNext = hasNext, title = level?.title.orEmpty(),
                onNext = { result = null; onNext() },
                onKeep = { result = null },
                onHome = { result = null; onHome() }
            )
        }
        if (ui.showRef && level != null) EnlargedReference(level, world, canvasRect) { ui.showRef = false }

        ParticleLayer(screenFx, Modifier.fillMaxSize()) { w, _ -> screenW = w }
    }
}

@Composable
private fun TopBar(
    level: Level?,
    world: WorldType,
    ui: StudioUi,
    mascotState: com.tinypalette.app.ui.mascot.MascotState,
    onBack: () -> Unit,
    onPaper: (CanvasPaperType) -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        SmilingSunMascot(mascotState, sizeDp = 76.dp)

        Surface(shape = RoundedCornerShape(26.dp), color = world.bannerColor, border = BorderStroke(3.dp, Color(0xFFFFD54F)), shadowElevation = 8.dp) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (level != null) {
                    Text(level.title, fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp))
                } else {
                    Text("Doodle Pad", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp))
                    for ((type, label) in ColorPalettes.Papers) {
                        val sel = ui.paper == type
                        Box(
                            Modifier.bouncyClickable { onPaper(type) }.clip(RoundedCornerShape(16.dp))
                                .background(if (sel) Color.White else Color(0x33FFFFFF)).padding(horizontal = 12.dp, vertical = 10.dp)
                        ) { Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (sel) world.bannerColor else Color.White) }
                    }
                }
            }
        }

        // Back steps to the previous stage, then home.
        RoundIcon(Icons.AutoMirrored.Filled.ArrowBack, "Back", true, Color(0xFFFB8C00), onBack, 56)
    }
}

/** The picture's name greets the child when a page opens, then fades out — so the title never
 *  needs a permanent bar eating into the canvas. */
@Composable
private fun TitleFadeBanner(title: String, world: WorldType, modifier: Modifier = Modifier) {
    val alpha = remember(title) { Animatable(0f) }
    LaunchedEffect(title) {
        alpha.snapTo(0f)
        alpha.animateTo(1f, tween(350))
        delay(2200)
        alpha.animateTo(0f, tween(700))
    }
    if (alpha.value > 0.01f) {
        Box(
            modifier
                .alpha(alpha.value)
                .shadow(8.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(world.bannerColor.lighten(0.18f), world.bannerColor, world.bannerColor.darken(0.12f))))
                .border(3.dp, Color(0xFFFFD54F), RoundedCornerShape(24.dp))
                .padding(horizontal = 22.dp, vertical = 8.dp)
        ) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
        }
    }
}

/** Tablet: a persistent title card above the canvas. Tapping it reads the picture's name aloud. */
@Composable
private fun SpeakingTitleCard(title: String, world: WorldType, onSpeak: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .bouncyClickable(onClick = onSpeak)
            .shadow(8.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(world.bannerColor.lighten(0.18f), world.bannerColor, world.bannerColor.darken(0.12f))))
            .border(3.dp, Color(0xFFFFD54F), RoundedCornerShape(24.dp))
            .padding(start = 20.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
        // A speaker bubble hints that tapping reads the name aloud.
        Box(
            Modifier.size(34.dp).background(Color.White.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) { Text("🔊", fontSize = 18.sp) }
    }
}

/** Big glossy 3D page-flip arrow beside the canvas (prev when left, next when right). */
@Composable
internal fun TriangleNavButton(pointsRight: Boolean, enabled: Boolean, world: WorldType, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val base = if (enabled) world.primaryColor else Color(0xFFB0BEC5)
    val top = base.lighten(0.38f).toArgb()
    val mid = base.toArgb()
    val bot = base.darken(0.2f).toArgb()
    Box(
        modifier.width(52.dp).alpha(if (enabled) 1f else 0.4f).bouncyClickable(enabled = enabled, onClick = onClick).padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(width = 36.dp, height = 62.dp)) {
            val w = size.width; val h = size.height
            val canvas = drawContext.canvas.nativeCanvas
            val round = android.graphics.CornerPathEffect(h * 0.2f)
            val arrow = android.graphics.Path().apply {
                if (pointsRight) { moveTo(w * 0.08f, 0f); lineTo(w, h / 2f); lineTo(w * 0.08f, h) }
                else { moveTo(w * 0.92f, 0f); lineTo(0f, h / 2f); lineTo(w * 0.92f, h) }
                close()
            }
            // Body: vertical gloss gradient with rounded corners.
            canvas.drawPath(arrow, android.graphics.Paint().apply {
                isAntiAlias = true
                pathEffect = round
                shader = android.graphics.LinearGradient(0f, 0f, 0f, h, intArrayOf(top, mid, bot), floatArrayOf(0f, 0.5f, 1f), android.graphics.Shader.TileMode.CLAMP)
            })
            // Soft outline.
            canvas.drawPath(arrow, android.graphics.Paint().apply {
                isAntiAlias = true
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = h * 0.05f
                color = base.darken(0.28f).copy(alpha = 0.45f).toArgb()
                pathEffect = round
            })
            // Specular highlight in the upper portion.
            val shine = android.graphics.Path().apply {
                if (pointsRight) { moveTo(w * 0.2f, h * 0.15f); lineTo(w * 0.68f, h * 0.42f); lineTo(w * 0.2f, h * 0.47f) }
                else { moveTo(w * 0.8f, h * 0.15f); lineTo(w * 0.32f, h * 0.42f); lineTo(w * 0.8f, h * 0.47f) }
                close()
            }
            canvas.drawPath(shine, android.graphics.Paint().apply {
                isAntiAlias = true
                color = android.graphics.Color.argb(130, 255, 255, 255)
                pathEffect = android.graphics.CornerPathEffect(h * 0.12f)
            })
        }
    }
}

@Composable
internal fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, tint: Color, onClick: () -> Unit, dp: Int = 52, sound: UiSfx? = UiSfx.BUTTON) {
    val base = if (enabled) tint else Color(0xFFBDBDBD)
    Box(
        Modifier.size(dp.dp).alpha(if (enabled) 1f else 0.5f).bouncyClickable(enabled = enabled, sound = sound, onClick = onClick)
            .shadow(if (enabled) 6.dp else 0.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(base.lighten(0.32f), base, base.darken(0.14f)))),
        contentAlignment = Alignment.Center
    ) {
        // Glossy highlight across the top for a 3D bubble look.
        Box(
            Modifier.align(Alignment.TopCenter).fillMaxWidth(0.7f).fillMaxHeight(0.4f).padding(top = (dp * 0.06f).dp)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0f))), CircleShape)
        )
        Icon(icon, label, tint = Color.White, modifier = Modifier.size((dp * 0.55f).dp))
    }
}

/** The reference bulb drawn as a lit lamp: a warm amber body with a glowing cream glyph and a soft
 *  halo that pulses — so it reads as "glowing" rather than a flat white icon. The halo overflows the
 *  icon bounds (no clip) so it never inflates the top bar. */
@Composable
private fun GlowingBulbButton(onClick: () -> Unit, dp: Int = 42) {
    val glow by rememberInfiniteTransition(label = "bulbGlow").animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse), label = "glow"
    )
    // The glyph warms from amber to a bright glowing cream — never a flat, cold white.
    val glyph = lerp(Color(0xFFFFE082), Color(0xFFFFFDE7), glow)
    Box(
        Modifier
            .size(dp.dp)
            .drawBehind {
                // Soft pulsing halo that spills past the button, for a real "glow".
                val r = size.maxDimension * (0.8f + 0.4f * glow)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF176).copy(alpha = 0.9f * glow),
                            Color(0xFFFFEE58).copy(alpha = 0.35f * glow),
                            Color(0xFFFFEE58).copy(alpha = 0f)
                        ),
                        center = center, radius = r
                    ),
                    radius = r, center = center
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Amber bulb body with a bright warm centre (radial gradient), glyph glowing on top.
        Box(
            Modifier.size(dp.dp).bouncyClickable(sound = UiSfx.HINT, onClick = onClick)
                .shadow(6.dp, CircleShape).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFFFFD54F), Color(0xFFFFB300), Color(0xFFFF8F00)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Lightbulb, "Show reference", tint = glyph, modifier = Modifier.size((dp * 0.62f).dp))
        }
    }
}

@Composable
private fun DoneButton(onClick: () -> Unit) {
    Column(
        Modifier.width(100.dp).bouncyClickable(onClick = onClick).shadow(8.dp, RoundedCornerShape(24.dp))
            .background(Color(0xFF43A047), RoundedCornerShape(24.dp)).border(3.dp, Color.White, RoundedCornerShape(24.dp)).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.Check, "Done", tint = Color.White, modifier = Modifier.size(38.dp))
        Text("Done!", color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp)
    }
}

/** Paper + colour layer + line art. Painting never recomposes: only the draw phase reads [CanvasEngine.revision]. */
@Composable
private fun PaintSurface(
    engine: CanvasEngine,
    ui: StudioUi,
    world: WorldType,
    ready: Boolean,
    fx: ParticleField,
    screenFx: ParticleField,
    picLayer: GraphicsLayer,
    ghost: ImageBitmap?,
    ghostAlpha: Float,
    modifier: Modifier = Modifier,
    onTouch: (Float, Float) -> Unit,
    onRelease: () -> Unit,
    onCheer: () -> Unit,
    onBounds: (Rect) -> Unit = {}
) {
    val colorImage: ImageBitmap = remember(engine) { engine.colorBitmap.asImageBitmap() }
    val single = remember { IntArray(1) }

    Box(
        modifier.aspectRatio(CanvasEngine.W.toFloat() / CanvasEngine.H)
            .shadow(14.dp, RoundedCornerShape(30.dp))
            .clip(RoundedCornerShape(30.dp))
            .border(11.dp, world.frameColor.lighten(0.3f), RoundedCornerShape(30.dp))
            .onSizeChanged { ui.viewW = it.width.toFloat(); ui.viewH = it.height.toFloat() }
            .onGloballyPositioned { onBounds(it.boundsInRoot()) }
            .pointerInputForPainting(engine, ui, ready, fx, single, onTouch, onRelease, onCheer)
    ) {
        // Live canvas recorded into [picLayer] so a page flip can snapshot it and crossfade. The ghost
        // overlay is drawn OUTSIDE this recorded block, so the fading copy never records into itself.
        Box(
            Modifier.fillMaxSize().drawWithContent {
                picLayer.record { this@drawWithContent.drawContent() }
                drawLayer(picLayer)
            }
        ) {
            // The picture itself is zoomed/panned; the pointer input (outer) maps touches back through it.
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    scaleX = ui.zoom; scaleY = ui.zoom
                    translationX = ui.panX; translationY = ui.panY
                }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    engine.revision
                    drawPaper(ui.paper)
                    drawImage(colorImage, dstOffset = IntOffset.Zero, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    engine.art?.let { drawImage(it.overlay.asImageBitmap(), dstOffset = IntOffset.Zero, dstSize = IntSize(size.width.toInt(), size.height.toInt())) }
                }
            }
            ParticleLayer(fx, Modifier.fillMaxSize())
            if (!ready) Box(Modifier.fillMaxSize().background(Color(0x66FFFFFF)), contentAlignment = Alignment.Center) {
                Text("Getting your picture ready...", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF455A64))
            }
        }
        // Crossfade: the previous picture, fading out over the freshly swapped-in one.
        if (ghost != null) {
            Image(ghost, contentDescription = null, modifier = Modifier.fillMaxSize().alpha(ghostAlpha), contentScale = ContentScale.FillBounds)
        }
    }
}
