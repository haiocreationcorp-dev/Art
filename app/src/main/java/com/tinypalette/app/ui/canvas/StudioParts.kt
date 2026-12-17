package com.tinypalette.app.ui.canvas

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.tinypalette.app.core.canvas.CanvasPaperType
import com.tinypalette.app.core.canvas.StampType
import com.tinypalette.app.core.canvas.ToolType
import com.tinypalette.app.core.theme.ColorPalettes
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.model.Level
import com.tinypalette.app.ui.art.ReferenceImage
import com.tinypalette.app.core.audio.UiSfx
import com.tinypalette.app.ui.fx.bouncyClickable
import kotlinx.coroutines.launch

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

/** A distinct selection sound for the three main tools; the rest use the default button click. */
internal fun ToolType.selectSound(): UiSfx = when (this) {
    ToolType.PENCIL -> UiSfx.PENCIL
    ToolType.BRUSH -> UiSfx.BRUSH
    ToolType.BUCKET_FILL -> UiSfx.FILL
    // Eraser is routed through the marker's sound path (per user preference).
    else -> UiSfx.BUTTON
}

@Composable
internal fun ToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tint: Color,
    enabled: Boolean = true,
    size: Dp = 56.dp,
    sound: UiSfx? = UiSfx.BUTTON,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(if (selected) tint else Color.White, label = "tool_bg")
    val corner = (size.value * 0.28f).dp
    Box(
        Modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.45f)
            .bouncyClickable(enabled = enabled, sound = sound, onClick = onClick)
            .shadow(if (selected) 8.dp else 2.dp, RoundedCornerShape(corner))
            .background(bg, RoundedCornerShape(corner))
            .border(2.dp, if (selected) Color.White else Color(0xFFE0E0E0), RoundedCornerShape(corner)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, label, tint = if (selected) Color.White else tint, modifier = Modifier.size(size * 0.54f))
    }
}

/** A colourful tool tile for the phone rail: always shows its own colour, with a bright ring when
 *  it is the active tool (matching the kids' mockup). */
