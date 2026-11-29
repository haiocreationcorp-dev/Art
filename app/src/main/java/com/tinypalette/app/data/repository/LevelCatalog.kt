package com.tinypalette.app.data.repository

import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.model.Level

/** The fixed 27-picture catalogue (stage numbers are unique and ordered inside each world). */
object LevelCatalog {

    private fun p(vararg c: Long) = c.map { it.toInt() }

    private val green = p(0xFF66BB6A, 0xFF8BC34A, 0xFFFFEE58, 0xFF8D6E63, 0xFFFFA726, 0xFF26A69A)
    private val warm = p(0xFFFFB300, 0xFFFF7043, 0xFFFFEE58, 0xFF8D6E63, 0xFFEF5350, 0xFFFFCC80)
    private val cool = p(0xFF42A5F5, 0xFF26C6DA, 0xFFAB47BC, 0xFFEC407A, 0xFFFFEE58, 0xFF66BB6A)
    private val pink = p(0xFFF48FB1, 0xFFCE93D8, 0xFFFFF176, 0xFF81D4FA, 0xFFFFAB91, 0xFFA5D6A7)
    private val space = p(0xFF5C6BC0, 0xFFEF5350, 0xFFFFCA28, 0xFF26C6DA, 0xFFAB47BC, 0xFFBDBDBD)

    val levels: List<Level> = buildList {
        var id = 1
        fun add(w: WorldType, stage: Int, title: String, tpl: String, pal: List<Int>) {
            add(Level(id++, w, stage, title, tpl, pal))
        }
        add(WorldType.SAFARI, 1, "Tiny Turtle", "turtle", green)
        add(WorldType.SAFARI, 2, "Lion King", "lion", warm)
        add(WorldType.SAFARI, 3, "Big Elephant", "elephant", p(0xFF90A4AE, 0xFFB0BEC5, 0xFFF48FB1, 0xFFFFEE58, 0xFF78909C, 0xFFFFFFFF))
        add(WorldType.SAFARI, 4, "Panda Pal", "panda", p(0xFF37474F, 0xFFFFFFFF, 0xFF66BB6A, 0xFFF48FB1, 0xFF8D6E63, 0xFFECEFF1))
        add(WorldType.SAFARI, 5, "Koala Hug", "koala", p(0xFF90A4AE, 0xFFB0BEC5, 0xFF8D6E63, 0xFF66BB6A, 0xFF37474F, 0xFFF48FB1))
        add(WorldType.SAFARI, 6, "Tall Giraffe", "giraffe", warm)

        add(WorldType.SKY, 1, "Rainbow Parrot", "parrot", p(0xFFEF5350, 0xFF42A5F5, 0xFFFFEE58, 0xFF66BB6A, 0xFFFFA726, 0xFF8D6E63))
        add(WorldType.SKY, 2, "Wise Owl", "owl", p(0xFF8D6E63, 0xFFBCAAA4, 0xFFFFEE58, 0xFFFFA726, 0xFFFFFFFF, 0xFF5D4037))
        add(WorldType.SKY, 3, "Duckling", "duckling", p(0xFFFFEE58, 0xFFFFA726, 0xFF42A5F5, 0xFF8D6E63, 0xFFFFFFFF, 0xFF66BB6A))
        add(WorldType.SKY, 4, "Flamingo", "flamingo", p(0xFFF48FB1, 0xFFEC407A, 0xFF37474F, 0xFFFFEE58, 0xFF42A5F5, 0xFFFFCDD2))
        add(WorldType.SKY, 5, "Hummingbird", "hummingbird", p(0xFF26A69A, 0xFF66BB6A, 0xFFEF5350, 0xFFFFEE58, 0xFF8D6E63, 0xFFAB47BC))

        add(WorldType.GARDEN, 1, "Sunflower", "sunflower", p(0xFFFFEE58, 0xFFFFB300, 0xFF8D6E63, 0xFF66BB6A, 0xFF558B2F, 0xFF5D4037))
        add(WorldType.GARDEN, 2, "Red Rose", "rose", p(0xFFEF5350, 0xFFE91E63, 0xFF66BB6A, 0xFF2E7D32, 0xFFF48FB1, 0xFFC62828))
        add(WorldType.GARDEN, 3, "Cactus", "cactus", p(0xFF66BB6A, 0xFF2E7D32, 0xFFEF5350, 0xFFFFA726, 0xFF8D6E63, 0xFFFFEE58))
        add(WorldType.GARDEN, 4, "Big Oak", "oak", p(0xFF66BB6A, 0xFF8BC34A, 0xFF8D6E63, 0xFF5D4037, 0xFFFFEE58, 0xFF2E7D32))
        add(WorldType.GARDEN, 5, "Strawberry", "strawberry", p(0xFFEF5350, 0xFF66BB6A, 0xFFFFEE58, 0xFFC62828, 0xFF2E7D32, 0xFFFFCDD2))

        add(WorldType.CRITTERS, 1, "Butterfly", "butterfly", p(0xFFAB47BC, 0xFFEC407A, 0xFFFFA726, 0xFF42A5F5, 0xFFFFEE58, 0xFF37474F))
        add(WorldType.CRITTERS, 2, "Busy Bee", "bee", p(0xFFFFEE58, 0xFF37474F, 0xFF81D4FA, 0xFFFFA726, 0xFF66BB6A, 0xFFEC407A))
        add(WorldType.CRITTERS, 3, "Ladybug", "ladybug", p(0xFFEF5350, 0xFF37474F, 0xFF66BB6A, 0xFFFFEE58, 0xFFFFFFFF, 0xFFC62828))
        add(WorldType.CRITTERS, 4, "Sleepy Snail", "snail", p(0xFF8D6E63, 0xFFFFCC80, 0xFFFFA726, 0xFFBCAAA4, 0xFF66BB6A, 0xFFEC407A))

        add(WorldType.CHIBI, 1, "Kitten", "kitten", p(0xFFFFB74D, 0xFFFFCC80, 0xFFF48FB1, 0xFFEC407A, 0xFFFFFFFF, 0xFF42A5F5))
        add(WorldType.CHIBI, 2, "Puppy", "puppy", p(0xFF8D6E63, 0xFFD7CCC8, 0xFF37474F, 0xFFEF5350, 0xFFFFFFFF, 0xFFFFEE58))
        add(WorldType.CHIBI, 3, "Unicorn", "unicorn", pink)

        add(WorldType.COSMIC, 1, "Rocket", "rocket", space)
        add(WorldType.COSMIC, 2, "Ringed Planet", "planet", p(0xFFFFA726, 0xFFFFCC80, 0xFF8D6E63, 0xFFFFEE58, 0xFFBCAAA4, 0xFFEF5350))
        add(WorldType.COSMIC, 3, "Flying Saucer", "ufo", cool)
        add(WorldType.COSMIC, 4, "Robo Buddy", "robot", p(0xFF90A4AE, 0xFF42A5F5, 0xFFEF5350, 0xFFFFEE58, 0xFF66BB6A, 0xFF37474F))
    }
}
