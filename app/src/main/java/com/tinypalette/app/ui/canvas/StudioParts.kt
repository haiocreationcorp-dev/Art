package com.tinypalette.app.ui.canvas

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinypalette.app.core.canvas.CanvasPaperType
import com.tinypalette.app.core.canvas.StampType
import com.tinypalette.app.core.canvas.ToolType
import com.tinypalette.app.core.theme.ColorPalettes
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.model.Level
import com.tinypalette.app.ui.art.ArtThumbnail
import com.tinypalette.app.ui.fx.bouncyClickable
import com.tinypalette.app.ui.mascot.BobbingStar

/** Procedural paper, drawn in the draw phase so switching paper never touches the artwork. */
internal fun DrawScope.drawPaper(type: CanvasPaperType) {
    val s = size.width / 1280f
    when (type) {
        CanvasPaperType.WHITE_PAPER -> drawRect(Color.White)
        CanvasPaperType.SKETCH_PAD -> {
            drawRect(Color(0xFFFFF8E1))
            var y = 64f * s
            while (y < size.height) {
                drawLine(Color(0x1A8D6E63), Offset(0f, y), Offset(size.width, y), 1.5f)
                y += 64f * s
            }
        }
        CanvasPaperType.GRID_PAPER -> {
            drawRect(Color.White)
            val step = 40f * s
            var x = step
            while (x < size.width) { drawLine(Color(0xFFCFE6F7), Offset(x, 0f), Offset(x, size.height), 1.5f); x += step }
            var y = step
            while (y < size.height) { drawLine(Color(0xFFCFE6F7), Offset(0f, y), Offset(size.width, y), 1.5f); y += step }
        }
        CanvasPaperType.DOT_GRID -> {
            drawRect(Color.White)
            val step = 40f * s
            var x = step
            while (x < size.width) {
                var y = step
                while (y < size.height) { drawCircle(Color(0xFFB0BEC5), 2.8f, Offset(x, y)); y += step }
                x += step
            }
        }
        CanvasPaperType.BLACKBOARD -> {
            drawRect(Color(0xFF263238))
            drawRect(Color(0x14FFFFFF), Offset(size.width * 0.1f, size.height * 0.2f), androidx.compose.ui.geometry.Size(size.width * 0.5f, size.height * 0.3f))
            drawRect(Color(0x0DFFFFFF), Offset(size.width * 0.4f, size.height * 0.55f), androidx.compose.ui.geometry.Size(size.width * 0.5f, size.height * 0.3f))
        }
    }
}

@Composable
internal fun ToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(if (selected) tint else Color.White, label = "tool_bg")
    Box(
        Modifier
            .size(56.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .bouncyClickable(enabled, onClick)
            .shadow(if (selected) 8.dp else 2.dp, RoundedCornerShape(16.dp))
            .background(bg, RoundedCornerShape(16.dp))
            .border(2.dp, if (selected) Color.White else Color(0xFFE0E0E0), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, label, tint = if (selected) Color.White else tint, modifier = Modifier.size(30.dp))
    }
}

/** Left column: reference card on top, scrollable tool grid below. */
@Composable
internal fun ToolPanel(
    ui: StudioUi,
    level: Level?,
    world: WorldType,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.width(150.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (level != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(3.dp, world.frameColor),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth().bouncyClickable { ui.showRef = true }
            ) {
                Box {
                    ArtThumbnail(level.templateId, Modifier.fillMaxWidth().size(width = 150.dp, height = 112.dp).padding(6.dp), level.palette)
                    Icon(
                        Icons.Filled.ZoomIn, "Look bigger", tint = Color.White,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(26.dp).background(world.primaryColor, CircleShape).padding(3.dp)
                    )
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = world.dockColor,
            border = BorderStroke(3.dp, world.frameColor),
            shadowElevation = 6.dp,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                fun pick(t: ToolType) { ui.tool = t }
                val rows: List<List<Triple<ToolType, ImageVector, Color>>> = listOf(
                    listOf(Triple(ToolType.PENCIL, Icons.Filled.Edit, Color(0xFFFF9800)), Triple(ToolType.CRAYON, Icons.Filled.Create, Color(0xFFE91E63))),
                    listOf(Triple(ToolType.MARKER, Icons.Filled.Draw, Color(0xFF7E57C2)), Triple(ToolType.BRUSH, Icons.Filled.Brush, Color(0xFF29B6F6))),
                    listOf(Triple(ToolType.SPARKLE, Icons.Filled.AutoAwesome, Color(0xFFAB47BC)), Triple(ToolType.STAMP, Icons.Filled.EmojiEmotions, Color(0xFFFFA000))),
                    listOf(Triple(ToolType.BUCKET_FILL, Icons.Filled.FormatColorFill, Color(0xFF43A047)), Triple(ToolType.ERASER, Icons.Filled.AutoFixNormal, Color(0xFFFF4081)))
                )
                for (row in rows) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        for ((t, icon, tint) in row) ToolButton(icon, t.name, ui.tool == t, tint) { pick(t) }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    ToolButton(Icons.AutoMirrored.Filled.Undo, "Undo", false, Color(0xFF1E88E5), canUndo, onUndo)
                    ToolButton(Icons.AutoMirrored.Filled.Redo, "Redo", false, Color(0xFF78909C), canRedo, onRedo)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    ToolButton(Icons.Filled.Delete, "Clear", false, Color(0xFFE53935), true, onClear)
                }
            }
        }
    }
}