@Composable
internal fun RailToolTile(icon: ImageVector, label: String, selected: Boolean, color: Color, size: Dp, enabled: Boolean = true, sound: UiSfx? = UiSfx.BUTTON, onClick: () -> Unit) {
    val corner = (size.value * 0.3f).dp
    val shape = RoundedCornerShape(corner)
    Box(
        Modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.4f)
            .bouncyClickable(enabled = enabled, sound = sound, onClick = onClick)
            .shadow(if (selected) 10.dp else 4.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(color.lighten(0.3f), color, color.darken(0.14f))))
            .border(if (selected) 3.dp else 0.dp, Color(0xFFFFD54F), shape),
        contentAlignment = Alignment.Center
    ) {
        // Glossy shine across the top half.
        Box(
            Modifier.align(Alignment.TopCenter).fillMaxWidth(0.82f).fillMaxHeight(0.4f).padding(top = 3.dp)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0f))), RoundedCornerShape(corner))
        )
        Icon(icon, label, tint = Color.White, modifier = Modifier.size(size * 0.56f))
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
                modifier = Modifier.fillMaxWidth().bouncyClickable(sound = UiSfx.HINT) { ui.showRef = true }
            ) {
                Box {
                    ReferenceImage(level.key, level.templateId, level.palette, Modifier.fillMaxWidth().size(width = 150.dp, height = 112.dp).padding(6.dp))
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
                    listOf(Triple(ToolType.BUCKET_FILL, Icons.Filled.FormatColorFill, Color(0xFF43A047)), Triple(ToolType.ERASER, EraserIconRect, Color(0xFFFF4081)))
                )
                for (row in rows) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        for ((t, icon, tint) in row) ToolButton(icon, t.name, ui.tool == t, tint, sound = t.selectSound()) { pick(t) }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    ToolButton(Icons.AutoMirrored.Filled.Undo, "Undo", false, Color(0xFF1E88E5), canUndo, sound = UiSfx.UNDO, onClick = onUndo)
                    ToolButton(Icons.AutoMirrored.Filled.Redo, "Redo", false, Color(0xFF78909C), canRedo, sound = UiSfx.REDO, onClick = onRedo)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    ToolButton(Icons.Filled.Delete, "Clear", false, Color(0xFFE53935), true, sound = UiSfx.DELETE, onClick = onClear)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ZoomToolGroup(ui, world, size = 48.dp)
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
                                    .bouncyClickable(sound = UiSfx.COLOR) { ui.color = argb; if (ui.tool == ToolType.ERASER) ui.tool = ToolType.MARKER },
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
                            Modifier.size(46.dp).bouncyClickable(sound = UiSfx.STICKER_SELECT) { ui.stamp = s }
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

/** Phone-only: the drawing tools plus brush sizes as a slim rail on the left — no panel backdrop,
 *  just the icons. */
@Composable
internal fun PhoneToolRail(
    ui: StudioUi,
    world: WorldType,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    tile: Dp = 38.dp,
    expanded: Boolean = false,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {}
) {
    // The expanded rail can be taller than the screen on smaller tablets, so let it scroll.
    Column(
        if (expanded) modifier.verticalScroll(rememberScrollState()) else modifier,
        verticalArrangement = if (expanded) Arrangement.spacedBy(4.dp)
                              else Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (expanded) {
            // ── Tablet rail: full tool set. The eraser sits directly above the brush-size button,
            //    the sticker sits directly above the zoom tool, and undo/redo sit side by side at
            //    the bottom. Clear lives on the top bar (beside the sun). ──
            RailToolTile(Icons.Filled.Edit, "Pencil", ui.tool == ToolType.PENCIL, Color(0xFFFFB300), size = tile, sound = ToolType.PENCIL.selectSound()) { ui.tool = ToolType.PENCIL }
            RailToolTile(Icons.Filled.Create, "Crayon", ui.tool == ToolType.CRAYON, Color(0xFFE91E63), size = tile, sound = ToolType.CRAYON.selectSound()) { ui.tool = ToolType.CRAYON }
            RailToolTile(Icons.Filled.BorderColor, "Marker", ui.tool == ToolType.MARKER, Color(0xFF7E57C2), size = tile, sound = ToolType.MARKER.selectSound()) { ui.tool = ToolType.MARKER }
            RailToolTile(Icons.Filled.Brush, "Brush", ui.tool == ToolType.BRUSH, Color(0xFF29B6F6), size = tile, sound = ToolType.BRUSH.selectSound()) { ui.tool = ToolType.BRUSH }
            RailToolTile(Icons.Filled.AutoAwesome, "Rainbow", ui.tool == ToolType.SPARKLE, Color(0xFFAB47BC), size = tile, sound = ToolType.SPARKLE.selectSound()) { ui.tool = ToolType.SPARKLE }
            RailToolTile(Icons.Filled.FormatColorFill, "Fill", ui.tool == ToolType.BUCKET_FILL, Color(0xFF43A047), size = tile, sound = ToolType.BUCKET_FILL.selectSound()) { ui.tool = ToolType.BUCKET_FILL }
            // Eraser — directly above the brush-size button.
            RailToolTile(EraserIconRect, "Eraser", ui.tool == ToolType.ERASER, Color(0xFFFF4081), size = tile, sound = ToolType.ERASER.selectSound()) { ui.tool = ToolType.ERASER }
            BrushSizeButton(ui, size = tile, vertical = true)
            // Sticker — directly above the zoom tool.
            StampButton(ui, world, size = tile)
            ZoomButton(ui, size = tile)
            // Undo + redo side by side at the bottom (kept near full icon size).
            val uSize = tile * 0.82f
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RailToolTile(Icons.AutoMirrored.Filled.Undo, "Undo", false, Color(0xFF1E88E5), size = uSize, enabled = canUndo, sound = UiSfx.UNDO, onClick = onUndo)
                RailToolTile(Icons.AutoMirrored.Filled.Redo, "Redo", false, Color(0xFF42A5F5), size = uSize, enabled = canRedo, sound = UiSfx.REDO, onClick = onRedo)
            }
        } else {
            // ── Phone (compact) rail: the 4 core tools, zoom, brush size, then clear. ──
            val tools = listOf(
                Triple(ToolType.PENCIL, Icons.Filled.Edit, Color(0xFFFFB300)),
                Triple(ToolType.BRUSH, Icons.Filled.Brush, Color(0xFF29B6F6)),
                Triple(ToolType.BUCKET_FILL, Icons.Filled.FormatColorFill, Color(0xFF43A047)),
                Triple(ToolType.ERASER, EraserIconRect, Color(0xFFFF4081)),
            )
            for ((t, icon, tint) in tools) {
                RailToolTile(icon, t.name, ui.tool == t, tint, size = tile, sound = t.selectSound()) { ui.tool = t }
            }
            ZoomButton(ui, size = tile)
            BrushSizeButton(ui, size = tile, vertical = false)
            RailToolTile(Icons.Filled.Delete, "Clear", false, Color(0xFFE53935), tile, sound = UiSfx.DELETE, onClick = onClear)
        }
    }
}

