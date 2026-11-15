package com.tinypalette.app.ui.canvas

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinypalette.app.core.canvas.CanvasEngine
import com.tinypalette.app.core.canvas.ToolType
import com.tinypalette.app.core.theme.ColorPalettes
import com.tinypalette.app.data.model.Level
import com.tinypalette.app.data.vector.VectorPathTemplates
import com.tinypalette.app.ui.mascot.PeekingKittenMascot
import com.tinypalette.app.ui.mascot.SmilingSunMascot
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun DrawingStudioScreen(
    level: Level,
    currentIndex: Int,
    totalLevels: Int,
    hasPrevious: Boolean = true,
    hasNext: Boolean = true,
    onNavigatePrevious: () -> Unit = {},
    onNavigateNext: () -> Unit = {},
    onNavigateHome: () -> Unit,
    onLevelCompleted: (stars: Int) -> Unit
) {
    var activeTool by remember { mutableStateOf(ToolType.BRUSH) }
    var selectedColor by remember { mutableStateOf(Color(level.referenceColorPalette.firstOrNull() ?: 0xFFFF1744)) }
    var selectedBrushSize by remember { mutableStateOf(ColorPalettes.BrushSizes[1]) }
    
    var canvasEngine by remember { mutableStateOf<CanvasEngine?>(null) }
    var bitmapVersion by remember { mutableIntStateOf(0) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // Clickable Reference Modal State (Locks tools and canvas when open)
    var showEnlargedReference by remember { mutableStateOf(false) }

    // Particle animations on drawing/touch
    var particles by remember { mutableStateOf(listOf<CanvasParticle>()) }

    // Update color when switching level
    LaunchedEffect(level) {
        selectedColor = Color(level.referenceColorPalette.firstOrNull() ?: 0xFFFF1744)
    }

    // Initialize or resize CanvasEngine
    LaunchedEffect(canvasSize, level) {
        if (canvasSize.width > 0 && canvasSize.height > 0) {
            val engine = CanvasEngine(canvasSize.width, canvasSize.height)
            val path = VectorPathTemplates.generatePath(
                templateId = level.templateId,
                width = canvasSize.width.toFloat(),
                height = canvasSize.height.toFloat()
            )
            engine.setVectorLineArt(path)
            canvasEngine = engine
            bitmapVersion++
        }
    }

    // Particle life cycle cleanup loop
    LaunchedEffect(particles) {
        if (particles.isNotEmpty()) {
            delay(100)
            val now = System.currentTimeMillis()
            particles = particles.filter { now - it.creationTime < it.maxAgeMs }
        }
    }

    fun spawnParticles(x: Float, y: Float) {
        val now = System.currentTimeMillis()
        val newBatch = (0..3).map {
            CanvasParticle(
                id = Random.nextLong(),
                startX = x,
                startY = y,
                vx = Random.nextFloat() * 60f - 30f,
                vy = Random.nextFloat() * 60f - 30f,
                color = if (activeTool == ToolType.SPARKLE) {
                    ColorPalettes.RainbowColors.random()
                } else {
                    selectedColor
                },
                size = Random.nextFloat() * 10f + 6f,
                creationTime = now
            )
        }
        particles = (particles + newBatch).takeLast(25)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF29B6F6), Color(0xFF81C784), Color(0xFF43A047))
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Top Bar: Mascot Sun + Index & Title + Next/Prev Canvas Navigation + Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Top Left: Animated Smiling Sun
                SmilingSunMascot()

                // Center: Title Banner with Direct Next / Previous Navigation & Image Index
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF8D6E63), // Wood color
                    border = androidx.compose.foundation.BorderStroke(3.dp, Color(0xFFFFD54F)),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Previous Level Button
                        IconButton(
                            onClick = onNavigatePrevious,
                            enabled = hasPrevious,
                            modifier = Modifier
                                .size(36.dp)
                                .shadow(if (hasPrevious) 2.dp else 0.dp, CircleShape)
                                .background(if (hasPrevious) Color(0xFFFFB300) else Color(0xFFBDBDBD), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Previous Canvas",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // Index & Level Name
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "🎨 #${currentIndex} of ${totalLevels} • ${level.title}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }

                        // Next Level Button
                        IconButton(
                            onClick = onNavigateNext,
                            enabled = hasNext,
                            modifier = Modifier
                                .size(36.dp)
                                .shadow(if (hasNext) 2.dp else 0.dp, CircleShape)
                                .background(if (hasNext) Color(0xFFFFB300) else Color(0xFFBDBDBD), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Next Canvas",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // Top Right Action Buttons: Save & Home
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Save & Check Stars Button
                    IconButton(
                        onClick = {
                            val completeness = canvasEngine?.calculateColoredPercentage() ?: 0f
                            val stars = when {
                                completeness > 0.40f -> 3
                                completeness > 0.18f -> 2
                                else -> 1
                            }
                            onLevelCompleted(stars)
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(4.dp, CircleShape)
                            .background(Color(0xFF039BE5), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "Save & Score",
                            tint = Color.White
                        )
                    }

                    // Home Button
                    IconButton(
                        onClick = onNavigateHome,
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(4.dp, CircleShape)
                            .background(Color(0xFF4CAF50), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Home",
                            tint = Color.White
                        )
                    }
                }
            }

            // Main Canvas Row: Left Panel (Clickable Reference + Tools) + Right Big Canvas Surface
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left Column: Reference Card (Top) + Tools Card (Bottom)
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ReferenceCardView(
                        level = level,
                        onOpenEnlarged = { showEnlargedReference = true }
                    )
                    ToolBoxCardView(
                        activeTool = activeTool,
                        canUndo = canvasEngine?.canUndo() == true,
                        canRedo = canvasEngine?.canRedo() == true,
                        isLocked = showEnlargedReference,
                        onSelectTool = { activeTool = it },
                        onUndo = {
                            canvasEngine?.undo()
                            bitmapVersion++
                        },
                        onRedo = {
                            canvasEngine?.redo()
                            bitmapVersion++
                        },
                        onClear = {
                            canvasEngine?.clearColorLayer()
                            bitmapVersion++
                        }
                    )
                }

                // Center/Right Drawing Canvas Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .shadow(10.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White)
                        .border(6.dp, Color(0xFFFFB300), RoundedCornerShape(24.dp))
                        .onSizeChanged { canvasSize = it }
                ) {
                    canvasEngine?.let { engine ->
                        val bmp = engine.colorBitmap
                        key(bitmapVersion) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Drawing Canvas",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(activeTool, selectedColor, selectedBrushSize, showEnlargedReference) {
                                        if (!showEnlargedReference) {
                                            detectTapGestures { offset ->
                                                if (activeTool == ToolType.BUCKET_FILL) {
                                                    engine.onTouchDown(
                                                        offset.x,
                                                        offset.y,
                                                        activeTool,
                                                        selectedColor.toArgb(),
                                                        selectedBrushSize
                                                    )
                                                    spawnParticles(offset.x, offset.y)
                                                    bitmapVersion++
                                                }
                                            }
                                        }
                                    }
                                    .pointerInput(activeTool, selectedColor, selectedBrushSize, showEnlargedReference) {
                                        if (!showEnlargedReference) {
                                            detectDragGestures(
                                                onDragStart = { offset ->
                                                    engine.onTouchDown(
                                                        offset.x,
                                                        offset.y,
                                                        activeTool,
                                                        selectedColor.toArgb(),
                                                        selectedBrushSize
                                                    )
                                                    spawnParticles(offset.x, offset.y)
                                                    bitmapVersion++
                                                },
                                                onDrag = { change, _ ->
                                                    engine.onTouchMove(
                                                        change.position.x,
                                                        change.position.y,
                                                        activeTool,
                                                        selectedColor.toArgb(),
                                                        selectedBrushSize
                                                    )
                                                    if (Random.nextInt(4) == 0) {
                                                        spawnParticles(change.position.x, change.position.y)
                                                    }
                                                    bitmapVersion++
                                                },
                                                onDragEnd = {
                                                    engine.onTouchUp(
                                                        0f,
                                                        0f,
                                                        activeTool,
                                                        selectedColor.toArgb(),
                                                        selectedBrushSize
                                                    )
                                                    bitmapVersion++
                                                }
                                            )
                                        }
                                    }
                            )
                        }
                    }

                    // In-canvas interactive particle effect
                    InCanvasParticleEffect(particles = particles)

                    // Cute Mascot Peeking in the corner
                    PeekingKittenMascot(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 8.dp, bottom = 4.dp)
                    )
                }
            }

            // Bottom Dock: Color Palette Bar + Brush Size Selector
            BottomColorDockView(
                selectedColor = selectedColor,
                activeTool = activeTool,
                selectedBrushSize = selectedBrushSize,
                isLocked = showEnlargedReference,
                onSelectColor = {
                    selectedColor = it
                    if (activeTool == ToolType.ERASER) {
                        activeTool = ToolType.BRUSH
                    }
                },
                onSelectSparkle = {
                    activeTool = ToolType.SPARKLE
                },
                onSelectBrushSize = {
                    selectedBrushSize = it
                }
            )
        }

        // Enlarged Reference Modal (Locks tools and canvas while open)
        if (showEnlargedReference) {
            EnlargedReferenceModal(
                level = level,
                onClose = { showEnlargedReference = false }
            )
        }
    }
}
