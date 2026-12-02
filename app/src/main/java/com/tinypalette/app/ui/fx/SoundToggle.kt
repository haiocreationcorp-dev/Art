package com.tinypalette.app.ui.fx

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** One big switch for music, sound effects and vibration. */
@Composable
fun SoundToggle(on: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(56.dp).bouncyClickable(onClick = onToggle)
            .shadow(4.dp, CircleShape)
            .background(if (on) Color(0xFFFFB300) else Color(0xFF90A4AE), CircleShape)
            .border(3.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (on) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
            if (on) "Sound on" else "Sound off",
            tint = Color.White, modifier = Modifier.size(30.dp)
        )
    }
}
