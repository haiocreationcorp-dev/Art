package com.tinypalette.app.ui.canvas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinypalette.app.core.audio.GameAudio
import com.tinypalette.app.core.canvas.ArtRaster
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
import com.tinypalette.app.ui.dialogs.ResultOverlay
import com.tinypalette.app.ui.fx.AmbientScene
import com.tinypalette.app.ui.fx.ParticleField
import com.tinypalette.app.ui.fx.ParticleLayer
import com.tinypalette.app.data.pets.PetType
import com.tinypalette.app.ui.fx.bouncyClickable
import com.tinypalette.app.ui.mascot.PeekingKittenMascot
import com.tinypalette.app.ui.mascot.SmilingSunMascot
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import com.tinypalette.app.ui.mascot.rememberMascotState
import com.tinypalette.app.ui.pets.PetArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Tool selections live here (plain observable state), so the canvas gesture never restarts. */
class StudioUi {
    var tool by mutableStateOf(ToolType.MARKER)
    var color by mutableIntStateOf(0xFFF04438.toInt())
    var sizeIdx by mutableIntStateOf(1)
    var stamp by mutableStateOf(StampType.STAR)
    var showRef by mutableStateOf(false)
    var paper by mutableStateOf(CanvasPaperType.WHITE_PAPER)
    val size: Float get() = ColorPalettes.BrushSizes[sizeIdx]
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
    positionText: String,
    hasPrev: Boolean,
    hasNext: Boolean,
    store: ArtStore,
    buddy: PetType? = null,
    initialPaper: CanvasPaperType,
    onPaperChanged: (CanvasPaperType) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onHome: () -> Unit,
    onFinished: (stars: Int) -> Unit
) {
    val key = level?.let { "level_${it.id}" } ?: "doodle"
    val engine = remember(key) { CanvasEngine() }
    val ui = remember(key) { StudioUi().also { it.paper = initialPaper } }
    val mascot = rememberMascotState()
    val trailFx = remember { ParticleField(200) }
    val screenFx = remember { ParticleField(260) }
    var ready by remember(key) { mutableStateOf(false) }
    var result by remember(key) { mutableStateOf<Int?>(null) }
    var needMore by remember(key) { mutableStateOf(false) }
    var screenW by remember { mutableFloatStateOf(1280f) }
    val scope = rememberCoroutineScope()

    // Load artwork + saved colours off the main thread.
    LaunchedEffect(key) {
        val template = level?.let { ArtTemplates.get(it.templateId) }
        val raster = template?.let { withContext(Dispatchers.Default) { ArtRaster.build(it, CanvasEngine.W, CanvasEngine.H) } }
        val saved = withContext(Dispatchers.IO) { store.load(key) }
        engine.setArt(raster)
        if (saved != null) {
            engine.load(saved)
            saved.recycle()
        }
        ready = true
    }

    // Auto-save shortly after the child stops painting, when leaving, and when the app stops.
    LaunchedEffect(engine) {
        snapshotFlow { engine.revision }.debounce(1200).collect {
            if (ready) store.saveAsync(key, engine.snapshot())
        }
    }
    DisposableEffect(engine) {
        store.flushHook = { if (ready) store.saveAsync(key, engine.snapshot()) }
        onDispose {
            if (ready) store.saveAsync(key, engine.snapshot())
            store.flushHook = null
        }
    }

    BackHandler {
        when {
            ui.showRef -> ui.showRef = false
            result != null -> result = null
            else -> onHome()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AmbientScene(world)

        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TopBar(
                level = level, world = world, ui = ui, positionText = positionText, mascotState = mascot,
                hasPrev = hasPrev, hasNext = hasNext, onPrev = onPrev, onNext = onNext, onHome = onHome,
                onPaper = { ui.paper = it; onPaperChanged(it) }
            )

            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ToolPanel(
                    ui = ui, level = level, world = world,
                    canUndo = engine.historyVersion >= 0 && engine.canUndo(),
                    canRedo = engine.historyVersion >= 0 && engine.canRedo(),
                    onUndo = { engine.undo() },
                    onRedo = { engine.redo() },
                    onClear = { engine.clear() },
                    modifier = Modifier.fillMaxHeight()
                )

                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    PaintSurface(
                        engine = engine, ui = ui, world = world, ready = ready,
                        fx = trailFx, screenFx = screenFx,
                        onTouch = { nx, ny -> mascot.look(nx, ny) },
                        onRelease = { mascot.rest() },
                        onCheer = { mascot.cheer() }
                    )
                }

                Column(Modifier.width(112.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                    if (level != null) {
                        DoneButton {
                            val fraction = engine.paintedFraction()
                            val s = Scoring.starsFor(fraction)
                            if (s == 0) {
                                needMore = true
                            } else {
                                onFinished(s)
                                result = s
                                mascot.cheer()
                                GameAudio.cheer()
                                scope.launch {
                                    screenFx.confetti(screenW, 110, ColorPalettes.Rainbow)
                                    screenFx.firework(screenW * 0.25f, 220f, ColorPalettes.Rainbow)
                                    screenFx.firework(screenW * 0.75f, 180f, ColorPalettes.Rainbow)
                                }
                            }
                        }
                    } else {
                        Box(Modifier.size(1.dp))
                    }
                    if (buddy != null) {
                        val jump = remember { Animatable(0f) }
                        LaunchedEffect(mascot.cheerTick) {
                            if (mascot.cheerTick > 0f) {
                                jump.snapTo(1f)
                                jump.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow))
                            }
                        }
                        PetArt(
                            pet = buddy,
                            modifier = Modifier
                                .size(104.dp)
                                .bouncyClickable { mascot.cheer() },
                            alive = true,
                            hop = jump.value
                        )
                    } else {
                        PeekingKittenMascot(mascot)
                    }
                }
            }

            ColorDock(ui, world)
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
        if (ui.showRef && level != null) EnlargedReference(level, world, stars) { ui.showRef = false }

        ParticleLayer(screenFx, Modifier.fillMaxSize()) { w, _ -> screenW = w }
    }
}

