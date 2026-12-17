package com.tinypalette.app.data.repository

import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.model.Level

/** 20 worlds × 12 pictures = 240 levels. Levels with finished artwork use their real template id;
 *  levels still in progress use the shared "placeholder" template. */
object LevelCatalog {

    private fun p(vararg c: Long) = c.map { it.toInt() }

    // Shared palettes
    private val green  = p(0xFF66BB6A, 0xFF8BC34A, 0xFFFFEE58, 0xFF8D6E63, 0xFFFFA726, 0xFF26A69A)
    private val warm   = p(0xFFFFB300, 0xFFFF7043, 0xFFFFEE58, 0xFF8D6E63, 0xFFEF5350, 0xFFFFCC80)
    private val cool   = p(0xFF42A5F5, 0xFF26C6DA, 0xFFAB47BC, 0xFFEC407A, 0xFFFFEE58, 0xFF66BB6A)
    private val pink   = p(0xFFF48FB1, 0xFFCE93D8, 0xFFFFF176, 0xFF81D4FA, 0xFFFFAB91, 0xFFA5D6A7)
    private val space  = p(0xFF5C6BC0, 0xFFEF5350, 0xFFFFCA28, 0xFF26C6DA, 0xFFAB47BC, 0xFFBDBDBD)
    private val ocean  = p(0xFF0288D1, 0xFF00BCD4, 0xFF26C6DA, 0xFFF48FB1, 0xFFFFEE58, 0xFF80CBC4)
    private val fruity = p(0xFFEF5350, 0xFFFF9800, 0xFFFFEE58, 0xFF66BB6A, 0xFFAB47BC, 0xFFF48FB1)
    private val kitchen= p(0xFFFF7043, 0xFFFFCA28, 0xFF8D6E63, 0xFFEF5350, 0xFFFFFFFF, 0xFF66BB6A)
    private val nature = p(0xFF66BB6A, 0xFF33691E, 0xFF8D6E63, 0xFF42A5F5, 0xFFFFEE58, 0xFF26A69A)
    private val fantasy= p(0xFFAB47BC, 0xFFFFD54F, 0xFF7C4DFF, 0xFFF48FB1, 0xFF42A5F5, 0xFFFFFFFF)
    private val dino   = p(0xFF66BB6A, 0xFFFF6F00, 0xFF8D6E63, 0xFFFFEE58, 0xFF33691E, 0xFF37474F)
    private val wheels = p(0xFF607D8B, 0xFFEF5350, 0xFFFFCA28, 0xFF42A5F5, 0xFFFFFFFF, 0xFF37474F)
    private val heroes = p(0xFF42A5F5, 0xFFEF5350, 0xFFFFCA28, 0xFF66BB6A, 0xFFFFFFFF, 0xFF37474F)
    private val world  = p(0xFF26A69A, 0xFFFF7043, 0xFFFFEE58, 0xFF42A5F5, 0xFFAB47BC, 0xFF8D6E63)
    private val fest   = p(0xFFE91E63, 0xFFFFCA28, 0xFF7C4DFF, 0xFF42A5F5, 0xFF66BB6A, 0xFFFF7043)
    private val sports = p(0xFF66BB6A, 0xFFEF5350, 0xFFFFFFFF, 0xFF42A5F5, 0xFFFFCA28, 0xFF37474F)
    private val toys   = p(0xFFEF5350, 0xFF42A5F5, 0xFFFFCA28, 0xFF66BB6A, 0xFFAB47BC, 0xFFFFFFFF)
    private val pattern= p(0xFF00BCD4, 0xFFE91E63, 0xFFFFEE58, 0xFFAB47BC, 0xFF66BB6A, 0xFFFF7043)
    private val future = p(0xFF42A5F5, 0xFF00E5FF, 0xFF7C4DFF, 0xFF37474F, 0xFFBDBDBD, 0xFFFFCA28)

