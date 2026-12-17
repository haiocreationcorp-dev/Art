package com.tinypalette.app

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.tinypalette.app.core.audio.BirdChime
import com.tinypalette.app.core.audio.GameAudio
import com.tinypalette.app.core.canvas.CanvasPaperType
import com.tinypalette.app.core.kiosk.KioskManager
import com.tinypalette.app.core.power.ChargingMonitor
import com.tinypalette.app.core.session.SessionGuard
import com.tinypalette.app.core.theme.ColorPalettes
import com.tinypalette.app.core.theme.TinyPaletteTheme
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.AppPrefs
import com.tinypalette.app.data.ArtStore
import com.tinypalette.app.data.ResumeCodec
import com.tinypalette.app.data.ResumeTarget
import com.tinypalette.app.data.pets.PetType
import com.tinypalette.app.data.pets.PetsRepository
import com.tinypalette.app.data.repository.LevelRepository
import com.tinypalette.app.data.repository.PrefsProgressStorage
import com.tinypalette.app.ui.canvas.StudioScreen
import com.tinypalette.app.ui.dialogs.ParentGateDialog
import com.tinypalette.app.ui.lock.ChargingScreen
import com.tinypalette.app.ui.lock.NewPetOverlay
import com.tinypalette.app.ui.lock.RestScreen
import com.tinypalette.app.ui.map.MapState
import com.tinypalette.app.ui.map.WorldMapScreen
import com.tinypalette.app.ui.pets.HurdleGameScreen
import com.tinypalette.app.ui.pets.PetCornerScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface Screen {
    data object Map : Screen
    data class Picture(val levelId: Int) : Screen
    data object Doodle : Screen
    data object Pets : Screen
    data object Game : Screen
}

/** Full-screen toto banner + tagline on the brand yellow — matches the native launch window.
 *  The sticker zooms out (starts enlarged, settles to rest) and fades in; the tagline follows. */
@Composable
private fun SplashOverlay() {
    // Smooth fade + gentle rise (no big zoom). Robust against the heavy compose happening behind.
    val reveal = remember { Animatable(0f) }
    val tagAlpha = remember { Animatable(0f) }
    val brandAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { reveal.animateTo(1f, tween(620, easing = FastOutSlowInEasing)) }
        delay(430)
        launch { tagAlpha.animateTo(1f, tween(450)) }
        delay(260)
        brandAlpha.animateTo(1f, tween(400))
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFFFCE302)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.offset(y = (-40).dp)
        ) {
            Image(
                painter = painterResource(R.drawable.splash_logo),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .graphicsLayer {
                        val s = 0.94f + 0.06f * reveal.value
                        scaleX = s
                        scaleY = s
                        alpha = reveal.value
                        translationY = (1f - reveal.value) * 26.dp.toPx()
                    }
            )
            Text(
                text = "Colors to Paint, Pets to Play",
                color = Color(0xFF17224A),
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 2.dp, start = 24.dp, end = 24.dp)
                    .graphicsLayer { alpha = tagAlpha.value }
            )
        }
        // Company credit, pinned to the bottom of the splash.
        Text(
            text = "Powered by HAIO",
            color = Color(0xFF2A3A6B),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 22.dp)
                .graphicsLayer { alpha = brandAlpha.value }
        )
    }
}

class MainActivity : ComponentActivity() {

    private lateinit var repo: LevelRepository
    private lateinit var store: ArtStore
    private lateinit var prefs: AppPrefs
    private lateinit var pets: PetsRepository
    private lateinit var guard: SessionGuard
    private lateinit var charging: ChargingMonitor

    @Volatile
    private var foreground = false

    /** Observable twin of [foreground], so the music can pause when the app is hidden. */
    private var inForeground by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The launch (splash) theme painted the toto logo on yellow during cold start; now that the
        // activity window is up, drop back to the normal theme so screen transitions use the plain
        // canvas background. The Compose splash overlay keeps the logo visible across the handover.
        setTheme(R.style.Theme_TinyPalette)
        repo = LevelRepository(PrefsProgressStorage(this), unlockAllForDemo = true)
        store = ArtStore(this)
        prefs = AppPrefs(this)
        pets = PetsRepository(prefs, repo.levels) { repo.starsOf(it) }
        // Award pets for any world already finished (e.g. after a pet line-up change) — silently, no celebration.
        pets.refresh()
        guard = SessionGuard(prefs)
        // Plugging in locks the screen: save the painting first (SPEC C-3).
        charging = ChargingMonitor(this) { store.flushHook?.invoke() }
        // Audio setup (SoundPool build + clip loading) is off the launch critical path so the first
        // frame — the splash banner — draws sooner and the yellow system-splash flashes by faster.
        val soundOn = prefs.soundOn()
        Thread { GameAudio.init(applicationContext, soundOn) }.start()

