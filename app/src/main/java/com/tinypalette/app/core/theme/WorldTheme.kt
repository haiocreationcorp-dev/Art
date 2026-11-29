package com.tinypalette.app.core.theme

import androidx.compose.ui.graphics.Color

/**
 * The six worlds. Each world re-skins the whole UI (scenery, banner, frame, dock) and selects the
 * ambient animation layer. [requiredStars] = total stars needed before the world opens.
 */
enum class WorldType(
    val title: String,
    val requiredStars: Int,
    val primaryColor: Color,
    val secondaryColor: Color,
    val frameColor: Color,
    val dockColor: Color,
    val bannerColor: Color,
    val sky: List<Color>
) {
    SAFARI(
        "Safari Explorers", 0,
        Color(0xFF43A047), Color(0xFFFFB300), Color(0xFFFFA000), Color(0xFFFFF8E1), Color(0xFF8D6E63),
        listOf(Color(0xFF4FC3F7), Color(0xFF9CCC65), Color(0xFF558B2F))
    ),
    SKY(
        "Sky Friends", 6,
        Color(0xFF29B6F6), Color(0xFFFFCA28), Color(0xFF4FC3F7), Color(0xFFE1F5FE), Color(0xFF0288D1),
        listOf(Color(0xFF81D4FA), Color(0xFFB3E5FC), Color(0xFFE1F5FE))
    ),
    GARDEN(
        "Enchanted Garden", 11,
        Color(0xFFEC407A), Color(0xFF66BB6A), Color(0xFFFF80AB), Color(0xFFFCE4EC), Color(0xFF7CB342),
        listOf(Color(0xFF80DEEA), Color(0xFFC5E1A5), Color(0xFFF8BBD0))
    ),
    CRITTERS(
        "Tiny Critters", 16,
        Color(0xFFFF9800), Color(0xFF00ACC1), Color(0xFFFFB74D), Color(0xFFFFF3E0), Color(0xFFFB8C00),
        listOf(Color(0xFF283593), Color(0xFF3949AB), Color(0xFF5C6BC0))
    ),
    CHIBI(
        "Chibi & Friends", 20,
        Color(0xFFAB47BC), Color(0xFFFF7043), Color(0xFFCE93D8), Color(0xFFF3E5F5), Color(0xFF8E24AA),
        listOf(Color(0xFFB39DDB), Color(0xFFF48FB1), Color(0xFFFFCC80))
    ),
    COSMIC(
        "Cosmic Voyage", 23,
        Color(0xFF5C6BC0), Color(0xFF00E5FF), Color(0xFF7C4DFF), Color(0xFFEDE7F6), Color(0xFF283593),
        listOf(Color(0xFF0D1245), Color(0xFF1A237E), Color(0xFF311B92))
    )
}
