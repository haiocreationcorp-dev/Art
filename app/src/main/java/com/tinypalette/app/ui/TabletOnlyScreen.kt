package com.tinypalette.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** SPEC T-2: shown instead of the app on anything smaller than a 600 dp tablet. */
@Composable
fun TabletOnlyScreen() {
    Box(Modifier.fillMaxSize().background(Color(0xFF283593)), contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("TinyPalette is made for tablets", color = Color.White, fontSize = 24.sp, textAlign = TextAlign.Center)
            Text("Please open it on a tablet (7 inch or bigger).", color = Color(0xFFC5CAE9), fontSize = 16.sp, textAlign = TextAlign.Center)
        }
    }
}
