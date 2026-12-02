package com.tinypalette.app.ui.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import com.tinypalette.app.core.audio.GameAudio
import com.tinypalette.app.core.canvas.CanvasEngine
import com.tinypalette.app.core.canvas.ToolType
import com.tinypalette.app.core.theme.ColorPalettes
import com.tinypalette.app.ui.fx.ParticleField
import kotlin.math.hypot

/**
 * ONE long-lived gesture loop (keyed only on the engine / ready flag), so tool or colour changes
 * never cancel a stroke. Only the first finger paints; extra fingers and palms are ignored.
 * Tool/colour/size are read from [ui] at touch-down.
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
        val sx = CanvasEngine.W / size.width.toFloat()
        val sy = CanvasEngine.H / size.height.toFloat()
        val tool = ui.tool
        val colors = if (tool == ToolType.SPARKLE) ColorPalettes.Rainbow else intArrayOf(ui.color)
        val scale = 0.6f + ui.sizeIdx * 0.25f
        val pid = down.id

        val acted = engine.begin(down.position.x * sx, down.position.y * sy, tool, ui.color, ui.size, ui.stamp)
        down.consume()
        if (!acted) {
            // Bucket tap that changed nothing (outline / outside): no reward, just wait for release.
            do {
                val e = awaitPointerEvent()
                e.changes.forEach { it.consume() }
            } while (e.changes.any { it.id == pid && it.pressed })
            return@awaitEachGesture
        }

        val w = size.width.toFloat()
        val h = size.height.toFloat()
        onTouch((down.position.x / w) * 2f - 1f, (down.position.y / h) * 2f - 1f)
        GameAudio.toolDown(tool)
        if (tool == ToolType.BUCKET_FILL) {
            fx.burst(down.position.x, down.position.y, colors, count = 18, scale = 1.1f)
            onCheer()
        } else if (tool == ToolType.STAMP) {
            fx.burst(down.position.x, down.position.y, colors, count = 8, speed = 160f, scale = 0.8f)
        } else if (tool != ToolType.ERASER) {
            fx.trail(down.position.x, down.position.y, colors, scale)
        }

        var lastFx = down.position
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val change = event.changes.firstOrNull { it.id == pid } ?: break
            if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                change.consume()
                break
            }
            if (tool != ToolType.BUCKET_FILL) {
                // Use every batched historical sample so fast swipes stay smooth.
                for (hp in change.historical) engine.move(hp.position.x * sx, hp.position.y * sy)
                engine.move(change.position.x * sx, change.position.y * sy)
                onTouch((change.position.x / w) * 2f - 1f, (change.position.y / h) * 2f - 1f)
                GameAudio.toolMove(tool)
                if (tool != ToolType.ERASER && hypot(change.position.x - lastFx.x, change.position.y - lastFx.y) > 26f) {
                    fx.trail(change.position.x, change.position.y, colors, scale)
                    lastFx = change.position
                }
            }
            change.consume()
        }
        engine.end()
        onRelease()
    }
}