@Composable
internal fun ColorDock(ui: StudioUi, world: WorldType, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = world.dockColor,
            border = BorderStroke(3.dp, world.frameColor),
            shadowElevation = 6.dp,
            modifier = Modifier.weight(1f)
        ) {
            // All colours are always visible (no hidden scrolling), in two rows of big tap targets.
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                for (rowColors in ColorPalettes.Colors.chunked(12)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        for (c in rowColors) {
                            val argb = c.toArgb()
                            val selected = ui.color == argb && ui.tool != ToolType.SPARKLE
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .semantics { contentDescription = "Colour"; this.selected = selected }
                                    .bouncyClickable { ui.color = argb; if (ui.tool == ToolType.ERASER) ui.tool = ToolType.MARKER },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    Modifier
                                        .widthIn(max = 40.dp)
                                        .fillMaxWidth(if (selected) 1f else 0.86f)
                                        .aspectRatio(1f)
                                        .shadow(if (selected) 6.dp else 1.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(if (selected) 3.dp else 1.5.dp, if (selected) Color(0xFF212121) else Color(0xFFBDBDBD), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            Icons.Filled.Check, null,
                                            tint = if (c.luminance() > 0.6f) Color(0xFF212121) else Color.White,
                                            modifier = Modifier.fillMaxSize(0.55f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (ui.tool == ToolType.STAMP) {
            Surface(shape = RoundedCornerShape(30.dp), color = world.dockColor, border = BorderStroke(3.dp, world.frameColor), shadowElevation = 6.dp) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (s in ColorPalettes.Stamps) {
                        val sel = ui.stamp == s
                        Box(
                            Modifier.size(46.dp).bouncyClickable { ui.stamp = s }
                                .background(if (sel) world.primaryColor else Color.White, CircleShape)
                                .border(2.dp, if (sel) Color.White else Color(0xFFE0E0E0), CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text(stampGlyph(s), fontSize = 22.sp, color = if (sel) Color.White else world.primaryColor, fontWeight = FontWeight.Black, textAlign = TextAlign.Center) }
                    }
                }
            }
        }
        Surface(shape = RoundedCornerShape(30.dp), color = world.dockColor, border = BorderStroke(3.dp, world.frameColor), shadowElevation = 6.dp) {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                ColorPalettes.BrushSizes.forEachIndexed { i, _ ->
                    val sel = ui.sizeIdx == i
                    Box(
                        Modifier.size(42.dp).bouncyClickable { ui.sizeIdx = i },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier.size((10 + i * 8).dp).background(if (sel) Color(0xFF212121) else Color(0xFF9E9E9E), CircleShape)
                        )
                    }
                }
            }
        }
    }
}

private fun stampGlyph(s: StampType) = when (s) {
    StampType.STAR -> "*"
    StampType.HEART -> "<3"
    StampType.FLOWER -> "@"
    StampType.PAW -> "oo"
    StampType.SMILE -> ":)"
    StampType.MOON -> "C"
}

@Composable
internal fun EnlargedReference(level: Level, world: WorldType, stars: Int, onClose: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xCC000000)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Surface(shape = RoundedCornerShape(28.dp), color = Color.White, border = BorderStroke(6.dp, world.frameColor), shadowElevation = 16.dp) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ArtThumbnail(level.templateId, Modifier.size(width = 640.dp, height = 480.dp), level.palette)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(level.title, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color(0xFF37474F))
                    repeat(3) { BobbingStar(phase = it * 0.8f, filled = it < stars) }
                }
                Text("Tap anywhere to go back to colouring", fontSize = 15.sp, color = Color(0xFF78909C))
            }
        }
    }
}
