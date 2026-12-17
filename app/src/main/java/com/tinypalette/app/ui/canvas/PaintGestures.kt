package com.tinypalette.app.ui.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import com.tinypalette.app.core.audio.GameAudio
import com.tinypalette.app.core.canvas.CanvasEngine
import com.tinypalette.app.core.canvas.ToolType
import com.tinypalette.app.core.theme.ColorPalettes
import com.tinypalette.app.ui.fx.ParticleField
import kotlin.math.hypot

/** A bucket tap must press-and-release within this long to count; a longer hold is a resting finger. */
private const val FILL_TAP_MAX_MS = 700L

/**
 * ONE long-lived gesture loop (keyed only on the engine / ready flag), so tool or colour changes
 * never cancel a stroke. One finger paints; a second finger turns the gesture into a pinch-zoom +
 * pan (the in-progress stroke is cancelled so nothing is drawn while zooming). Touch points are
 * mapped back through the current zoom/pan so painting lands on the right pixels at any zoom.
 *
 * The bucket fill is the exception: it never fills on first contact (a thumb resting on the canvas
 * while the other hand picks a colour, or a stray graze, used to flood-fill a region by accident).
 * It waits for a deliberate tap — short press, little movement, one finger — and fills on release.
 */
internal fun Modifier.pointerInputForPainting(
    engine: CanvasEngine,
    ui: StudioUi,
    ready: Boolean,
    fx: ParticleField,
    @Suppress("UNUSED_PARAMETER") scratch: IntArray,
    onTouch: (Float, Float) -> Unit,
    onRelease: () -> Unit,
    onCheer: () -> Unit
): Modifier = pointerInput(engine, ready) {
    if (!ready) return@pointerInput
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        val sx = CanvasEngine.W / w
        val sy = CanvasEngine.H / h

        // View pixel -> canvas pixel, undoing the on-screen zoom/pan transform (pivot = centre).
        fun toCanvas(p: Offset): Offset {
            val cx = w / 2f
            val cy = h / 2f
            val contentX = cx + (p.x - cx - ui.panX) / ui.zoom
            val contentY = cy + (p.y - cy - ui.panY) / ui.zoom
            return Offset(contentX * sx, contentY * sy)
        }

        val tool = ui.tool
        val colors = if (tool == ToolType.SPARKLE) ColorPalettes.Rainbow else intArrayOf(ui.color)
        val fxScale = 0.6f + ui.sizeIdx * 0.25f
        val pid = down.id
        val isFill = tool == ToolType.BUCKET_FILL
        val slop = viewConfiguration.touchSlop
        val downPos = down.position
        val downTime = down.uptimeMillis
        var upTime = downTime

        down.consume()

        // Every tool except the bucket acts the instant a finger lands. The bucket instead waits for
        // a deliberate tap-up (see commit below), so an accidental touch can't fill a region.
        var fillPending = isFill
        var painting = false
        if (!isFill) {
            val start = toCanvas(downPos)
            painting = engine.begin(start.x, start.y, tool, ui.color, ui.size, ui.stamp)
            if (painting) {
                onTouch((downPos.x / w) * 2f - 1f, (downPos.y / h) * 2f - 1f)
                GameAudio.toolDown(tool)
                when (tool) {
                    ToolType.STAMP -> fx.burst(downPos.x, downPos.y, colors, count = 8, speed = 160f, scale = 0.8f)
                    ToolType.ERASER -> Unit
                    else -> fx.trail(downPos.x, downPos.y, colors, fxScale)
                }
            }
        }

        var lastFx = downPos
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val pressed = event.changes.filter { it.pressed }

            // A second finger means this isn't a clean one-finger fill tap (palm / second touch).
            if (pressed.size >= 2) fillPending = false

            // Second finger down -> pinch-zoom + pan instead of painting (only when zoom is on).
            if (pressed.size >= 2 && ui.zoomEnabled) {
                if (painting) { engine.cancelStroke(); onRelease(); painting = false }
                var prevCentroid = centroid(pressed)
                var prevSpread = spread(pressed)
                event.changes.forEach { it.consume() }
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Main)
                    val cur = e.changes.filter { it.pressed }
                    e.changes.forEach { it.consume() }
                    if (cur.isEmpty()) break
                    if (cur.size < 2) { prevCentroid = centroid(cur); continue }
                    val nc = centroid(cur)
                    val nd = spread(cur)
                    if (prevSpread > 1f) ui.zoomTo(ui.zoom * (nd / prevSpread))
                    val mx = (ui.zoom - 1f) * w / 2f
                    val my = (ui.zoom - 1f) * h / 2f
                    ui.panX = (ui.panX + (nc.x - prevCentroid.x)).coerceIn(-mx, mx)
                    ui.panY = (ui.panY + (nc.y - prevCentroid.y)).coerceIn(-my, my)
                    prevCentroid = nc
                    prevSpread = nd
                }
                break
            }

            val change = event.changes.firstOrNull { it.id == pid } ?: break
            // Dragging past the touch slop means the finger isn't making a still fill tap.
            if (fillPending && hypot(change.position.x - downPos.x, change.position.y - downPos.y) > slop) {
                fillPending = false
            }
            if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                upTime = change.uptimeMillis
                change.consume()
                break
            }
            if (painting && tool != ToolType.BUCKET_FILL) {
                // Use every batched historical sample so fast swipes stay smooth.
                for (hp in change.historical) { val c = toCanvas(hp.position); engine.move(c.x, c.y) }
                val c = toCanvas(change.position); engine.move(c.x, c.y)
                onTouch((change.position.x / w) * 2f - 1f, (change.position.y / h) * 2f - 1f)
                GameAudio.toolMove(tool)
                if (tool != ToolType.ERASER && hypot(change.position.x - lastFx.x, change.position.y - lastFx.y) > 26f) {
                    fx.trail(change.position.x, change.position.y, colors, fxScale)
                    lastFx = change.position
                }
            }
            change.consume()
        }
        if (painting) engine.end()

        // Deliberate bucket tap: a quick, still, single-finger press. Fill now, on release, with its
        // celebratory burst — a held or dragged touch (fillPending cleared above) does nothing.
        if (fillPending && upTime - downTime <= FILL_TAP_MAX_MS) {
            val start = toCanvas(downPos)
            if (engine.begin(start.x, start.y, ToolType.BUCKET_FILL, ui.color, ui.size, ui.stamp)) {
                onTouch((downPos.x / w) * 2f - 1f, (downPos.y / h) * 2f - 1f)
                GameAudio.toolDown(ToolType.BUCKET_FILL)
                fx.burst(downPos.x, downPos.y, colors, count = 18, scale = 1.1f)
                onCheer()
            }
        }
        onRelease()
    }
}

private fun centroid(ps: List<PointerInputChange>): Offset {
    var x = 0f
    var y = 0f
    for (p in ps) { x += p.position.x; y += p.position.y }
    return Offset(x / ps.size, y / ps.size)
}

private fun spread(ps: List<PointerInputChange>): Float {
    val a = ps[0].position
    val b = ps[1].position
    return hypot(b.x - a.x, b.y - a.y)
}