/** Small round control button used inside the tool rail (e.g. zoom +/-). */
@Composable
private fun MiniCircleButton(icon: ImageVector, label: String, sound: UiSfx? = UiSfx.BUTTON, onClick: () -> Unit) {
    Box(
        Modifier.size(30.dp).bouncyClickable(sound = sound, onClick = onClick)
            .shadow(3.dp, CircleShape).background(Color(0xFF607D8B), CircleShape).border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(18.dp)) }
}

/** A single brush-size tile showing the current size; tapping pops a floating panel of all sizes.
 *  [vertical] makes the floating panel a vertical bar (tablet) instead of a horizontal one. */
@Composable
private fun BrushSizeButton(ui: StudioUi, size: Dp, vertical: Boolean = false) {
    val sizes = ColorPalettes.BrushSizes
    val corner = (size.value * 0.3f).dp
    val shape = RoundedCornerShape(corner)
    Box {
        Box(
            Modifier.size(size).bouncyClickable(sound = UiSfx.TOOL_BRUSH_SIZE) { ui.showSizes = !ui.showSizes }
                .shadow(if (ui.showSizes) 10.dp else 4.dp, shape)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0xFF90A4AE), Color(0xFF607D8B), Color(0xFF455A64))))
                .border(if (ui.showSizes) 3.dp else 0.dp, Color(0xFFFFD54F), shape),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size((8 + ui.sizeIdx * 6).dp).background(Color.White, CircleShape))
        }
        if (ui.showSizes) {
            val dx = with(LocalDensity.current) { (size + 8.dp).roundToPx() }
            Popup(
                alignment = Alignment.CenterStart,
                offset = IntOffset(dx, 0),
                onDismissRequest = { ui.showSizes = false },
                properties = PopupProperties(focusable = true)
            ) {
                val panelMod = Modifier.shadow(8.dp, RoundedCornerShape(26.dp)).clip(RoundedCornerShape(26.dp))
                    .background(Color.White).border(2.dp, Color(0xFFE0E0E0), RoundedCornerShape(26.dp))
                    .padding(horizontal = if (vertical) 6.dp else 8.dp, vertical = if (vertical) 8.dp else 6.dp)
                val dot: @Composable (Int) -> Unit = { i ->
                    val sel = ui.sizeIdx == i
                    Box(
                        Modifier.size(44.dp).bouncyClickable { ui.sizeIdx = i; ui.showSizes = false }
                            .background(if (sel) Color(0xFFBBDEFB) else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size((8 + i * 7).dp).background(if (sel) Color(0xFF1565C0) else Color(0xFF607D8B), CircleShape))
                    }
                }
                if (vertical) {
                    Column(panelMod, verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        sizes.indices.forEach { dot(it) }
                    }
                } else {
                    Row(panelMod, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        sizes.indices.forEach { dot(it) }
                    }
                }
            }
        }
    }
}

/** The stamp tool tile (a smiley face). Tapping it selects the stamp tool and pops a floating
 *  panel of sticker shapes to choose from — mirroring the brush-size panel. */
