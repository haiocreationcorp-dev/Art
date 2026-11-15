package com.tinypalette.app.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalWorldTheme = compositionLocalOf { WorldType.SAFARI_EXPLORER }

val KidFriendlyTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 32.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp
    )
)

val KidPillShape = RoundedCornerShape(24.dp)
val KidCardShape = RoundedCornerShape(20.dp)
val CanvasBorderShape = RoundedCornerShape(28.dp)

@Composable
fun TinyPaletteTheme(
    worldTheme: WorldType = WorldType.SAFARI_EXPLORER,
    content: @Composable () -> Unit
) {
    val colorScheme = lightColorScheme(
        primary = worldTheme.primaryColor,
        secondary = worldTheme.secondaryColor,
        background = worldTheme.dockBackgroundColor,
        surface = worldTheme.dockBackgroundColor
    )

    CompositionLocalProvider(LocalWorldTheme provides worldTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KidFriendlyTypography,
            content = content
        )
    }
}
