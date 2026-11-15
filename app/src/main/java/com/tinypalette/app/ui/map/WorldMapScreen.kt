package com.tinypalette.app.ui.map

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.model.Level
import com.tinypalette.app.data.model.UserProgress

@Composable
fun WorldMapScreen(
    currentWorld: WorldType,
    levels: List<Level>,
    progress: UserProgress,
    onSelectWorld: (WorldType) -> Unit,
    onSelectLevel: (Level) -> Unit,
    onOpenDoodlePad: () -> Unit,
    onOpenParentLock: () -> Unit
) {
    val animatedBgColor1 by animateColorAsState(targetValue = currentWorld.sceneryGradient[0], label = "bg1")
    val animatedBgColor2 by animateColorAsState(targetValue = currentWorld.sceneryGradient[1], label = "bg2")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(animatedBgColor1, animatedBgColor2)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Top Bar: Star Bank + Title + Free Doodle Button + Parent Lock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Total Star Bank
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFFFD54F),
                    shadowElevation = 6.dp,
                    modifier = Modifier.padding(4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Stars",
                            tint = Color(0xFFFF6F00),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${progress.totalStars} Stars",
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = Color(0xFF3E2723)
                        )
                    }
                }

                // App Title
                Text(
                    text = "TinyPalette 🎨",
                    fontWeight = FontWeight.Black,
                    fontSize = 30.sp,
                    color = Color.White
                )

                // Right Buttons: Free Doodle Pad + Parent Kiosk Gate Button
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Creative Doodle Pad Button
                    Button(
                        onClick = onOpenDoodlePad,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFAB47BC)),
                        shape = RoundedCornerShape(20.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Doodle Pad",
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Doodle Pad ✏️",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    }

                    // Parent Lock
                    IconButton(
                        onClick = onOpenParentLock,
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color.White.copy(alpha = 0.85f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Parent Gate",
                            tint = Color(0xFF455A64)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // World Selector Category Tabs (Candy-Crush style world switching)
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                items(WorldType.values()) { world ->
                    val isUnlocked = progress.unlockedWorlds.contains(world)
                    val isSelected = world == currentWorld

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) world.frameBorderColor else Color.White.copy(alpha = 0.7f),
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(3.dp, Color.White) else null,
                        shadowElevation = if (isSelected) 8.dp else 2.dp,
                        modifier = Modifier
                            .clickable(enabled = isUnlocked) { onSelectWorld(world) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isUnlocked) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Locked",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Column {
                                Text(
                                    text = world.categoryName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (isSelected) Color.White else Color(0xFF37474F)
                                )
                                if (!isUnlocked) {
                                    Text(
                                        text = "${world.requiredStars} ⭐ to unlock",
                                        fontSize = 11.sp,
                                        color = Color(0xFF616161)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Winding Level Path Nodes for Active World
            val worldLevels = levels.filter { it.worldType == currentWorld }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    worldLevels.forEachIndexed { index, level ->
                        LevelNode(
                            level = level,
                            onClick = { if (level.isUnlocked) onSelectLevel(level) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LevelNode(
    level: Level,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(90.dp)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    if (level.isUnlocked) Brush.radialGradient(
                        listOf(Color(0xFFFFEE58), Color(0xFFFBC02D), Color(0xFFF57F17))
                    ) else Brush.radialGradient(
                        listOf(Color(0xFFCFD8DC), Color(0xFF90A4AE))
                    )
                )
                .border(4.dp, Color.White, CircleShape)
                .clickable(enabled = level.isUnlocked, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (level.isUnlocked) {
                Text(
                    text = level.stageNumber.toString(),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF4E342E)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Locked Level",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = level.title,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = Color.White
        )

        // Star rating indicators
        Row(modifier = Modifier.padding(top = 4.dp)) {
            repeat(3) { starIndex ->
                val earned = starIndex < level.starsEarned
                Icon(
                    imageVector = if (earned) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = null,
                    tint = if (earned) Color(0xFFFFD600) else Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
