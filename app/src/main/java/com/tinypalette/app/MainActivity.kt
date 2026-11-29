package com.tinypalette.app

import android.os.Bundle
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.ComponentActivity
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import com.tinypalette.app.core.canvas.CanvasPaperType
import com.tinypalette.app.core.kiosk.KioskManager
import com.tinypalette.app.core.theme.ColorPalettes
import com.tinypalette.app.core.theme.TinyPaletteTheme
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.ArtStore
import com.tinypalette.app.data.model.Level
import com.tinypalette.app.data.repository.LevelRepository
import com.tinypalette.app.data.repository.PrefsProgressStorage
import com.tinypalette.app.ui.TabletOnlyScreen
import com.tinypalette.app.ui.canvas.StudioScreen
import com.tinypalette.app.ui.dialogs.ParentGateDialog
import com.tinypalette.app.ui.map.MapState
import com.tinypalette.app.ui.map.WorldMapScreen

private sealed interface Screen {
    data object Map : Screen
    data class Picture(val levelId: Int) : Screen
    data object Doodle : Screen
}

class MainActivity : ComponentActivity() {

    private lateinit var repo: LevelRepository
    private lateinit var store: ArtStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = LevelRepository(PrefsProgressStorage(this))
        store = ArtStore(this)
        hideSystemUi()

        setContent {
            val config = LocalConfiguration.current
            var screen by remember { mutableStateOf<Screen>(Screen.Map) }
            var world by remember { mutableStateOf(WorldType.SAFARI) }
            var showGate by remember { mutableStateOf(false) }
            var locked by remember { mutableStateOf(KioskManager.isLocked(this)) }
            var paperIdx by remember { mutableIntStateOf(repo.paperIndex().coerceIn(0, ColorPalettes.Papers.lastIndex)) }
            val stars by repo.stars.collectAsState()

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
                                    totalStars = stars.values.sum()
                                ),
                                onSelectWorld = { world = it },
                                onSelectLevel = { screen = Screen.Picture(it.id) },
                                onOpenDoodle = { screen = Screen.Doodle },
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
                                    store = store, initialPaper = CanvasPaperType.WHITE_PAPER, onPaperChanged = {},
                                    onPrev = { prev?.let { world = it.world; screen = Screen.Picture(it.id) } },
                                    onNext = { next?.let { world = it.world; screen = Screen.Picture(it.id) } },
                                    onHome = { screen = Screen.Map },
                                    onFinished = { repo.complete(level.id, it) }
                                )
                            }
                            Screen.Doodle -> StudioScreen(
                                level = null, world = WorldType.CHIBI, stars = 0, positionText = "",
                                hasPrev = false, hasNext = false, store = store,
                                initialPaper = ColorPalettes.Papers[paperIdx].first,
                                onPaperChanged = { p ->
                                    paperIdx = ColorPalettes.Papers.indexOfFirst { it.first == p }.coerceAtLeast(0)
                                    repo.setPaperIndex(paperIdx)
                                },
                                onPrev = {}, onNext = {}, onHome = { screen = Screen.Map }, onFinished = {}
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
                }
            }
        }
    }

    override fun onStop() {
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
