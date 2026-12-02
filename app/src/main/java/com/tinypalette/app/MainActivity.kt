package com.tinypalette.app

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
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
import com.tinypalette.app.ui.TabletOnlyScreen
import com.tinypalette.app.ui.canvas.StudioScreen
import com.tinypalette.app.ui.dialogs.ParentGateDialog
import com.tinypalette.app.ui.lock.ChargingScreen
import com.tinypalette.app.ui.lock.NewPetOverlay
import com.tinypalette.app.ui.lock.RestScreen
import com.tinypalette.app.ui.map.MapState
import com.tinypalette.app.ui.map.WorldMapScreen
import com.tinypalette.app.ui.pets.AnimalPlayScreen
import com.tinypalette.app.ui.pets.PetCornerScreen
import kotlinx.coroutines.delay

private sealed interface Screen {
    data object Map : Screen
    data class Picture(val levelId: Int) : Screen
    data object Doodle : Screen
    data object Pets : Screen
    data object Play : Screen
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
        repo = LevelRepository(PrefsProgressStorage(this), unlockAllForDemo = true)
        store = ArtStore(this)
        prefs = AppPrefs(this)
        pets = PetsRepository(prefs, repo.levels) { repo.starsOf(it) }
        guard = SessionGuard(prefs)
        // Plugging in locks the screen: save the painting first (SPEC C-3).
        charging = ChargingMonitor(this) { store.flushHook?.invoke() }
        GameAudio.init(this, prefs.soundOn())

        hideSystemUi()

        val resume = ResumeCodec.decode(prefs.loadResume()) { repo.isLevelUnlocked(it) }

        setContent {
            val config = LocalConfiguration.current
            var screen by remember { mutableStateOf(startScreen(resume)) }
            var world by remember { mutableStateOf(resume.levelId.let { id -> repo.levelById(id)?.world } ?: WorldType.SAFARI) }
            var showGate by remember { mutableStateOf(false) }
            var showRestGate by remember { mutableStateOf(false) }
            var newPet by remember { mutableStateOf<PetType?>(null) }
            var locked by remember { mutableStateOf(KioskManager.isLocked(this)) }
            var paperIdx by remember { mutableIntStateOf(repo.paperIndex().coerceIn(0, ColorPalettes.Papers.lastIndex)) }
            var restLeft by remember { mutableLongStateOf(guard.restRemainingMs(System.currentTimeMillis())) }
            var soundOn by remember { mutableStateOf(prefs.soundOn()) }
            val stars by repo.stars.collectAsState()
            val buddy by pets.buddy.collectAsState()
            val earned by pets.earned.collectAsState()
            val isCharging = charging.charging
            val resting = restLeft > 0L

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

            // Background tune follows the world on screen. Silent while resting, charging or in the background.
            val musicWorld = when (screen) {
                Screen.Play -> WorldType.GARDEN
                Screen.Pets -> WorldType.GARDEN
                Screen.Doodle -> WorldType.CHIBI
                else -> world
            }
            val silent = resting || isCharging
            LaunchedEffect(musicWorld, silent, inForeground) {
                GameAudio.setMusic(if (silent || !inForeground) null else musicWorld)
            }

            TinyPaletteTheme(world) {
                if (config.smallestScreenWidthDp < 600) {
                    TabletOnlyScreen()
                    return@TinyPaletteTheme
                }
                Box(Modifier.fillMaxSize()) {
                    @OptIn(ExperimentalAnimationApi::class)
                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = {
                            (fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.9f)) togetherWith
                                (fadeOut(tween(220)) + scaleOut(tween(220), targetScale = 1.08f))
                        },
                        label = "screens"
                    ) { s ->
                        when (s) {
                            Screen.Map -> WorldMapScreen(
                                state = MapState(
                                    world = world,
                                    levels = repo.levelsIn(world),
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
                                onOpenPlay = { screen = Screen.Play },
                                onSelectWorld = { world = it },
                                onSelectLevel = { screen = Screen.Picture(it.id) },
                                onOpenDoodle = { screen = Screen.Doodle },
                                onOpenPets = { screen = Screen.Pets },
                                onOpenParent = { showGate = true }
                            )
                            is Screen.Picture -> {
                                val level = repo.levelById(s.levelId)!!
                                val prev = repo.previousOf(level.id)
                                val next = repo.nextUnlockedAfter(level.id)
                                StudioScreen(
                                    level = level, world = level.world, stars = stars[level.id] ?: 0,
                                    positionText = "${level.id}/${repo.levels.size}",
                                    hasPrev = prev != null, hasNext = next != null,
                                    store = store, buddy = buddy,
                                    initialPaper = CanvasPaperType.WHITE_PAPER, onPaperChanged = {},
                                    onPrev = { prev?.let { world = it.world; screen = Screen.Picture(it.id) } },
                                    onNext = { next?.let { world = it.world; screen = Screen.Picture(it.id) } },
                                    onHome = { screen = Screen.Map },
                                    onFinished = {
                                        repo.complete(level.id, it)
                                        pets.refresh().firstOrNull()?.let { pet -> newPet = pet } // P-3
                                    }
                                )
                            }
                            Screen.Doodle -> StudioScreen(
                                level = null, world = WorldType.CHIBI, stars = 0, positionText = "",
                                hasPrev = false, hasNext = false, store = store, buddy = buddy,
                                initialPaper = ColorPalettes.Papers[paperIdx].first,
                                onPaperChanged = { p ->
                                    paperIdx = ColorPalettes.Papers.indexOfFirst { it.first == p }.coerceAtLeast(0)
                                    repo.setPaperIndex(paperIdx)
                                },
                                onPrev = {}, onNext = {}, onHome = { screen = Screen.Map }, onFinished = {}
                            )
                            Screen.Pets -> PetCornerScreen(pets = pets, onHome = { screen = Screen.Map })
                            Screen.Play -> AnimalPlayScreen(
                                soundOn = soundOn,
                                onToggleSound = {
                                    soundOn = !soundOn
                                    prefs.setSoundOn(soundOn)
                                    GameAudio.setEnabled(soundOn)
                                },
                                onHome = { screen = Screen.Map }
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
                    newPet?.let { pet -> NewPetOverlay(pet) { newPet = null } }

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
                    if (isCharging) ChargingScreen()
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
