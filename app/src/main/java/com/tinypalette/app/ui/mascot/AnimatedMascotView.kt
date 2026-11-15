package com.tinypalette.app.ui.mascot

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Top-left Smiling Sun & Rainbow Mascot
 */
@Composable
fun SmilingSunMascot(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sun_anim")
    val sunRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sun_rotation"
    )

    Box(modifier = modifier.size(80.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val sunRadius = size.width * 0.3f

            // Sun Rays
            for (i in 0 until 12) {
                val angle = Math.toRadians((i * 30 + sunRotation).toDouble())
                val startX = (center.x + Math.cos(angle) * (sunRadius + 2)).toFloat()
                val startY = (center.y + Math.sin(angle) * (sunRadius + 2)).toFloat()
                val endX = (center.x + Math.cos(angle) * (sunRadius + 14)).toFloat()
                val endY = (center.y + Math.sin(angle) * (sunRadius + 14)).toFloat()
                
                drawLine(
                    color = Color(0xFFFFB300),
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = 6f
                )
            }

            // Sun Face Disc
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFFFF176), Color(0xFFFFD54F), Color(0xFFFFB300))),
                radius = sunRadius,
                center = center
            )
            drawCircle(
                color = Color(0xFFFF8F00),
                radius = sunRadius,
                center = center,
                style = Stroke(width = 3f)
            )

            // Cute Eyes
            drawCircle(color = Color(0xFF3E2723), radius = 3.5f, center = Offset(center.x - 7f, center.y - 3f))
            drawCircle(color = Color(0xFF3E2723), radius = 3.5f, center = Offset(center.x + 7f, center.y - 3f))

            // Rosy Cheeks
            drawCircle(color = Color(0xFFFF8A80), radius = 4f, center = Offset(center.x - 12f, center.y + 4f))
            drawCircle(color = Color(0xFFFF8A80), radius = 4f, center = Offset(center.x + 12f, center.y + 4f))

            // Big Smile
            val smilePath = Path().apply {
                moveTo(center.x - 8f, center.y + 4f)
                quadraticBezierTo(center.x, center.y + 12f, center.x + 8f, center.y + 4f)
            }
            drawPath(path = smilePath, color = Color(0xFF3E2723), style = Stroke(width = 2.5f))
        }
    }
}

/**
 * Bottom-Right Peeking Cute Kitten Mascot
 */
@Composable
fun PeekingKittenMascot(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "kitten_anim")
    val kittenBounce by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kitten_bounce"
    )

    Box(modifier = modifier.size(75.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseOffsetY = kittenBounce

            // Kitten Head
            val headCenter = Offset(size.width * 0.5f, size.height * 0.6f + baseOffsetY)
            val headRadius = size.width * 0.35f

            // Left Ear
            val leftEar = Path().apply {
                moveTo(headCenter.x - headRadius * 0.7f, headCenter.y - headRadius * 0.6f)
                lineTo(headCenter.x - headRadius * 0.9f, headCenter.y - headRadius * 1.5f)
                lineTo(headCenter.x - headRadius * 0.2f, headCenter.y - headRadius * 0.9f)
                close()
            }
            drawPath(leftEar, Color(0xFFFFB74D))
            drawPath(leftEar, Color(0xFFE65100), style = Stroke(2f))

            // Right Ear
            val rightEar = Path().apply {
                moveTo(headCenter.x + headRadius * 0.7f, headCenter.y - headRadius * 0.6f)
                lineTo(headCenter.x + headRadius * 0.9f, headCenter.y - headRadius * 1.5f)
                lineTo(headCenter.x + headRadius * 0.2f, headCenter.y - headRadius * 0.9f)
                close()
            }
            drawPath(rightEar, Color(0xFFFFB74D))
            drawPath(rightEar, Color(0xFFE65100), style = Stroke(2f))

            // Head Disc
            drawCircle(Color(0xFFFFB74D), headRadius, headCenter)
            drawCircle(Color(0xFFE65100), headRadius, headCenter, style = Stroke(3f))

            // Eyes (Happy anime curved eyes)
            val leftEye = Path().apply {
                moveTo(headCenter.x - 14f, headCenter.y - 4f)
                quadraticBezierTo(headCenter.x - 8f, headCenter.y - 12f, headCenter.x - 2f, headCenter.y - 4f)
            }
            drawPath(leftEye, Color(0xFF3E2723), style = Stroke(width = 3.5f))

            val rightEye = Path().apply {
                moveTo(headCenter.x + 2f, headCenter.y - 4f)
                quadraticBezierTo(headCenter.x + 8f, headCenter.y - 12f, headCenter.x + 14f, headCenter.y - 4f)
            }
            drawPath(rightEye, Color(0xFF3E2723), style = Stroke(width = 3.5f))

            // Nose
            drawCircle(Color(0xFFFF4081), 3f, Offset(headCenter.x, headCenter.y + 4f))

            // Paws peeking over edge
            drawOval(
                color = Color(0xFFFFE0B2),
                topLeft = Offset(headCenter.x - 26f, headCenter.y + headRadius - 10f),
                size = Size(20f, 14f)
            )
            drawOval(
                color = Color(0xFFFFE0B2),
                topLeft = Offset(headCenter.x + 6f, headCenter.y + headRadius - 10f),
                size = Size(20f, 14f)
            )
        }
    }
}
