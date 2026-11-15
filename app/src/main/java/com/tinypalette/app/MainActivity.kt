package com.tinypalette.app

import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.tinypalette.app.core.kiosk.KioskManager
import com.tinypalette.app.core.theme.TinyPaletteTheme
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.model.Level
import com.tinypalette.app.data.repository.LevelRepository
import com.tinypalette.app.ui.canvas.CustomCanvasScreen
import com.tinypalette.app.ui.canvas.DrawingStudioScreen
import com.tinypalette.app.ui.dialogs.LevelCompletedDialog
import com.tinypalette.app.ui.dialogs.ParentLockDialog
import com.tinypalette.app.ui.map.WorldMapScreen

class MainActivity : ComponentActivity() {

    private val levelRepository = LevelRepository()
    private var isKioskActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemUI()

        setContent {
            val levels by levelRepository.levelsFlow.collectAsState()
            val progress by levelRepository.userProgress.collectAsState()

            var activeWorld by remember { mutableStateOf(WorldType.SAFARI_EXPLORER) }
            var activeLevel by remember { mutableStateOf<Level?>(null) }
            var isDoodleMode by remember { mutableStateOf(false) }
            var completedStarsEarned by remember { mutableStateOf<Int?>(null) }
            var showParentGate by remember { mutableStateOf(false) }

            TinyPaletteTheme(worldTheme = activeWorld) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    when {
                        isDoodleMode -> {
                            // Dedicated Custom Canvas & Doodle Scribblepad
                            CustomCanvasScreen(
                                onNavigateHome = { isDoodleMode = false }
                            )
                        }
                        activeLevel == null -> {
                            // World Map View
                            WorldMapScreen(
                                currentWorld = activeWorld,
                                levels = levels,
                                progress = progress,
                                onSelectWorld = { activeWorld = it },
                                onSelectLevel = { level ->
                                    activeWorld = level.worldType
                                    activeLevel = level
                                },
                                onOpenDoodlePad = { isDoodleMode = true },
                                onOpenParentLock = { showParentGate = true }
                            )
                        }
                        else -> {
                            // Drawing Studio View with Direct Next/Prev Navigation & Indexing
                            val currentLevel = activeLevel!!
                            val currentIndex = levels.indexOfFirst { it.id == currentLevel.id }.takeIf { it >= 0 } ?: 0
                            val totalLevels = levels.size

                            DrawingStudioScreen(
                                level = currentLevel,
                                currentIndex = currentIndex + 1,
                                totalLevels = totalLevels,
                                hasPrevious = currentIndex > 0,
                                hasNext = currentIndex < levels.size - 1,
                                onNavigatePrevious = {
                                    if (currentIndex > 0) {
                                        val prevLevel = levels[currentIndex - 1]
                                        activeLevel = prevLevel
                                        activeWorld = prevLevel.worldType
                                    }
                                },
                                onNavigateNext = {
                                    if (currentIndex < levels.size - 1) {
                                        val nextLevel = levels[currentIndex + 1]
                                        activeLevel = nextLevel
                                        activeWorld = nextLevel.worldType
                                    }
                                },
                                onNavigateHome = { activeLevel = null },
                                onLevelCompleted = { stars ->
                                    levelRepository.completeLevel(currentLevel.id, stars)
                                    completedStarsEarned = stars
                                }
                            )
                        }
                    }

                    // Level Completed Reward Dialog
                    completedStarsEarned?.let { stars ->
                        LevelCompletedDialog(
                            starsEarned = stars,
                            onNextLevel = {
                                val currentId = activeLevel?.id ?: 1
                                val next = levelRepository.getLevelById(currentId + 1)
                                if (next != null && next.isUnlocked) {
                                    activeLevel = next
                                    activeWorld = next.worldType
                                } else {
                                    activeLevel = null
                                }
                                completedStarsEarned = null
                            },
                            onReplay = {
                                completedStarsEarned = null
                            },
                            onGoHome = {
                                completedStarsEarned = null
                                activeLevel = null
                            }
                        )
                    }

                    // Parent Gate & Kiosk Lock Dialog
                    if (showParentGate) {
                        ParentLockDialog(
                            onDismiss = { showParentGate = false },
                            onToggleKioskMode = {
                                if (isKioskActive) {
                                    KioskManager.stopKioskMode(this@MainActivity)
                                    isKioskActive = false
                                } else {
                                    KioskManager.startKioskMode(this@MainActivity)
                                    isKioskActive = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemUI()
        }
    }

    private fun hideSystemUI() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
            )
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        }
    }
}
