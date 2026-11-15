package com.tinypalette.app.ui.dialogs

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun LevelCompletedDialog(
    starsEarned: Int,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onGoHome: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "star_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFFFFFDE7), // Soft Butter
            border = androidx.compose.foundation.BorderStroke(4.dp, Color(0xFFFFB300)),
            shadowElevation = 16.dp,
            modifier = Modifier.width(360.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🎉 Awesome Artwork! 🎉",
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    color = Color(0xFF3E2723)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Animated Stars Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { index ->
                        val earned = index < starsEarned
                        val scale = if (earned) pulseScale else 1f

                        Icon(
                            imageVector = if (earned) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = null,
                            tint = if (earned) Color(0xFFFFB300) else Color(0xFFBDBDBD),
                            modifier = Modifier
                                .size(48.dp)
                                .scale(scale)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = when (starsEarned) {
                        3 -> "Masterpiece! 3 Stars!"
                        2 -> "Great Job! 2 Stars!"
                        else -> "Good Start! 1 Star!"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF5D4037)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Home
                    IconButton(
                        onClick = onGoHome,
                        modifier = Modifier
                            .size(52.dp)
                            .background(Color(0xFF81C784), CircleShape)
                    ) {
                        Icon(Icons.Default.Home, contentDescription = "Home", tint = Color.White)
                    }

                    // Replay
                    IconButton(
                        onClick = onReplay,
                        modifier = Modifier
                            .size(52.dp)
                            .background(Color(0xFFFFB74D), CircleShape)
                    ) {
                        Icon(Icons.Default.Replay, contentDescription = "Replay", tint = Color.White)
                    }

                    // Next Level
                    IconButton(
                        onClick = onNextLevel,
                        modifier = Modifier
                            .size(52.dp)
                            .background(Color(0xFF29B6F6), CircleShape)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Next Level", tint = Color.White)
                    }
                }
            }
        }
    }
}