@Composable
private fun StampButton(ui: StudioUi, world: WorldType, size: Dp) {
    val selected = ui.tool == ToolType.STAMP
    Box {
        RailToolTile(Icons.Filled.EmojiEmotions, "Stamp", selected, Color(0xFFFFA000), size = size, sound = UiSfx.ZOOM_WHOOSH) {
            if (ui.tool != ToolType.STAMP) { ui.tool = ToolType.STAMP; ui.showStamps = true }
            else ui.showStamps = !ui.showStamps
        }
        if (ui.showStamps && selected) {
            val dx = with(LocalDensity.current) { (size + 8.dp).roundToPx() }
            Popup(
                alignment = Alignment.CenterStart,
                offset = IntOffset(dx, 0),
                onDismissRequest = { ui.showStamps = false },
                properties = PopupProperties(focusable = true)
            ) {
                Column(
                    Modifier.shadow(8.dp, RoundedCornerShape(26.dp)).clip(RoundedCornerShape(26.dp))
                        .background(Color.White).border(2.dp, Color(0xFFE0E0E0), RoundedCornerShape(26.dp))
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (s in ColorPalettes.Stamps) {
                        val sel = ui.stamp == s
                        Box(
                            Modifier.size(48.dp).bouncyClickable(sound = UiSfx.STICKER_SELECT) { ui.stamp = s; ui.showStamps = false }
                                .background(Color.White, CircleShape)
                                .border(if (sel) 3.dp else 2.dp, if (sel) world.primaryColor else Color(0xFFE0E0E0), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            // Show the actual sticker shape, painted in the colour chosen on the rail.
                            StampPreview(s, ui.color, 36.dp)
                        }
                    }
                }
            }
        }
    }
}

/** A single zoom tile; tapping it turns zoom on/off. While zoom is ON, a floating panel of zoom
 *  controls (out / in / reset) appears beside it — mirroring the brush-size panel. */
@Composable
private fun ZoomButton(ui: StudioUi, size: Dp) {
    val on = ui.zoomEnabled
    Box {
        RailToolTile(Icons.Filled.Search, "Zoom", on, Color(0xFF8E24AA), size = size, sound = UiSfx.STICKER_POP) { ui.toggleZoom() }
        if (on) {
            val dx = with(LocalDensity.current) { (size + 8.dp).roundToPx() }
            Popup(
                alignment = Alignment.CenterStart,
                offset = IntOffset(dx, 0),
                properties = PopupProperties(focusable = false)
            ) {
                Row(
                    Modifier.shadow(8.dp, RoundedCornerShape(26.dp)).clip(RoundedCornerShape(26.dp))
                        .background(Color.White).border(2.dp, Color(0xFFE0E0E0), RoundedCornerShape(26.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniCircleButton(Icons.Filled.Remove, "Zoom out", sound = UiSfx.ZOOM_OUT) { ui.zoomTo(ui.zoom / 1.5f) }
                    MiniCircleButton(Icons.Filled.Add, "Zoom in", sound = UiSfx.ZOOM_IN) { ui.zoomTo(ui.zoom * 1.5f) }
                }
            }
        }
    }
}

/** Colours as a 2-column strip on the right — glossy 3D beads. Phone: a bobbing chevron hints at
 *  more below. Tablet ([showControls]=true): big up/down paging arrows for scrolling the full set. */
@Composable
internal fun ColorStripVertical(
    ui: StudioUi,
    world: WorldType,
    modifier: Modifier = Modifier,
    topInset: Dp = 4.dp,
    showControls: Boolean = false
) {
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val pageStep = { (gridState.layoutInfo.visibleItemsInfo.size - 2).coerceAtLeast(2) }
    val lastIndex = ColorPalettes.Colors.size
    Box(modifier) {
        Column(Modifier.fillMaxSize()) {
            if (showControls) {
                StripArrow(up = true, world = world, enabled = gridState.canScrollBackward) {
                    scope.launch { gridState.animateScrollToItem((gridState.firstVisibleItemIndex - pageStep()).coerceAtLeast(0)) }
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = topInset, bottom = if (showControls) 4.dp else 22.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(ColorPalettes.Colors) { c -> ColorBead(c.toArgb(), ui) }
            }
            if (showControls) {
                StripArrow(up = false, world = world, enabled = gridState.canScrollForward) {
                    scope.launch { gridState.animateScrollToItem((gridState.firstVisibleItemIndex + pageStep()).coerceAtMost(lastIndex)) }
                }
            }
        }
        // Phone keeps the gentle bobbing "more colours" chevron hint.
        if (!showControls && gridState.canScrollForward) {
            val bob by rememberInfiniteTransition(label = "scrollHint").animateFloat(
                initialValue = 0f, targetValue = 5f,
                animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "bob"
            )
            Box(
                Modifier.align(Alignment.BottomCenter).offset(y = (6 + bob).dp)
                    .size(26.dp).shadow(3.dp, CircleShape).background(world.primaryColor, CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.KeyboardArrowDown, "More colours", tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
    }
}

/** One selectable glossy colour bead in the strip. */
@Composable
private fun ColorBead(argb: Int, ui: StudioUi) {
    val c = Color(argb)
    val selected = ui.color == argb && ui.tool != ToolType.SPARKLE
    Box(
        Modifier.aspectRatio(1f)
            .semantics { contentDescription = "Colour"; this.selected = selected }
            .bouncyClickable(sound = UiSfx.COLOR) { ui.color = argb; if (ui.tool == ToolType.ERASER) ui.tool = ToolType.BRUSH },
        contentAlignment = Alignment.Center
    ) {
        GlossyBead(color = c, selected = selected, modifier = Modifier.fillMaxSize(if (selected) 1f else 0.84f)) {
            if (selected) {
                Icon(Icons.Filled.Check, null,
                    tint = if (c.luminance() > 0.6f) Color(0xFF212121) else Color.White,
                    modifier = Modifier.fillMaxSize(0.5f))
            }
        }
    }
}

/** A big round paging arrow at the top/bottom of the colour strip. */
@Composable
private fun StripArrow(up: Boolean, world: WorldType, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(vertical = 3.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(46.dp).alpha(if (enabled) 1f else 0.3f)
                .bouncyClickable(enabled = enabled, onClick = onClick)
                .shadow(5.dp, CircleShape).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(world.primaryColor.lighten(0.25f), world.primaryColor, world.primaryColor.darken(0.15f))))
                .border(2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(if (up) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                if (up) "Scroll up" else "Scroll down", tint = Color.White, modifier = Modifier.size(32.dp))
        }
    }
}

/** A glossy 3D sphere: shaded body + specular highlight. Used for colour beads. */
@Composable
internal fun GlossyBead(color: Color, selected: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit = {}) {
    Box(
        modifier
            .shadow(if (selected) 7.dp else 3.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(color.lighten(0.45f), color, color.darken(0.14f))))
            .border(if (selected) 3.dp else 1.dp, if (selected) Color(0xFF212121) else Color.White.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        // Specular shine near the top.
        Box(
            Modifier.align(Alignment.TopCenter).fillMaxWidth(0.56f).fillMaxHeight(0.32f).padding(top = 2.dp)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0f))), CircleShape)
        )
        content()
    }
}

internal fun Color.lighten(f: Float) = Color(red + (1f - red) * f, green + (1f - green) * f, blue + (1f - blue) * f, alpha)
internal fun Color.darken(f: Float) = Color(red * (1f - f), green * (1f - f), blue * (1f - f), alpha)

/**
 * Zoom toggle (lives in the tool rail/panel, never over the canvas). A clear ON/OFF pill turns
 * zoom on or off; while on, pinch-zoom plus the +/- (and reset) buttons are available. While off,
 * the canvas is locked at its actual size.
 */
@Composable
internal fun ZoomToolGroup(ui: StudioUi, world: WorldType, size: Dp) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(2.dp).background(world.frameColor.copy(alpha = 0.35f), CircleShape))

    // A clearly-coloured pill that reads ON (green) or OFF (grey) so the state is never ambiguous.
    val on = ui.zoomEnabled
    Column(
        Modifier.bouncyClickable(sound = UiSfx.STICKER_POP) { ui.toggleZoom() }
            .shadow(4.dp, RoundedCornerShape(14.dp))
            .background(if (on) Color(0xFF43A047) else Color(0xFF90A4AE), RoundedCornerShape(14.dp))
            .border(2.dp, Color.White, RoundedCornerShape(14.dp))
            .padding(vertical = 5.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Filled.Search, "Zoom",
            tint = Color.White, modifier = Modifier.size(size * 0.5f)
        )
        Text(if (on) "ZOOM ON" else "ZOOM OFF", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
    }

    if (on) {
        ToolButton(Icons.Filled.Add, "Zoom in", false, Color(0xFF455A64), size = size, sound = UiSfx.ZOOM_IN) { ui.zoomTo(ui.zoom * 1.5f) }
        ToolButton(Icons.Filled.Remove, "Zoom out", false, Color(0xFF455A64), size = size, sound = UiSfx.ZOOM_OUT) { ui.zoomTo(ui.zoom / 1.5f) }
        if (ui.zoom > 1.01f) ToolButton(Icons.Filled.Refresh, "Reset", false, Color(0xFF455A64), size = size) { ui.resetZoom() }
    }
}

