package com.tinypalette.app.ui.canvas

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class CanvasParticle(
    val id: Long,
    val startX: Float,
    val startY: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val size: Float,
    val creationTime: Long,
    val maxAgeMs: Long = 650L,
    val isStar: Boolean = true
)

/**
 * High-performance interactive particle engine for drawing feedback.
 */
@Composable
fun InCanvasParticleEffect(
    modifier: Modifier = Modifier,
    particles: List<CanvasParticle>
) {
    if (particles.isEmpty()) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val now = System.currentTimeMillis()
        for (p in particles) {
            val age = now - p.creationTime
            if (age in 0..p.maxAgeMs) {
                val progress = age.toFloat() / p.maxAgeMs.toFloat()
                val currentX = p.startX + p.vx * progress
                val currentY = p.startY + p.vy * progress - (progress * 15f) // Float upwards gently
                val alpha = (1f - progress).coerceIn(0f, 1f)
                val currentSize = p.size * (1f - progress * 0.4f)

                if (p.isStar) {
                    drawStar(
                        center = Offset(currentX, currentY),
                        radius = currentSize,
                        color = p.color.copy(alpha = alpha)
                    )
                } else {
                    drawCircle(
                        color = p.color.copy(alpha = alpha),
                        radius = currentSize,
                        center = Offset(currentX, currentY)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawStar(center: Offset, radius: Float, color: Color) {
    val path = Path()
    val points = 5
    val innerRadius = radius * 0.45f
    val startAngle = -Math.PI / 2

    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) radius else innerRadius
        val angle = startAngle + i * Math.PI / points
        val x = (center.x + r * cos(angle)).toFloat()
        val y = (center.y + r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color, style = Fill)
}