        hideSystemUi()

        val resume = ResumeCodec.decode(prefs.loadResume()) { repo.isLevelUnlocked(it) }

        setContent {
            // Splash: hold the toto banner briefly, then fade through to the app UI. The timer
            // starts on the first rendered frame (withFrameNanos) so the banner is guaranteed its
            // full on-screen time even when a cold start is slow — otherwise the delay could burn
            // down behind the system splash and the banner would never actually be seen.
            var showSplash by remember { mutableStateOf(true) }
            // Paint the splash banner on the very first frame, THEN compose the (heavy) app screens
            // behind it — the resumed painting builds region maps and bitmaps, which otherwise block
            // the first frame and keep the yellow system-splash on screen for seconds.
            var appReady by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                withFrameNanos { }   // splash is now on screen
                delay(1100)          // let the entrance animation finish smoothly BEFORE the heavy
                                     // screen composition runs (it briefly blocks the main thread)
                appReady = true
            }
            LaunchedEffect(Unit) {
                withFrameNanos { }   // splash is painted
                delay(900)           // wait until the TotoPaint banner has fully settled ("fixed")
                delay(1500)          // hold it steady for 1.5 s
                showSplash = false   // then fade through to the app UI
            }

            var screen by remember { mutableStateOf(startScreen(resume)) }
            // On a fresh launch (no mid-picture resume) the home shelf shows a RANDOM world's theme
            // instead of always Safari; resuming into a picture still themes to that picture's world.
            var world by remember { mutableStateOf(resume.levelId.let { id -> repo.levelById(id)?.world } ?: repo.levels.map { it.world }.distinct().random()) }
            // Where the map should land when we return to it: which book (null = the shelf) and which
            // page to scroll near. [mapResumeKey] bumps on every return so the map re-applies it.
            var mapWorld by remember { mutableStateOf<WorldType?>(null) }
            var mapLevel by remember { mutableStateOf<Int?>(null) }
            var mapResumeKey by remember { mutableIntStateOf(0) }
            var showGate by remember { mutableStateOf(false) }
            var showRestGate by remember { mutableStateOf(false) }
            var newPet by remember { mutableStateOf<PetType?>(null) }
            // Pet to spotlight the next time the Pet Corner opens (set by the "See in Pet Corner"
            // button on the new-pet celebration). Cleared by the screen itself when the reveal
            // animation finishes.
            var revealPet by remember { mutableStateOf<PetType?>(null) }
            var locked by remember { mutableStateOf(KioskManager.isLocked(this)) }
            var paperIdx by remember { mutableIntStateOf(repo.paperIndex().coerceIn(0, ColorPalettes.Papers.lastIndex)) }
            var restLeft by remember { mutableLongStateOf(guard.restRemainingMs(System.currentTimeMillis())) }
            var soundOn by remember { mutableStateOf(prefs.soundOn()) }
            val stars by repo.stars.collectAsState()
            val buddy by pets.buddy.collectAsState()
            val earned by pets.earned.collectAsState()
            val isCharging = charging.charging
            // DEV MODE: rest-time lock disabled — re-enable (restLeft > 0L) before release.
            val resting = false

            // Remember where the child is, so the next launch continues there (SPEC R-2).
            LaunchedEffect(screen) {
                prefs.saveResume(
                    when (val s = screen) {
                        is Screen.Picture -> ResumeTarget.picture(s.levelId)
                        Screen.Doodle -> ResumeTarget.Doodle
                        else -> ResumeTarget.Map
                    }
                )
            }

            // Play-time clock: counts only while visible, unlocked and not charging (S-1).
            LaunchedEffect(Unit) {
                var last = SystemClock.elapsedRealtime()
                while (true) {
                    delay(1_000)
                    val tick = SystemClock.elapsedRealtime()
                    val delta = (tick - last).coerceIn(0L, 5_000L)
                    last = tick
                    val now = System.currentTimeMillis()
                    val before = restLeft
                    if (before == 0L && foreground && !charging.charging) {
                        if (guard.addPlayTime(delta, now)) store.flushHook?.invoke() // S-6
                    }
                    restLeft = guard.restRemainingMs(now)
                    if (before > 0L && restLeft == 0L) BirdChime.play() // rest is over (N-1)
                }
            }