/** A live preview of a sticker shape, drawn in the given colour (used by the stamp picker). */
@Composable
private fun StampPreview(stamp: StampType, color: Int, size: Dp) {
    Canvas(Modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.42f
        com.tinypalette.app.core.canvas.StampPainter.draw(
            drawContext.canvas.nativeCanvas, stamp, cx, cy, r, color, 0f
        )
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

/** The reference shown over the exact canvas rectangle: a themed (light, world-tinted) panel with the
 *  picture's title on top and the reference art sized to 80% of the canvas. A red ✕ closes it, and the
 *  whole background + controls stay dulled behind it. */
@Composable
internal fun EnlargedReference(level: Level, world: WorldType, canvasRect: Rect, onClose: () -> Unit) {
    val density = LocalDensity.current
    Box(
        Modifier.fillMaxSize().background(Color(0x99000000))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onClose() }
    ) {
        if (canvasRect.width > 1f && canvasRect.height > 1f) {
            val xDp = with(density) { canvasRect.left.toDp() }
            val yDp = with(density) { canvasRect.top.toDp() }
            val wDp = with(density) { canvasRect.width.toDp() }
            val hDp = with(density) { canvasRect.height.toDp() }
            // Themed panel filling the exact canvas rectangle (light, world-tinted background).
            Box(
                Modifier.offset(xDp, yDp).size(wDp, hDp)
                    .shadow(18.dp, RoundedCornerShape(30.dp))
                    .clip(RoundedCornerShape(30.dp))
                    .background(world.dockColor)
                    .border(11.dp, world.frameColor.lighten(0.3f), RoundedCornerShape(30.dp))
                    // Taps on the panel do nothing — only the ✕ (or the dark area) closes it.
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { }
            ) {
                // Reference art at 80% of the canvas, sitting directly on the single themed colour
                // (no separate white card — the background is one colour throughout).
                ReferenceImage(level.key, level.templateId, level.palette, Modifier.fillMaxSize(0.8f).align(Alignment.Center))
                // Title card on the top of the themed area.
                Box(
                    Modifier.align(Alignment.TopCenter).padding(top = 10.dp)
                        .shadow(6.dp, RoundedCornerShape(22.dp))
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.verticalGradient(listOf(world.bannerColor.lighten(0.18f), world.bannerColor, world.bannerColor.darken(0.12f))))
                        .border(3.dp, Color(0xFFFFD54F), RoundedCornerShape(22.dp))
                        .padding(horizontal = 20.dp, vertical = 7.dp)
                ) {
                    Text(level.title, fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
                // Red circular close button at the top-right corner.
                Box(
                    Modifier.align(Alignment.TopEnd).padding(10.dp)
                        .size(40.dp).bouncyClickable(onClick = onClose)
                        .shadow(6.dp, CircleShape).clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Color(0xFFEF5350), Color(0xFFE53935), Color(0xFFC62828))))
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, "Close", tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}