@Composable
private fun TopBar(
    level: Level?,
    world: WorldType,
    ui: StudioUi,
    positionText: String,
    mascotState: com.tinypalette.app.ui.mascot.MascotState,
    hasPrev: Boolean,
    hasNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onHome: () -> Unit,
    onPaper: (CanvasPaperType) -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        SmilingSunMascot(mascotState, sizeDp = 76.dp)

        Surface(shape = RoundedCornerShape(26.dp), color = world.bannerColor, border = BorderStroke(3.dp, Color(0xFFFFD54F)), shadowElevation = 8.dp) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (level != null) {
                    RoundIcon(Icons.AutoMirrored.Filled.ArrowBack, "Previous picture", hasPrev, Color(0xFFFFB300), onPrev)
                    Text("$positionText  ${level.title}", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
                    RoundIcon(Icons.AutoMirrored.Filled.ArrowForward, "Next picture", hasNext, Color(0xFFFFB300), onNext)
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

        RoundIcon(Icons.Filled.Home, "Home", true, Color(0xFF43A047), onHome, 56)
    }
}

@Composable
internal fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, tint: Color, onClick: () -> Unit, dp: Int = 52) {
    Box(
        Modifier.size(dp.dp).alpha(if (enabled) 1f else 0.4f).bouncyClickable(enabled, onClick)
            .shadow(if (enabled) 4.dp else 0.dp, CircleShape).background(if (enabled) tint else Color(0xFFBDBDBD), CircleShape),
        contentAlignment = Alignment.Center
    ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size((dp * 0.55f).dp)) }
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
    onTouch: (Float, Float) -> Unit,
    onRelease: () -> Unit,
    onCheer: () -> Unit
) {
    val colorImage: ImageBitmap = remember(engine) { engine.colorBitmap.asImageBitmap() }
    val single = remember { IntArray(1) }

    Box(
        Modifier.aspectRatio(CanvasEngine.W.toFloat() / CanvasEngine.H)
            .shadow(12.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .border(6.dp, world.frameColor, RoundedCornerShape(24.dp))
    ) {
        Canvas(
            Modifier.fillMaxSize().pointerInputForPainting(engine, ui, ready, fx, single, onTouch, onRelease, onCheer)
        ) {
            engine.revision
            drawPaper(ui.paper)
            drawImage(colorImage, dstOffset = IntOffset.Zero, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
            engine.art?.let { drawImage(it.overlay.asImageBitmap(), dstOffset = IntOffset.Zero, dstSize = IntSize(size.width.toInt(), size.height.toInt())) }
        }
        ParticleLayer(fx, Modifier.fillMaxSize())
        if (!ready) Box(Modifier.fillMaxSize().background(Color(0x66FFFFFF)), contentAlignment = Alignment.Center) {
            Text("Getting your picture ready...", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF455A64))
        }
    }
}