    val levels: List<Level> = buildList {
        var id = 1
        // Stable, category-scoped storage key (e.g. "safari_1"). Adding pictures to one world only
        // ever adds new "<world>_<n>" keys — it never renumbers another world's saved progress.
        fun keyFor(w: WorldType, stage: Int) = "${w.name.lowercase()}_$stage"
        fun real(w: WorldType, stage: Int, title: String, tpl: String, pal: List<Int>) =
            add(Level(id++, keyFor(w, stage), w, stage, title, tpl, pal))
        fun ph(w: WorldType, stage: Int, title: String, pal: List<Int>) =
            add(Level(id++, keyFor(w, stage), w, stage, title, "placeholder", pal))

        // ── World 1: Safari Explorers (Jungle Safari artwork) ─────────────────────
        real(WorldType.SAFARI, 1,  "Jolly Lion",     "svg:safari_lion",     p(0xFFFFB300,0xFFFF7043,0xFFFFEE58,0xFF8D6E63,0xFFFFCC80,0xFF66BB6A))
        real(WorldType.SAFARI, 2,  "Baby Elephant",  "svg:safari_elephant", p(0xFF90A4AE,0xFFB0BEC5,0xFFF48FB1,0xFFFFEE58,0xFF78909C,0xFFFFFFFF))
        real(WorldType.SAFARI, 3,  "Bamboo Panda",   "svg:safari_panda",    p(0xFF37474F,0xFFFFFFFF,0xFF66BB6A,0xFFF48FB1,0xFF8D6E63,0xFFECEFF1))
        real(WorldType.SAFARI, 4,  "Cheeky Monkey",  "svg:safari_monkey",   p(0xFF8D6E63,0xFFA1887F,0xFFFFCC80,0xFFFFEE58,0xFF5D4037,0xFF66BB6A))
        real(WorldType.SAFARI, 5,  "Explorer Rhino", "svg:safari_rhino",    p(0xFF90A4AE,0xFFB0BEC5,0xFF8D6E63,0xFFFFA726,0xFF66BB6A,0xFF37474F))
        real(WorldType.SAFARI, 6,  "Happy Hippo",    "svg:safari_hippo",    p(0xFF78909C,0xFFB0BEC5,0xFFF48FB1,0xFFFFEE58,0xFF546E7A,0xFFFFFFFF))
        real(WorldType.SAFARI, 7,  "Desert Camel",   "svg:safari_camel",    p(0xFFFFCC80,0xFFFFB74D,0xFF8D6E63,0xFF66BB6A,0xFFFFEE58,0xFF42A5F5))
        real(WorldType.SAFARI, 8,  "Spotted Fawn",   "svg:safari_fawn",     p(0xFF8D6E63,0xFFA1887F,0xFFFFFFFF,0xFFFFCC80,0xFF5D4037,0xFF66BB6A))
        real(WorldType.SAFARI, 9,  "Little Fox",     "svg:safari_fox",      p(0xFFFF7043,0xFFFFA726,0xFFFFFFFF,0xFF8D6E63,0xFF37474F,0xFF66BB6A))
        real(WorldType.SAFARI, 10, "Wolf Cub",       "svg:safari_wolf",     p(0xFF90A4AE,0xFFB0BEC5,0xFFCFD8DC,0xFF607D8B,0xFFFFFFFF,0xFF37474F))
        real(WorldType.SAFARI, 11, "Mountain Goat",  "svg:safari_goat",     p(0xFFBCAAA4,0xFFD7CCC8,0xFF8D6E63,0xFF66BB6A,0xFFFFFFFF,0xFF607D8B))
        real(WorldType.SAFARI, 12, "Lazy Sloth",     "svg:safari_sloth",    p(0xFF8D6E63,0xFFA1887F,0xFFBCAAA4,0xFF66BB6A,0xFFFFCC80,0xFF5D4037))

        // ── World 2: Sky Friends (new bird artwork) ──────────────────────────────
        real(WorldType.SKY, 1,  "Little Sparrow",  "svg:sky_little_sparrow", p(0xFF8D6E63,0xFFA1887F,0xFFFFCC80,0xFF5D4037,0xFFFFFFFF,0xFFFFEE58))
        real(WorldType.SKY, 2,  "Wise Owl",        "svg:sky_wise_owl",       p(0xFF8D6E63,0xFFBCAAA4,0xFFFFEE58,0xFFFFA726,0xFFFFFFFF,0xFF5D4037))
        real(WorldType.SKY, 3,  "Rainbow Parrot",  "svg:sky_parrot",         p(0xFFEF5350,0xFF42A5F5,0xFFFFEE58,0xFF66BB6A,0xFFFFA726,0xFF8D6E63))
        real(WorldType.SKY, 4,  "Pink Flamingo",   "svg:sky_flamingo",       p(0xFFF48FB1,0xFFEC407A,0xFF37474F,0xFFFFEE58,0xFF42A5F5,0xFFFFCDD2))
        real(WorldType.SKY, 5,  "Hummingbird",     "svg:sky_hummingbird",    p(0xFF26A69A,0xFF66BB6A,0xFFEF5350,0xFFFFEE58,0xFF8D6E63,0xFFAB47BC))
        real(WorldType.SKY, 6,  "Dancing Peacock", "svg:sky_peacock",        p(0xFF26A69A,0xFF42A5F5,0xFF7C4DFF,0xFFFFEE58,0xFF66BB6A,0xFFEC407A))
        real(WorldType.SKY, 7,  "Snowy Swan",      "svg:sky_snowy_swan",     p(0xFFFFFFFF,0xFFECEFF1,0xFFFFA726,0xFF37474F,0xFF42A5F5,0xFFF48FB1))
        real(WorldType.SKY, 8,  "Little Pigeon",   "svg:sky_little_pigeon",  p(0xFFB0BEC5,0xFF90A4AE,0xFF607D8B,0xFFEF5350,0xFFFFFFFF,0xFF37474F))
        real(WorldType.SKY, 9,  "Happy Penguin",   "svg:sky_penguin",        p(0xFF37474F,0xFFFFFFFF,0xFFFFA726,0xFFFFEE58,0xFF90A4AE,0xFFEF5350))
        real(WorldType.SKY, 10, "Tropical Toucan", "svg:sky_toucan",         p(0xFF37474F,0xFFFFEE58,0xFFFF7043,0xFF42A5F5,0xFF66BB6A,0xFFFFFFFF))
        real(WorldType.SKY, 11, "Ostrich",         "svg:sky_ostrich",        p(0xFF5D4037,0xFF8D6E63,0xFFBCAAA4,0xFFFFCC80,0xFFF48FB1,0xFFFFFFFF))
        real(WorldType.SKY, 12, "Pelican Catching Fish", "svg:sky_pelican",  p(0xFFFFFFFF,0xFFB0BEC5,0xFFFFA726,0xFF42A5F5,0xFFFFEE58,0xFF78909C))

        // ── World 3: Ocean Kingdom (new underwater artwork) ──────────────────────
        real(WorldType.OCEAN, 1,  "Tiny Turtle",       "svg:ocean_turtle",     p(0xFF66BB6A,0xFF8D6E63,0xFF26A69A,0xFFFFEE58,0xFF33691E,0xFFFFCC80))
        real(WorldType.OCEAN, 2,  "Happy Dolphin",     "svg:ocean_dolphin",    p(0xFF42A5F5,0xFF90A4AE,0xFF26C6DA,0xFFB0BEC5,0xFFFFFFFF,0xFF0288D1))
        real(WorldType.OCEAN, 3,  "Smiling Shark",     "svg:ocean_shark",      p(0xFF90A4AE,0xFF607D8B,0xFFB0BEC5,0xFF42A5F5,0xFFFFFFFF,0xFFEF5350))
        real(WorldType.OCEAN, 4,  "Goldfish",          "svg:ocean_goldfish",   p(0xFFFFA726,0xFFFF7043,0xFFFFEE58,0xFFFFFFFF,0xFFEF5350,0xFF42A5F5))
        real(WorldType.OCEAN, 5,  "Little Seahorse",   "svg:ocean_seahorse",   p(0xFFFFCA28,0xFF26A69A,0xFFF48FB1,0xFFFFEE58,0xFFFFA726,0xFF66BB6A))
        real(WorldType.OCEAN, 6,  "Rounded Starfish",  "svg:ocean_starfish",   p(0xFFF48FB1,0xFFFFA726,0xFFEC407A,0xFFFFEE58,0xFF26C6DA,0xFFFFFFFF))
        real(WorldType.OCEAN, 7,  "Walking Crab",      "svg:ocean_crab",       p(0xFFEF5350,0xFFFF7043,0xFFFFCA28,0xFF8D6E63,0xFFFFFFFF,0xFF42A5F5))
        real(WorldType.OCEAN, 8,  "Manta Ray",         "svg:ocean_ray",        p(0xFF0288D1,0xFF37474F,0xFF90A4AE,0xFF26C6DA,0xFFFFFFFF,0xFFB0BEC5))
        real(WorldType.OCEAN, 9,  "Playful Squid",     "svg:ocean_squid",      p(0xFFAB47BC,0xFFF48FB1,0xFFEC407A,0xFFFFEE58,0xFF7C4DFF,0xFF26C6DA))
        real(WorldType.OCEAN, 10, "Pufferfish",        "svg:ocean_pufferfish", p(0xFFFFEE58,0xFF66BB6A,0xFFFFA726,0xFF8D6E63,0xFF42A5F5,0xFFFFFFFF))
        real(WorldType.OCEAN, 11, "Walrus",            "svg:ocean_walrus",     p(0xFF8D6E63,0xFFA1887F,0xFFBCAAA4,0xFF607D8B,0xFFFFFFFF,0xFF5D4037))
        real(WorldType.OCEAN, 12, "Underwater Castle", "svg:ocean_castle",     p(0xFF26A69A,0xFF7C4DFF,0xFFFFCA28,0xFF42A5F5,0xFFF48FB1,0xFF607D8B))

        // ── World 4: Tiny Critters (new bug & critter artwork) ───────────────────
        real(WorldType.CRITTERS, 1,  "Baby Frog",             "svg:critter_frog",      p(0xFF66BB6A,0xFF8BC34A,0xFFFFEE58,0xFF558B2F,0xFFFFFFFF,0xFF37474F))
        real(WorldType.CRITTERS, 2,  "Ladybug",               "svg:critter_ladybug",   p(0xFFEF5350,0xFF37474F,0xFFC62828,0xFF66BB6A,0xFFFFEE58,0xFFFFFFFF))
        real(WorldType.CRITTERS, 3,  "Sleepy Snail",          "svg:critter_snail",     p(0xFF8D6E63,0xFFFFCC80,0xFFBCAAA4,0xFF66BB6A,0xFFFFA726,0xFFEC407A))
        real(WorldType.CRITTERS, 4,  "Friendly Spider",       "svg:critter_spider",    p(0xFF37474F,0xFF5D4037,0xFFAB47BC,0xFFFFEE58,0xFFEF5350,0xFF90A4AE))
        real(WorldType.CRITTERS, 5,  "Firefly",               "svg:critter_firefly",   p(0xFF66BB6A,0xFFFFF59D,0xFF8D6E63,0xFFFFA726,0xFF37474F,0xFFFFEE58))
        real(WorldType.CRITTERS, 6,  "Cricket",               "svg:critter_cricket",   p(0xFF66BB6A,0xFF33691E,0xFF8D6E63,0xFFFFEE58,0xFFA1887F,0xFF37474F))
        real(WorldType.CRITTERS, 7,  "Little Centipede",      "svg:critter_centipede", p(0xFFFF7043,0xFF8D6E63,0xFFEF5350,0xFFFFCC80,0xFF66BB6A,0xFF5D4037))
        real(WorldType.CRITTERS, 8,  "Pond Skater",           "svg:critter_skater",    p(0xFF42A5F5,0xFF26C6DA,0xFF8D6E63,0xFF66BB6A,0xFF80CBC4,0xFF37474F))
        real(WorldType.CRITTERS, 9,  "Colourful Moth",        "svg:critter_moth",      p(0xFFAB47BC,0xFFF48FB1,0xFF26A69A,0xFFFFEE58,0xFFFFA726,0xFF8D6E63))
        real(WorldType.CRITTERS, 10, "Busy Bee",              "svg:critter_bee",       p(0xFFFFEE58,0xFF37474F,0xFFFFA726,0xFF81D4FA,0xFF66BB6A,0xFFFFFFFF))
        real(WorldType.CRITTERS, 11, "Gecko on a Tree",       "svg:critter_gecko",     p(0xFF66BB6A,0xFF8D6E63,0xFF8BC34A,0xFF33691E,0xFFFFEE58,0xFFA1887F))
        real(WorldType.CRITTERS, 12, "Chameleon in a Garden", "svg:critter_chameleon", p(0xFF66BB6A,0xFF26A69A,0xFFFFA726,0xFFAB47BC,0xFFEC407A,0xFF8D6E63))

        // ── World 5: Happy Garden (new flower, plant & tree artwork) ─────────────
        real(WorldType.GARDEN, 1,  "Cactus",    "svg:garden_cactus",    p(0xFF66BB6A,0xFF2E7D32,0xFFEF5350,0xFFFFA726,0xFF8D6E63,0xFFFFEE58))
        real(WorldType.GARDEN, 2,  "Sunflower", "svg:garden_sunflower", p(0xFFFFEE58,0xFFFFB300,0xFF8D6E63,0xFF66BB6A,0xFF558B2F,0xFF5D4037))
        real(WorldType.GARDEN, 3,  "Lotus",     "svg:garden_lotus",     p(0xFFF48FB1,0xFFEC407A,0xFF66BB6A,0xFFFFEE58,0xFF26A69A,0xFFFFFFFF))
        real(WorldType.GARDEN, 4,  "Tulip",     "svg:garden_tulip",     p(0xFFEF5350,0xFFF48FB1,0xFF66BB6A,0xFFFFEE58,0xFF2E7D32,0xFFFFA726))
        real(WorldType.GARDEN, 5,  "Hibiscus",  "svg:garden_hibiscus",  p(0xFFEF5350,0xFFFF7043,0xFFFFEE58,0xFF66BB6A,0xFF2E7D32,0xFFF48FB1))
        real(WorldType.GARDEN, 6,  "Jasmine",   "svg:garden_jasmine",   p(0xFFFFFFFF,0xFFECEFF1,0xFF66BB6A,0xFFFFEE58,0xFF2E7D32,0xFFFFA726))
        real(WorldType.GARDEN, 7,  "Marigold",  "svg:garden_marigold",  p(0xFFFFA726,0xFFFF7043,0xFFFFEE58,0xFF66BB6A,0xFF2E7D32,0xFF8D6E63))
        real(WorldType.GARDEN, 8,  "Mushrooms", "svg:garden_mushrooms", p(0xFFEF5350,0xFFFFFFFF,0xFF8D6E63,0xFFFFCC80,0xFF66BB6A,0xFFC62828))
        real(WorldType.GARDEN, 9,  "Coconut",   "svg:garden_coconut",   p(0xFF8D6E63,0xFF5D4037,0xFF66BB6A,0xFF2E7D32,0xFFFFCC80,0xFF42A5F5))
        real(WorldType.GARDEN, 10, "Mango",     "svg:garden_mango",     p(0xFF66BB6A,0xFFFFA726,0xFFFFEE58,0xFF8D6E63,0xFF2E7D32,0xFFEF5350))
        real(WorldType.GARDEN, 11, "Banyan",    "svg:garden_banyan",    p(0xFF66BB6A,0xFF8D6E63,0xFF2E7D32,0xFF5D4037,0xFF8BC34A,0xFFA1887F))
        real(WorldType.GARDEN, 12, "Gardening", "svg:garden_gardening", p(0xFF42A5F5,0xFF66BB6A,0xFFFFA726,0xFFEF5350,0xFFFFEE58,0xFF8D6E63))

        // ── World 6: Fruity Friends (new fruit & veggie artwork) ─────────────────
        real(WorldType.FRUITY, 1,  "Pumpkin",    "svg:fruit_pumpkin",    p(0xFFFF9800,0xFFFF7043,0xFF66BB6A,0xFF8D6E63,0xFF2E7D32,0xFFFFCC80))
        real(WorldType.FRUITY, 2,  "Banana",     "svg:fruit_banana",     p(0xFFFFEE58,0xFFFFC107,0xFF8D6E63,0xFF66BB6A,0xFFFFF59D,0xFF5D4037))
        real(WorldType.FRUITY, 3,  "Mango",      "svg:fruit_mango",      p(0xFFFFA726,0xFFFFEE58,0xFF66BB6A,0xFFEF5350,0xFF8D6E63,0xFF2E7D32))
        real(WorldType.FRUITY, 4,  "Orange",     "svg:fruit_orange",     p(0xFFFF9800,0xFFFFA726,0xFF66BB6A,0xFFFFEE58,0xFF8D6E63,0xFF2E7D32))
        real(WorldType.FRUITY, 5,  "Strawberry", "svg:fruit_strawberry", p(0xFFEF5350,0xFF66BB6A,0xFFFFEE58,0xFFC62828,0xFF2E7D32,0xFFFFCDD2))
        real(WorldType.FRUITY, 6,  "Watermelon", "svg:fruit_watermelon", p(0xFF66BB6A,0xFFEF5350,0xFF2E7D32,0xFFF48FB1,0xFF37474F,0xFFFFFFFF))
        real(WorldType.FRUITY, 7,  "Grapes",     "svg:fruit_grapes",     p(0xFFAB47BC,0xFF7C4DFF,0xFF66BB6A,0xFF2E7D32,0xFF8D6E63,0xFFCE93D8))
        real(WorldType.FRUITY, 8,  "Cherries",   "svg:fruit_cherries",   p(0xFFEF5350,0xFFC62828,0xFF66BB6A,0xFF2E7D32,0xFF8D6E63,0xFFFFEE58))
        real(WorldType.FRUITY, 9,  "Pear",       "svg:fruit_pear",       p(0xFF8BC34A,0xFF66BB6A,0xFFFFEE58,0xFF8D6E63,0xFF2E7D32,0xFF5D4037))
        real(WorldType.FRUITY, 10, "Tomato",     "svg:fruit_tomato",     p(0xFFEF5350,0xFF66BB6A,0xFFC62828,0xFF2E7D32,0xFFFFA726,0xFFFFEE58))
        real(WorldType.FRUITY, 11, "Apple",      "svg:fruit_apple",      p(0xFFEF5350,0xFF66BB6A,0xFFC62828,0xFF8D6E63,0xFFFFEE58,0xFF2E7D32))
        real(WorldType.FRUITY, 12, "Veggies",    "svg:fruit_veggies",    p(0xFF7C4DFF,0xFF66BB6A,0xFFEF5350,0xFFAB47BC,0xFF2E7D32,0xFFFFEE58))

        // ── World 7: Yummy Treats (new food & treat artwork) ─────────────────────
        real(WorldType.KITCHEN, 1,  "Ice Cream", "svg:food_icecream",  p(0xFFF48FB1,0xFFFFF59D,0xFF8D6E63,0xFFFFFFFF,0xFF42A5F5,0xFFEC407A))
        real(WorldType.KITCHEN, 2,  "Cupcake",   "svg:food_cupcake",   p(0xFFF48FB1,0xFF8D6E63,0xFFFFF59D,0xFFEF5350,0xFFFFFFFF,0xFFAB47BC))
        real(WorldType.KITCHEN, 3,  "Doughnut",  "svg:food_doughnut",  p(0xFFF48FB1,0xFF8D6E63,0xFFFFEE58,0xFF66BB6A,0xFF42A5F5,0xFFEC407A))
        real(WorldType.KITCHEN, 4,  "Chocolate", "svg:food_chocolate", p(0xFF5D4037,0xFF8D6E63,0xFFBCAAA4,0xFFFFCC80,0xFFFFFFFF,0xFFEF5350))
        real(WorldType.KITCHEN, 5,  "Cookies",   "svg:food_cookies",   p(0xFF8D6E63,0xFFBCAAA4,0xFF5D4037,0xFFFFCC80,0xFF37474F,0xFFFFFFFF))
        real(WorldType.KITCHEN, 6,  "Burger",    "svg:food_burger",    p(0xFF8D6E63,0xFFFFCA28,0xFF66BB6A,0xFFEF5350,0xFFFFCC80,0xFF5D4037))
        real(WorldType.KITCHEN, 7,  "Fries",     "svg:food_fries",     p(0xFFFFCA28,0xFFEF5350,0xFFFFEE58,0xFF8D6E63,0xFFFFFFFF,0xFFFF7043))
        real(WorldType.KITCHEN, 8,  "Popcorn",   "svg:food_popcorn",   p(0xFFFFEE58,0xFFEF5350,0xFFFFFFFF,0xFFFFCA28,0xFF8D6E63,0xFFFF7043))
        real(WorldType.KITCHEN, 9,  "Samosa",    "svg:food_samosa",    p(0xFFFFA726,0xFF8D6E63,0xFFFFCC80,0xFF66BB6A,0xFFEF5350,0xFF5D4037))
        real(WorldType.KITCHEN, 10, "Juice",     "svg:food_juice",     p(0xFFFF9800,0xFFFFEE58,0xFF66BB6A,0xFFEF5350,0xFF42A5F5,0xFFFFFFFF))
        real(WorldType.KITCHEN, 11, "Milkshake", "svg:food_milkshake", p(0xFFF48FB1,0xFFFFF59D,0xFFEF5350,0xFFFFFFFF,0xFF8D6E63,0xFFEC407A))
        real(WorldType.KITCHEN, 12, "Bakery",    "svg:food_bakery",    p(0xFF8D6E63,0xFFFFCC80,0xFFFFA726,0xFF5D4037,0xFFEF5350,0xFFFFFFFF))

        // ── World 9: Little Pets (new cuddly pet & baby animal artwork) ──────────
        real(WorldType.CHIBI, 1,  "Squirrel", "svg:pet_squirrel", p(0xFFFF7043,0xFF8D6E63,0xFFFFCC80,0xFFA1887F,0xFFFFFFFF,0xFF5D4037))
        real(WorldType.CHIBI, 2,  "Kitty",    "svg:pet_kitty",    p(0xFFFFB74D,0xFFFFCC80,0xFFF48FB1,0xFFEC407A,0xFFFFFFFF,0xFF42A5F5))
        real(WorldType.CHIBI, 3,  "Bunny",    "svg:pet_bunny",    p(0xFFBCAAA4,0xFFD7CCC8,0xFFF48FB1,0xFFFFFFFF,0xFF8D6E63,0xFFFFEE58))
        real(WorldType.CHIBI, 4,  "Teddy",    "svg:pet_teddy",    p(0xFF8D6E63,0xFFA1887F,0xFFBCAAA4,0xFFFFCC80,0xFF5D4037,0xFFEF5350))
        real(WorldType.CHIBI, 5,  "Hamster",  "svg:pet_hamster",  p(0xFFFFCC80,0xFF8D6E63,0xFFFFFFFF,0xFFA1887F,0xFFEF5350,0xFF5D4037))
        real(WorldType.CHIBI, 6,  "Piglet",   "svg:pet_pig",      p(0xFFF48FB1,0xFFF8BBD0,0xFFEC407A,0xFFFFFFFF,0xFF8D6E63,0xFF66BB6A))
        real(WorldType.CHIBI, 7,  "Lamb",     "svg:pet_sheep",    p(0xFFFFFFFF,0xFFECEFF1,0xFF8D6E63,0xFFFFCC80,0xFF66BB6A,0xFF37474F))
        real(WorldType.CHIBI, 8,  "Cow",      "svg:pet_cow",      p(0xFFBCAAA4,0xFFD7CCC8,0xFF8D6E63,0xFFFFFFFF,0xFFF48FB1,0xFF37474F))
        real(WorldType.CHIBI, 9,  "Pony",     "svg:pet_pony",     p(0xFF8D6E63,0xFFBCAAA4,0xFFFFCC80,0xFFF48FB1,0xFFFFFFFF,0xFF5D4037))
        real(WorldType.CHIBI, 10, "Hedgehog", "svg:pet_hedgehog", p(0xFF8D6E63,0xFFA1887F,0xFFFFCC80,0xFF5D4037,0xFFFFFFFF,0xFF66BB6A))
        real(WorldType.CHIBI, 11, "Puppy",    "svg:pet_puppy",    p(0xFF8D6E63,0xFFD7CCC8,0xFF37474F,0xFFEF5350,0xFFFFFFFF,0xFFFFEE58))
        real(WorldType.CHIBI, 12, "Raccoon",  "svg:pet_raccoon",  p(0xFF90A4AE,0xFF607D8B,0xFF37474F,0xFFFFFFFF,0xFFBCAAA4,0xFFEF5350))

        // ── World 10: Fantasy Kingdom (new storybook artwork) ────────────────────
        real(WorldType.FANTASY, 1,  "Pretty Mermaid",  "svg:fantasy_mermaid", p(0xFF26C6DA,0xFFF48FB1,0xFF66BB6A,0xFFFFEE58,0xFF8D6E63,0xFFAB47BC))
        real(WorldType.FANTASY, 2,  "Friendly Dragon", "svg:fantasy_dragon",  p(0xFF66BB6A,0xFF8BC34A,0xFFEF5350,0xFFFFEE58,0xFF37474F,0xFFFFCC80))
        real(WorldType.FANTASY, 3,  "Little Fairy",    "svg:fantasy_fairy",   p(0xFFF48FB1,0xFFCE93D8,0xFFFFF176,0xFF81D4FA,0xFFFFAB91,0xFFA5D6A7))
        real(WorldType.FANTASY, 4,  "Brave Prince",    "svg:fantasy_prince",  p(0xFF42A5F5,0xFFEF5350,0xFFFFCA28,0xFF8D6E63,0xFFFFCC80,0xFFFFFFFF))
        real(WorldType.FANTASY, 5,  "Magical Unicorn", "svg:fantasy_unicorn", p(0xFFF48FB1,0xFFCE93D8,0xFFFFF176,0xFF42A5F5,0xFFFFFFFF,0xFF7C4DFF))
        real(WorldType.FANTASY, 6,  "Magic Phoenix",   "svg:fantasy_phoenix", p(0xFFFF7043,0xFFFFA726,0xFFFFEE58,0xFFEF5350,0xFF7C4DFF,0xFFFFFFFF))
        real(WorldType.FANTASY, 7,  "Forest Elf",      "svg:fantasy_elf",     p(0xFF66BB6A,0xFF8BC34A,0xFFFFCC80,0xFFEF5350,0xFF8D6E63,0xFFFFEE58))
        real(WorldType.FANTASY, 8,  "Fairy Castle",    "svg:fantasy_castle",  p(0xFFAB47BC,0xFF7C4DFF,0xFF42A5F5,0xFFFFCA28,0xFFF48FB1,0xFF90A4AE))
        real(WorldType.FANTASY, 9,  "Magic Potions",   "svg:fantasy_potion",  p(0xFF7C4DFF,0xFF26C6DA,0xFFEC407A,0xFFFFEE58,0xFF66BB6A,0xFFFFFFFF))
        real(WorldType.FANTASY, 10, "Golden Crown",    "svg:fantasy_crown",   p(0xFFFFCA28,0xFFFFD54F,0xFFFF7043,0xFFEC407A,0xFF42A5F5,0xFFFFFFFF))
        real(WorldType.FANTASY, 11, "Magic Lamp",      "svg:fantasy_lamp",    p(0xFFFFCA28,0xFFFFB300,0xFF7C4DFF,0xFF26C6DA,0xFFEF5350,0xFFFFFFFF))
        real(WorldType.FANTASY, 12, "Fairy House",     "svg:fantasy_house",   p(0xFFEF5350,0xFFFF7043,0xFFFFFFFF,0xFF66BB6A,0xFF8D6E63,0xFFFFEE58))

        // ── World 11: Dino Discovery ─────────────────────────────────────────────
        real(WorldType.DINO, 1,  "Baby T-Rex",         "svg:dino_trex",         p(0xFF66BB6A,0xFF8BC34A,0xFFFFEE58,0xFF8D6E63,0xFF33691E,0xFFFFFFFF))
        real(WorldType.DINO, 2,  "Triceratops",        "svg:dino_triceratops",  p(0xFF66BB6A,0xFFFFCC80,0xFF8D6E63,0xFFEF5350,0xFFFFEE58,0xFF558B2F))
        real(WorldType.DINO, 3,  "Spinosaurus",        "svg:dino_spinosaurus",  p(0xFF42A5F5,0xFF26A69A,0xFFFF7043,0xFFFFEE58,0xFF37474F,0xFF8D6E63))
        real(WorldType.DINO, 4,  "Parasaurolophus",    "svg:dino_parasaur",     p(0xFFFFA726,0xFF66BB6A,0xFFAB47BC,0xFFFFEE58,0xFF8D6E63,0xFF42A5F5))
        real(WorldType.DINO, 5,  "Pteranodon",         "svg:dino_pteranodon",   p(0xFF8D6E63,0xFFFFCC80,0xFF42A5F5,0xFFEF5350,0xFFFFEE58,0xFFFFFFFF))
        real(WorldType.DINO, 6,  "Apatosaurus",        "svg:dino_apatosaurus",  p(0xFF66BB6A,0xFF8BC34A,0xFF8D6E63,0xFFFFEE58,0xFF33691E,0xFF26A69A))
        real(WorldType.DINO, 7,  "Pachycephalosaurus", "svg:dino_pachy",        p(0xFFFFA726,0xFF8D6E63,0xFF66BB6A,0xFFEF5350,0xFFFFEE58,0xFFBCAAA4))
        real(WorldType.DINO, 8,  "Mosasaurus",         "svg:dino_mosasaurus",   p(0xFF0288D1,0xFF26C6DA,0xFF66BB6A,0xFF90A4AE,0xFFFFFFFF,0xFFFFEE58))
        real(WorldType.DINO, 9,  "Oviraptor",          "svg:dino_oviraptor",    p(0xFF66BB6A,0xFFFFCC80,0xFFFF7043,0xFFFFEE58,0xFF8D6E63,0xFF42A5F5))
        real(WorldType.DINO, 10, "Woolly Mammoth",     "svg:dino_mammoth",      p(0xFF8D6E63,0xFFA1887F,0xFFBCAAA4,0xFFFFCC80,0xFF5D4037,0xFFFFFFFF))
        real(WorldType.DINO, 11, "Saber-Tooth Cat",    "svg:dino_sabertooth",   p(0xFFFFB74D,0xFFFFCC80,0xFF8D6E63,0xFFFFFFFF,0xFF5D4037,0xFF37474F))
        real(WorldType.DINO, 12, "Hatching Eggs",      "svg:dino_eggs",         p(0xFF66BB6A,0xFFFFEE58,0xFFFFCC80,0xFF8D6E63,0xFFFFFFFF,0xFF8BC34A))

        // ── World 12: Cosmic Voyage ──────────────────────────────────────────────
        real(WorldType.COSMIC, 1,  "Friendly Alien", "svg:cosmic_alien",       p(0xFF66BB6A,0xFF9CCC65,0xFF7C4DFF,0xFFFFEE58,0xFFEC407A,0xFFFFFFFF))
        real(WorldType.COSMIC, 2,  "Little Astronaut","svg:cosmic_astronaut",  p(0xFFFFFFFF,0xFF42A5F5,0xFFEF5350,0xFFFFCA28,0xFF90A4AE,0xFF37474F))
        real(WorldType.COSMIC, 3,  "Flying Saucer",  "svg:cosmic_ufo",         cool)
        real(WorldType.COSMIC, 4,  "Robo Buddy",     "svg:cosmic_robot",       p(0xFF90A4AE,0xFF42A5F5,0xFFEF5350,0xFFFFEE58,0xFF66BB6A,0xFF37474F))
        real(WorldType.COSMIC, 5,  "Ringed Planet",  "svg:cosmic_planet",      p(0xFFFFA726,0xFFFFCC80,0xFF8D6E63,0xFFFFEE58,0xFFBCAAA4,0xFFEF5350))
        real(WorldType.COSMIC, 6,  "Satellite",      "svg:cosmic_satellite",   p(0xFFFFCA28,0xFF90A4AE,0xFF42A5F5,0xFFEF5350,0xFFFFFFFF,0xFF37474F))
        real(WorldType.COSMIC, 7,  "Space Station",  "svg:cosmic_station",     p(0xFF90A4AE,0xFFFFCA28,0xFF42A5F5,0xFFBDBDBD,0xFFEF5350,0xFF37474F))
        real(WorldType.COSMIC, 8,  "Moon Rover",     "svg:cosmic_rover",       p(0xFFFFCA28,0xFF90A4AE,0xFFEF5350,0xFF42A5F5,0xFFBCAAA4,0xFF37474F))
        real(WorldType.COSMIC, 9,  "Rocket",         "svg:cosmic_rocket",      space)
        real(WorldType.COSMIC, 10, "Space Telescope","svg:cosmic_telescope",   p(0xFF90A4AE,0xFF42A5F5,0xFFFFCA28,0xFFBDBDBD,0xFFEF5350,0xFF37474F))
        real(WorldType.COSMIC, 11, "Moon Base",      "svg:cosmic_moonbase",    p(0xFFBDBDBD,0xFF42A5F5,0xFFFFCA28,0xFF90A4AE,0xFFEF5350,0xFFFFFFFF))
        real(WorldType.COSMIC, 12, "Solar System",   "svg:cosmic_solarsystem", p(0xFFFFCA28,0xFFFF7043,0xFF42A5F5,0xFF66BB6A,0xFFAB47BC,0xFF26C6DA))

        // ── World 17: Sports Champions ───────────────────────────────────────────
        real(WorldType.SPORTS, 1,  "Football",      "svg:sport_football",    p(0xFF66BB6A,0xFF37474F,0xFFFFFFFF,0xFFEF5350,0xFF8BC34A,0xFF42A5F5))
        real(WorldType.SPORTS, 2,  "Cricket",       "svg:sport_cricket",     p(0xFF8D6E63,0xFFEF5350,0xFFFFCC80,0xFF66BB6A,0xFFFFEE58,0xFFFFFFFF))
        real(WorldType.SPORTS, 3,  "Tennis",        "svg:sport_tennis",      p(0xFF9CCC65,0xFFFFEE58,0xFFEF5350,0xFF42A5F5,0xFF8D6E63,0xFFFFFFFF))
        real(WorldType.SPORTS, 4,  "Table Tennis",  "svg:sport_tabletennis", p(0xFFEF5350,0xFF42A5F5,0xFFFF7043,0xFFFFFFFF,0xFF37474F,0xFF66BB6A))
        real(WorldType.SPORTS, 5,  "Bowling",       "svg:sport_bowling",     p(0xFF42A5F5,0xFF7C4DFF,0xFFEF5350,0xFFFFFFFF,0xFFFFEE58,0xFF37474F))
        real(WorldType.SPORTS, 6,  "Swimming",      "svg:sport_swimming",    p(0xFF26C6DA,0xFF42A5F5,0xFFFFCC80,0xFF8D6E63,0xFFEF5350,0xFFFFEE58))
        real(WorldType.SPORTS, 7,  "Cycling",       "svg:sport_cycling",     p(0xFFEF5350,0xFF42A5F5,0xFF37474F,0xFFFFCA28,0xFF66BB6A,0xFFFFFFFF))
        real(WorldType.SPORTS, 8,  "Running",       "svg:sport_running",     p(0xFFFF7043,0xFF42A5F5,0xFFFFCC80,0xFF8D6E63,0xFF66BB6A,0xFFFFEE58))
        real(WorldType.SPORTS, 9,  "Boxing",        "svg:sport_boxing",      p(0xFFEF5350,0xFFC62828,0xFF8D6E63,0xFFFFCC80,0xFFFFEE58,0xFFFFFFFF))
        real(WorldType.SPORTS, 10, "Roller Skating","svg:sport_skating",     p(0xFFEC407A,0xFF42A5F5,0xFFFFCA28,0xFF66BB6A,0xFF37474F,0xFFFFFFFF))
        real(WorldType.SPORTS, 11, "Martial Arts",  "svg:sport_martialarts", p(0xFFFFFFFF,0xFF37474F,0xFFEF5350,0xFFFFCC80,0xFF42A5F5,0xFFFFEE58))
        real(WorldType.SPORTS, 12, "Chess",         "svg:sport_chess",       p(0xFF37474F,0xFFFFFFFF,0xFF8D6E63,0xFFFFCC80,0xFFFFCA28,0xFFBCAAA4))

    }
}
