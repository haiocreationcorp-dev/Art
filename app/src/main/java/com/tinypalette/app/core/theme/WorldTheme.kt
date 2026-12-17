package com.tinypalette.app.core.theme

import androidx.compose.ui.graphics.Color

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
    // Group 1 — Wonderful Wildlife
    SAFARI(
        "Safari Explorers", 0,
        Color(0xFF43A047), Color(0xFFFFB300), Color(0xFFFFA000), Color(0xFFFFF8E1), Color(0xFF8D6E63),
        listOf(Color(0xFF4FC3F7), Color(0xFF9CCC65), Color(0xFF558B2F))
    ),
    SKY(
        "Sky Friends", 10,
        Color(0xFF29B6F6), Color(0xFFFFCA28), Color(0xFF4FC3F7), Color(0xFFE1F5FE), Color(0xFF0288D1),
        listOf(Color(0xFF81D4FA), Color(0xFFB3E5FC), Color(0xFFE1F5FE))
    ),
    OCEAN(
        "Ocean Kingdom", 20,
        Color(0xFF0277BD), Color(0xFF00BCD4), Color(0xFF039BE5), Color(0xFFE1F5FE), Color(0xFF01579B),
        listOf(Color(0xFF006064), Color(0xFF0288D1), Color(0xFF4FC3F7))
    ),
    CRITTERS(
        "Tiny Critters", 30,
        Color(0xFFFF9800), Color(0xFF00ACC1), Color(0xFFFFB74D), Color(0xFFFFF3E0), Color(0xFFFB8C00),
        listOf(Color(0xFF283593), Color(0xFF3949AB), Color(0xFF5C6BC0))
    ),

    // Group 2 — Nature and Everyday Life
    GARDEN(
        "Happy Garden", 40,
        Color(0xFFEC407A), Color(0xFF66BB6A), Color(0xFFFF80AB), Color(0xFFFCE4EC), Color(0xFF7CB342),
        listOf(Color(0xFF80DEEA), Color(0xFFC5E1A5), Color(0xFFF8BBD0))
    ),
    FRUITY(
        "Fruity Friends", 50,
        Color(0xFFFF6F00), Color(0xFF66BB6A), Color(0xFFFF8F00), Color(0xFFFFF8E1), Color(0xFFE65100),
        listOf(Color(0xFFFFCC80), Color(0xFFA5D6A7), Color(0xFFFFF9C4))
    ),
    KITCHEN(
        "Yummy Treats", 60,
        Color(0xFFFF7043), Color(0xFFFFCA28), Color(0xFFFF8A65), Color(0xFFFBE9E7), Color(0xFFBF360C),
        listOf(Color(0xFFFFCCBC), Color(0xFFFFF9C4), Color(0xFFFFE0B2))
    ),
    NATURE(
        "Nature Wonders", 70,
        Color(0xFF33691E), Color(0xFF8D6E63), Color(0xFF558B2F), Color(0xFFF1F8E9), Color(0xFF1B5E20),
        listOf(Color(0xFF80CBC4), Color(0xFFA5D6A7), Color(0xFF81D4FA))
    ),

    // Group 3 — Imagination and Adventure
    CHIBI(
        "Little Pets", 80,
        Color(0xFFAB47BC), Color(0xFFFF7043), Color(0xFFCE93D8), Color(0xFFF3E5F5), Color(0xFF8E24AA),
        listOf(Color(0xFFB39DDB), Color(0xFFF48FB1), Color(0xFFFFCC80))
    ),
    FANTASY(
        "Fantasy Kingdom", 90,
        Color(0xFF7B1FA2), Color(0xFFFFD54F), Color(0xFF9C27B0), Color(0xFFF3E5F5), Color(0xFF4A148C),
        listOf(Color(0xFF4A148C), Color(0xFF7B1FA2), Color(0xFFCE93D8))
    ),
    DINO(
        "Dino Discovery", 100,
        Color(0xFF558B2F), Color(0xFFFF6F00), Color(0xFF689F38), Color(0xFFF1F8E9), Color(0xFF33691E),
        listOf(Color(0xFF827717), Color(0xFF558B2F), Color(0xFF9CCC65))
    ),
    COSMIC(
        "Cosmic Voyage", 110,
        Color(0xFF5C6BC0), Color(0xFF00E5FF), Color(0xFF7C4DFF), Color(0xFFEDE7F6), Color(0xFF283593),
        listOf(Color(0xFF0D1245), Color(0xFF1A237E), Color(0xFF311B92))
    ),

    // Group 4 — Discover Our World
    WHEELS(
        "Wheels and Wings", 120,
        Color(0xFFE53935), Color(0xFF607D8B), Color(0xFFEF5350), Color(0xFFFFEBEE), Color(0xFFB71C1C),
        listOf(Color(0xFF90A4AE), Color(0xFFB0BEC5), Color(0xFFECEFF1))
    ),
    HEROES(
        "Little Heroes", 130,
        Color(0xFF1565C0), Color(0xFFFFD54F), Color(0xFF1976D2), Color(0xFFE3F2FD), Color(0xFF0D47A1),
        listOf(Color(0xFF42A5F5), Color(0xFF90CAF9), Color(0xFFE3F2FD))
    ),
    WORLD_TRIP(
        "Around the World", 140,
        Color(0xFF00897B), Color(0xFFFF7043), Color(0xFF00ACC1), Color(0xFFE0F7FA), Color(0xFF004D40),
        listOf(Color(0xFF80CBC4), Color(0xFFB2DFDB), Color(0xFFE0F7FA))
    ),
    FESTIVAL(
        "Festival Magic", 150,
        Color(0xFFE91E63), Color(0xFFFFCA28), Color(0xFFF06292), Color(0xFFFCE4EC), Color(0xFF880E4F),
        listOf(Color(0xFFE040FB), Color(0xFFFF6E40), Color(0xFFFFFF8D))
    ),

    // Group 5 — Play, Learn and Create
    SPORTS(
        "Sports Champions", 160,
        Color(0xFF2E7D32), Color(0xFFFFFFFF), Color(0xFF388E3C), Color(0xFFF1F8E9), Color(0xFF1B5E20),
        listOf(Color(0xFF4CAF50), Color(0xFF81C784), Color(0xFFC8E6C9))
    ),
    TOYS(
        "Toy Wonderland", 170,
        Color(0xFFF44336), Color(0xFF42A5F5), Color(0xFFEF5350), Color(0xFFFFFFFF), Color(0xFFB71C1C),
        listOf(Color(0xFFFF8A80), Color(0xFF80D8FF), Color(0xFFFFFF8D))
    ),
    PATTERN(
        "Pattern Paradise", 180,
        Color(0xFF00BCD4), Color(0xFFE91E63), Color(0xFF00ACC1), Color(0xFFE0F7FA), Color(0xFF006064),
        listOf(Color(0xFF4DD0E1), Color(0xFFF48FB1), Color(0xFFFFF176))
    ),
    FUTURE(
        "Future Innovators", 190,
        Color(0xFF1565C0), Color(0xFF00E5FF), Color(0xFF1976D2), Color(0xFFE3F2FD), Color(0xFF0D47A1),
        listOf(Color(0xFF0D1245), Color(0xFF1565C0), Color(0xFF0288D1))
    )
}
