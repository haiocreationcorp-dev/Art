package com.tinypalette.app.ui.canvas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinypalette.app.core.canvas.ToolType
import com.tinypalette.app.core.theme.ColorPalettes

/**
 * Enhanced Tools Card with Pencil, Crayon, Pen, Brush, Bucket, Eraser, Sparkle, Undo, Redo, Clear.
 * Supports tool locking when enlarged reference is open.
 */
@Composable
fun ToolBoxCardView(
    activeTool: ToolType,
    canUndo: Boolean,
    canRedo: Boolean,
    isLocked: Boolean = false,
    onSelectTool: (ToolType) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFF3E5F5), // Soft pastel purple
        border = androidx.compose.foundation.BorderStroke(3.dp, if (isLocked) Color.Gray else Color(0xFFBA68C8)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .width(170.dp)
            .wrapContentHeight()
            .alpha(if (isLocked) 0.6f else 1f)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            // Header Badge
            Surface(
                shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
                color = if (isLocked) Color(0xFF757575) else Color(0xFF8E24AA),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isLocked) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = if (isLocked) "Locked 🔒" else "Tools 🖌️",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Tool Buttons Grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Row 1: Pencil, Crayon, Pen
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ToolButton(
                        icon = Icons.Default.Edit,
                        label = "Pencil",
                        isSelected = activeTool == ToolType.PENCIL,
                        isEnabled = !isLocked,
                        accentColor = Color(0xFFFF9800),
                        onClick = { onSelectTool(ToolType.PENCIL) }
                    )
                    ToolButton(
                        icon = Icons.Default.Create,
                        label = "Crayon",
                        isSelected = activeTool == ToolType.CRAYON,
                        isEnabled = !isLocked,
                        accentColor = Color(0xFFE91E63),
                        onClick = { onSelectTool(ToolType.CRAYON) }
                    )
                    ToolButton(
                        icon = Icons.Default.DriveFileRenameOutline,
                        label = "Pen",
                        isSelected = activeTool == ToolType.PEN,
                        isEnabled = !isLocked,
                        accentColor = Color(0xFF673AB7),
                        onClick = { onSelectTool(ToolType.PEN) }
                    )
                }

                // Row 2: Brush, Eraser, Bucket
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ToolButton(
                        icon = Icons.Default.Brush,
                        label = "Brush",
                        isSelected = activeTool == ToolType.BRUSH,
                        isEnabled = !isLocked,
                        accentColor = Color(0xFF29B6F6),
                        onClick = { onSelectTool(ToolType.BRUSH) }
                    )
                    ToolButton(
                        icon = Icons.Default.AutoFixNormal,
                        label = "Eraser",
                        isSelected = activeTool == ToolType.ERASER,
                        isEnabled = !isLocked,
                        accentColor = Color(0xFFFF4081),
                        onClick = { onSelectTool(ToolType.ERASER) }
                    )
                    ToolButton(
                        icon = Icons.Default.FormatColorFill,
                        label = "Bucket",
                        isSelected = activeTool == ToolType.BUCKET_FILL,
                        isEnabled = !isLocked,
                        accentColor = Color(0xFF4CAF50),
                        onClick = { onSelectTool(ToolType.BUCKET_FILL) }
                    )
                }

                // Row 3: Undo, Redo, Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ToolButton(
                        icon = Icons.Default.Undo,
                        label = "Undo",
                        isEnabled = canUndo && !isLocked,
                        accentColor = Color(0xFF1E88E5),
                        onClick = onUndo
                    )
                    ToolButton(
                        icon = Icons.Default.Redo,
                        label = "Redo",
                        isEnabled = canRedo && !isLocked,
                        accentColor = Color(0xFF78909C),
                        onClick = onRedo
                    )
                    ToolButton(
                        icon = Icons.Default.Delete,
                        label = "Clear",
                        isEnabled = !isLocked,
                        accentColor = Color(0xFFE53935),
                        onClick = onClear
                    )
                }
            }
        }
    }
}

@Composable
fun ToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String = "",
    isSelected: Boolean = false,
    isEnabled: Boolean = true,
    accentColor: Color,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(if (isSelected) 1.15f else 1.0f, label = "tool_scale")

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) accentColor else Color.White,
        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, Color.White) else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE0E0E0)),
        shadowElevation = if (isSelected) 4.dp else 1.dp,
        modifier = Modifier
            .size(38.dp)
            .scale(scale)
            .clickable(enabled = isEnabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSelected) Color.White else if (isEnabled) accentColor else Color(0xFFBDBDBD),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Bottom Color Swatches Bar + 4-Size Brush Selector Dock
 */
@Composable
fun BottomColorDockView(
    selectedColor: Color,
    activeTool: ToolType,
    selectedBrushSize: Float,
    isLocked: Boolean = false,
    onSelectColor: (Color) -> Unit,
    onSelectSparkle: () -> Unit,
    onSelectBrushSize: (Float) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .alpha(if (isLocked) 0.6f else 1f),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Color Palette Bar
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFFFF9C4), // Cream Butter
            border = androidx.compose.foundation.BorderStroke(3.dp, Color(0xFFFFB300)),
            shadowElevation = 6.dp,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Badge
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFF4081)
                ) {
                    Text(
                        text = "🎨 Colors",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Swatch Dots
                ColorPalettes.StandardColors.forEach { color ->
                    val isSelected = selectedColor == color && activeTool != ToolType.SPARKLE
                    val scale by animateFloatAsState(if (isSelected) 1.25f else 1.0f, label = "swatch_scale")

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .scale(scale)
                            .shadow(if (isSelected) 6.dp else 2.dp, CircleShape)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (isSelected) 3.dp else 1.5.dp,
                                color = if (isSelected) Color(0xFF212121) else Color.White,
                                shape = CircleShape
                            )
                            .clickable(enabled = !isLocked) { onSelectColor(color) }
                    )
                }

                // Rainbow Sparkle Swatch
                val isSparkleSelected = activeTool == ToolType.SPARKLE
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .shadow(if (isSparkleSelected) 6.dp else 2.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(ColorPalettes.RainbowColors)
                        )
                        .border(
                            width = if (isSparkleSelected) 3.dp else 1.5.dp,
                            color = if (isSparkleSelected) Color.Black else Color.White,
                            shape = CircleShape
                        )
                        .clickable(enabled = !isLocked) { onSelectSparkle() }
                )
            }
        }

        // 4-step Brush Size Selector Card (Fine, Medium, Broad, Jumbo)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFFFF9C4),
            border = androidx.compose.foundation.BorderStroke(3.dp, Color(0xFFFFB300)),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF039BE5)
                ) {
                    Text(
                        text = "Size",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                ColorPalettes.BrushSizes.forEachIndexed { index, size ->
                    val isSelected = selectedBrushSize == size
                    val dotRadius = when (index) {
                        0 -> 8.dp
                        1 -> 14.dp
                        2 -> 20.dp
                        else -> 26.dp
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clickable(enabled = !isLocked) { onSelectBrushSize(size) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(dotRadius)
                                .clip(CircleShape)
                                .background(if (isSelected) Color(0xFF212121) else Color(0xFF757575))
                        )
                    }
                }
            }
        }
    }
}