            // Chime when the app is ready: at launch ...
            LaunchedEffect(Unit) {
                if (!charging.charging && !resting) BirdChime.play()
            }
            // ... and when the charger is unplugged.
            var wasCharging by remember { mutableStateOf(isCharging) }
            LaunchedEffect(isCharging) {
                if (wasCharging && !isCharging && !resting) BirdChime.play()
                wasCharging = isCharging
            }

            // Background tune removed — the generated per-world music was unpleasant. The app now plays
            // only the UI and tool sound effects; keep the music track silent.
            LaunchedEffect(Unit) { GameAudio.setMusic(null) }

            Box(Modifier.fillMaxSize()) {
              if (appReady) {
                TinyPaletteTheme(world) {
                Box(Modifier.fillMaxSize()) {
                    @OptIn(ExperimentalAnimationApi::class)
                    AnimatedContent(
                        targetState = screen,
                        // All numbered pictures share ONE content slot: paging to the next/previous
                        // picture within a book keeps the same key, so AnimatedContent runs no
                        // whole-screen transition and does NOT rebuild the studio shell (themed
                        // background, tool rail, colour strip, arrows) — only the canvas content
                        // updates. Switching between different screens (Map/Picture/Doodle/…) still
                        // animates as before.
                        contentKey = { if (it is Screen.Picture) "picture" else it },
                        transitionSpec = {
                            (fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.9f)) togetherWith
                                (fadeOut(tween(220)) + scaleOut(tween(220), targetScale = 1.08f))
                        },
                        label = "screens"
                    ) { s ->
                        when (s) {
                            Screen.Map -> WorldMapScreen(
                                store = store,
                                initialOpenWorld = mapWorld,
                                focusLevelId = mapLevel,
                                resumeKey = mapResumeKey,
                                state = MapState(
                                    world = world,
                                    levels = repo.levels,
                                    starsOf = { stars[it] ?: 0 },
                                    isLevelOpen = { repo.isLevelUnlocked(it) },
                                    isWorldOpen = { repo.isWorldUnlocked(it) },
                                    starsNeeded = { repo.starsNeededFor(it) },
                                    nextToPlay = repo.nextToPlay(world),
                                    totalStars = stars.values.sum(),
                                    buddy = buddy,
                                    petsEarned = earned.size,
                                    soundOn = soundOn
                                ),
                                onToggleSound = {
                                    soundOn = !soundOn
                                    prefs.setSoundOn(soundOn)
                                    GameAudio.setEnabled(soundOn)
                                },
                                onOpenGame = { screen = Screen.Game },
                                onSelectWorld = { world = it },
                                onSelectLevel = { screen = Screen.Picture(it.id) },
                                onOpenDoodle = { screen = Screen.Doodle },
                                onOpenPets = { screen = Screen.Pets },
                                onOpenParent = { showGate = true },
                                onExit = { finish() }
                            )
                            is Screen.Picture -> {
                                val level = repo.levelById(s.levelId)!!
                                // Page navigation stays inside the current world.
                                val prev = repo.previousInWorld(level.id)
                                val next = repo.nextUnlockedInWorld(level.id)
                                StudioScreen(
                                    level = level, world = level.world, stars = stars[level.id] ?: 0,
                                    hasPrev = prev != null, hasNext = next != null,
                                    store = store, buddy = buddy,
                                    nextTemplateId = next?.templateId, prevTemplateId = prev?.templateId,
                                    initialPaper = CanvasPaperType.WHITE_PAPER, onPaperChanged = {},
                                    onPrev = { prev?.let { world = it.world; screen = Screen.Picture(it.id) } },
                                    onNext = { next?.let { world = it.world; screen = Screen.Picture(it.id) } },
                                    // One back step opens this book's page list (scrolled to this page);
                                    // a second back (the page list's own back) reaches the book shelf.
                                    onBack = { mapWorld = level.world; mapLevel = level.id; mapResumeKey++; screen = Screen.Map },
                                    // Home jumps straight out to the shelf of books.
                                    onHome = { mapWorld = null; mapLevel = null; mapResumeKey++; screen = Screen.Map },
                                    onFinished = {
                                        repo.complete(level.id, it)
                                        pets.refresh().firstOrNull()?.let { pet -> newPet = pet } // P-3
                                    }
                                )
                            }
                            Screen.Doodle -> StudioScreen(
                                level = null, world = WorldType.CHIBI, stars = 0,
                                hasPrev = false, hasNext = false, store = store, buddy = buddy,
                                initialPaper = ColorPalettes.Papers[paperIdx].first,
                                onPaperChanged = { p ->
                                    paperIdx = ColorPalettes.Papers.indexOfFirst { it.first == p }.coerceAtLeast(0)
                                    repo.setPaperIndex(paperIdx)
                                },
                                onPrev = {}, onNext = {},
                                onBack = { mapWorld = null; mapLevel = null; mapResumeKey++; screen = Screen.Map },
                                onHome = { mapWorld = null; mapLevel = null; mapResumeKey++; screen = Screen.Map }, onFinished = {}
                            )
                            Screen.Pets -> PetCornerScreen(
                                pets = pets,
                                onHome = { mapWorld = null; mapLevel = null; mapResumeKey++; screen = Screen.Map },
                                reveal = revealPet,
                                onRevealConsumed = { revealPet = null }
                            )
                            Screen.Game -> HurdleGameScreen(
                                pets = pets,
                                soundOn = soundOn,
                                onToggleSound = {
                                    soundOn = !soundOn
                                    prefs.setSoundOn(soundOn)
                                    GameAudio.setEnabled(soundOn)
                                },
                                onHome = { mapWorld = null; mapLevel = null; mapResumeKey++; screen = Screen.Map },
                                loadBest = { pet -> prefs.loadBestScore(pet.name) },
                                saveBest = { pet, value -> prefs.saveBestScore(pet.name, value) }
                            )
                        }
                    }
                    if (showGate) {
                        ParentGateDialog(
                            locked = locked,
                            onDismiss = { showGate = false },
                            onToggleLock = {
                                if (locked) KioskManager.unlock(this@MainActivity) else KioskManager.lock(this@MainActivity)
                                locked = !locked
                            }
                        )
                    }
                    newPet?.let { pet ->
                        NewPetOverlay(
                            pet = pet,
                            onThanks = { newPet = null },
                            onSeeInPetCorner = {
                                // Dismiss the overlay, remember the pet to spotlight, and jump
                                // straight to the Pet Corner so the child can see their new friend.
                                revealPet = pet
                                newPet = null
                                mapWorld = null; mapLevel = null; mapResumeKey++
                                screen = Screen.Pets
                            }
                        )
                    }

                    // Lock screens sit on top of everything and swallow every touch and back press.
                    if (resting || isCharging) BackHandler {}
                    if (resting && !isCharging) {
                        RestScreen(remainingMs = restLeft, onGrownUp = { showRestGate = true })
                        if (showRestGate) {
                            ParentGateDialog(
                                locked = true,
                                onDismiss = { showRestGate = false },
                                onToggleLock = {
                                    guard.grownUpOverride(System.currentTimeMillis()) // S-3
                                    restLeft = 0L
                                    BirdChime.play()
                                }
                            )
                        }
                    }
                    // DEV MODE: charging lock disabled — re-enable before release
                    // if (isCharging) ChargingScreen()
                }
                }
              }

                    // Splash logo sits above everything and fades away once the app is ready.
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(tween(0)),
                        exit = fadeOut(tween(450)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        SplashOverlay()
                    }
            }
        }
    }

    private fun startScreen(target: ResumeTarget): Screen = when (target.kind) {
        ResumeTarget.Kind.PICTURE -> Screen.Picture(target.levelId)
        ResumeTarget.Kind.DOODLE -> Screen.Doodle
        ResumeTarget.Kind.MAP -> Screen.Map
    }

    override fun onStart() {
        super.onStart()
        foreground = true
        inForeground = true
        guard.onAppOpened(System.currentTimeMillis())
        charging.start()
    }

    override fun onStop() {
        foreground = false
        inForeground = false
        charging.stop()
        store.flushHook?.invoke()
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUi()
    }

    private fun hideSystemUi() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).let {
            it.hide(WindowInsetsCompat.Type.systemBars())
            it.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}
