package com.tinypalette.app.core.theme

import androidx.compose.ui.graphics.Color

/**
 * Defines the dynamic UI color palette and scenery style for each world in TinyPalette.
 * The UI smoothly transitions its frames, dock, toolbars, and scenery based on the active world.
 */
enum class WorldType(
    val title: String,
    val categoryName: String,
    val requiredStars: Int,
    val primaryColor: Color,
    val secondaryColor: Color,
    val frameBorderColor: Color,
    val dockBackgroundColor: Color,
    val sceneryGradient: List<Color>,
    val headerBannerColor: Color
) {
    SAFARI_EXPLORER(
        title = "Safari Explorers",
        categoryName = "Animals",
        requiredStars = 0,
        primaryColor = Color(0xFF4CAF50), // Lush Jungle Green
        secondaryColor = Color(0xFFFFB300), // Sunshine Amber
        frameBorderColor = Color(0xFFFFA000), // Warm Honey Wood
        dockBackgroundColor = Color(0xFFFFF8E1), // Cream Butter
        sceneryGradient = listOf(Color(0xFF29B6F6), Color(0xFF81C784), Color(0xFF43A047)),
        headerBannerColor = Color(0xFF8D6E63) // Wood plank banner
    ),
    ENCHANTED_GARDEN(
        title = "Enchanted Garden",
        categoryName = "Plants & Flowers",
        requiredStars = 15,
        primaryColor = Color(0xFFEC407A), // Blossom Rose
        secondaryColor = Color(0xFF66BB6A), // Fresh Mint
        frameBorderColor = Color(0xFFFF80AB), // Petal Pink
        dockBackgroundColor = Color(0xFFFCE4EC), // Pastel Rose
        sceneryGradient = listOf(Color(0xFF80DEEA), Color(0xFFA5D6A7), Color(0xFFF48FB1)),
        headerBannerColor = Color(0xFF7CB342) // Leaf Green banner
    ),
    TINY_CRITTERS(
        title = "Tiny Critters",
        categoryName = "Insects",
        requiredStars = 30,
        primaryColor = Color(0xFFFF9800), // Honeycomb Orange
        secondaryColor = Color(0xFF00ACC1), // Dragonfly Teal
        frameBorderColor = Color(0xFFFFB74D), // Amber
        dockBackgroundColor = Color(0xFFFFF3E0), // Soft Honey
        sceneryGradient = listOf(Color(0xFF4FC3F7), Color(0xFFFFF176), Color(0xFFFFB74D)),
        headerBannerColor = Color(0xFFFB8C00) // Honey banner
    ),
    CHIBI_FRIENDS(
        title = "Chibi & Friends",
        categoryName = "Anime & Fantasy",
        requiredStars = 45,
        primaryColor = Color(0xFFAB47BC), // Lilac Purple
        secondaryColor = Color(0xFFFF7043), // Peach Coral
        frameBorderColor = Color(0xFFCE93D8), // Soft Violet
        dockBackgroundColor = Color(0xFFF3E5F5), // Lavender Mist
        sceneryGradient = listOf(Color(0xFFB39DDB), Color(0xFFF48FB1), Color(0xFFFFCC80)),
        headerBannerColor = Color(0xFF8E24AA) // Magic Lilac banner
    ),
    COSMIC_VOYAGE(
        title = "Cosmic Voyage",
        categoryName = "Space & Tech",
        requiredStars = 60,
        primaryColor = Color(0xFF3949AB), // Deep Space Blue
        secondaryColor = Color(0xFF00E5FF), // Neon Cyan
        frameBorderColor = Color(0xFF7C4DFF), // Nebula Violet
        dockBackgroundColor = Color(0xFFEDE7F6), // Star Dust
        sceneryGradient = listOf(Color(0xFF1A237E), Color(0xFF311B92), Color(0xFF004D40)),
        headerBannerColor = Color(0xFF283593) // Cosmic banner
    )
}
