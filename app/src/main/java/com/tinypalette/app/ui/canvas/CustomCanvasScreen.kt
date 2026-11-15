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
import androidx.compose.ui.draw.scale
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
import com.tinypalette.app.core.canvas.CanvasPaperType
import com.tinypalette.app.core.canvas.ToolType
import com.tinypalette.app.core.theme.ColorPalettes
import com.tinypalette.app.ui.mascot.SmilingSunMascot
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Creative Custom Canvas & Doodle Scribblepad Screen.
 * Fosters open-ended creativity with custom paper backgrounds, multi-brush simulation, and freehand drawing.
 */
@Composable
fun CustomCanvasScreen(
    onNavigateHome: () -> Unit
) {
    var activeTool by remember { mutableStateOf(ToolType.BRUSH) }
    var selectedColor by remember { mutableStateOf(Color(0xFFFF1744)) }
    var selectedBrushSize by remember { mutableStateOf(ColorPalettes.BrushSizes[1]) }
    var selectedPaperType by remember { mutableStateOf(CanvasPaperType.WHITE_PAPER) }

    var canvasEngine by remember { mutableStateOf<CanvasEngine?>(null) }
    var bitmapVersion by remember { mutableIntStateOf(0) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // Particle animations
    var particles by remember { mutableStateOf(listOf<CanvasParticle>()) }

    // Initialize or resize CanvasEngine
    LaunchedEffect(canvasSize, selectedPaperType) {
        if (canvasSize.width > 0 && canvasSize.height > 0) {
            val engine = CanvasEngine(canvasSize.width, canvasSize.height, selectedPaperType)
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
                    listOf(Color(0xFFAB47BC), Color(0xFF7E57C2), Color(0xFF5C6BC0))
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Top Bar: Mascot + Title + Paper Selector + Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Top Left: Smiling Sun
                SmilingSunMascot()

                // Center Title
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF5E35B1),
                    border = androidx.compose.foundation.BorderStroke(3.dp, Color(0xFFFFD54F)),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "✨ Doodle & Scribble Pad 🎨",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                }

                // Top Right: Home Button
                IconButton(
                    onClick = onNavigateHome,
                    modifier = Modifier
                        .size(46.dp)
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

            // Paper Styles Selector Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFEDE7F6),
                    border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFBA68C8)),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Paper:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFF4A148C)
                        )

                        PaperOptionButton(
                            title = "📄 Blank",
                            isSelected = selectedPaperType == CanvasPaperType.WHITE_PAPER,
                            onClick = {
                                selectedPaperType = CanvasPaperType.WHITE_PAPER
                                canvasEngine?.setPaperStyle(CanvasPaperType.WHITE_PAPER)
                                bitmapVersion++
                            }
                        )
                        PaperOptionButton(
                            title = "📐 Grid",
                            isSelected = selectedPaperType == CanvasPaperType.GRID_PAPER,
                            onClick = {
                                selectedPaperType = CanvasPaperType.GRID_PAPER
                                canvasEngine?.setPaperStyle(CanvasPaperType.GRID_PAPER)
                                bitmapVersion++
                            }
                        )
                        PaperOptionButton(
                            title = "⚬ Dots",
                            isSelected = selectedPaperType == CanvasPaperType.DOT_GRID,
                            onClick = {
                                selectedPaperType = CanvasPaperType.DOT_GRID
                                canvasEngine?.setPaperStyle(CanvasPaperType.DOT_GRID)
                                bitmapVersion++
                            }
                        )
                        PaperOptionButton(
                            title = "🖤 Blackboard",
                            isSelected = selectedPaperType == CanvasPaperType.BLACKBOARD,
                            onClick = {
                                selectedPaperType = CanvasPaperType.BLACKBOARD
                                canvasEngine?.setPaperStyle(CanvasPaperType.BLACKBOARD)
                                bitmapVersion++
                            }
                        )
                        PaperOptionButton(
                            title = "📒 Sketchpad",
                            isSelected = selectedPaperType == CanvasPaperType.SKETCH_PAD,
                            onClick = {
                                selectedPaperType = CanvasPaperType.SKETCH_PAD
                                canvasEngine?.setPaperStyle(CanvasPaperType.SKETCH_PAD)
                                bitmapVersion++
                            }
                        )
                    }
                }
            }

            // Main Canvas Row: Left Tools + Right Free Canvas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left Tools Card
                ToolBoxCardView(
                    activeTool = activeTool,
                    canUndo = canvasEngine?.canUndo() == true,
                    canRedo = canvasEngine?.canRedo() == true,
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

                // Drawing Canvas Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .shadow(10.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White)
                        .border(6.dp, Color(0xFFFFD54F), RoundedCornerShape(24.dp))
                        .onSizeChanged { canvasSize = it }
                ) {
                    canvasEngine?.let { engine ->
                        val bmp = engine.colorBitmap
                        key(bitmapVersion) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Doodle Canvas",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(activeTool, selectedColor, selectedBrushSize) {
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
                                    .pointerInput(activeTool, selectedColor, selectedBrushSize) {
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
                            )
                        }
                    }

                    // In-canvas particle sparkles
                    InCanvasParticleEffect(particles = particles)
                }
            }

            // Bottom Dock: Color Palette Bar + Brush Size Selector
            BottomColorDockView(
                selectedColor = selectedColor,
                activeTool = activeTool,
                selectedBrushSize = selectedBrushSize,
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
    }
}

@Composable
fun PaperOptionButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) Color(0xFF8E24AA) else Color.White,
        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCE93D8)),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) Color.White else Color(0xFF4A148C),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
