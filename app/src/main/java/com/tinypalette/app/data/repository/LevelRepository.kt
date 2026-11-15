package com.tinypalette.app.data.repository

import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.model.Level
import com.tinypalette.app.data.model.UserProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LevelRepository {

    private val allLevels = listOf(
        // Animals (6)
        Level(1, WorldType.SAFARI_EXPLORER, 1, "Sunny Turtle", "turtle", "Sunny Turtle! Turtles have super strong green shells and love to swim in the sea!", listOf(0xFF4CAF50, 0xFF8BC34A, 0xFFFFEB3B), starsEarned = 3, isUnlocked = true),
        Level(2, WorldType.SAFARI_EXPLORER, 2, "Brave Lion Cub", "lion", "Brave Lion Cub! Lions are known as kings of the jungle with fluffy golden manes!", listOf(0xFFFFA000, 0xFFFFC107, 0xFF795548), starsEarned = 0, isUnlocked = true),
        Level(3, WorldType.SAFARI_EXPLORER, 3, "Happy Elephant", "elephant", "Happy Elephant! Elephants use their long trunks to spray water and eat sweet peanuts!", listOf(0xFF90A4AE, 0xFF78909C, 0xFFE91E63), starsEarned = 0, isUnlocked = true),
        Level(4, WorldType.SAFARI_EXPLORER, 4, "Chubby Panda", "panda", "Chubby Panda! Pandas love munching on tasty green bamboo leaves all day!", listOf(0xFF212121, 0xFFFFFFFF, 0xFF4CAF50), starsEarned = 0, isUnlocked = true),
        Level(5, WorldType.SAFARI_EXPLORER, 5, "Sleepy Koala", "koala", "Sleepy Koala! Koalas love hugging tall eucalyptus trees in Australia!", listOf(0xFF90A4AE, 0xFFCFD8DC, 0xFF212121), starsEarned = 0, isUnlocked = true),
        Level(6, WorldType.SAFARI_EXPLORER, 6, "Tall Giraffe", "giraffe", "Tall Giraffe! Giraffes are the tallest animals on Earth and reach the sweetest tree leaves!", listOf(0xFFFBC02D, 0xFFFFE082, 0xFFE65100), starsEarned = 0, isUnlocked = true),

        // Birds & Sky (5)
        Level(7, WorldType.TINY_CRITTERS, 1, "Rainbow Parrot", "parrot", "Rainbow Parrot! Parrots have colorful feathers and can repeat words you say!", listOf(0xFFFF1744, 0xFF00E676, 0xFFFFD600), starsEarned = 0, isUnlocked = true),
        Level(8, WorldType.TINY_CRITTERS, 2, "Wise Owl", "owl", "Wise Owl! Owls have huge round eyes that can see clearly in the dark night sky!", listOf(0xFF8D6E63, 0xFFBCAAA4, 0xFF212121), starsEarned = 0, isUnlocked = true),
        Level(9, WorldType.TINY_CRITTERS, 3, "Yellow Duckling", "duck", "Yellow Duckling! Little ducks go quack quack and paddle happily in the pond!", listOf(0xFFFFEB3B, 0xFFFFEE58, 0xFFFF9800), starsEarned = 0, isUnlocked = true),
        Level(10, WorldType.TINY_CRITTERS, 4, "Pink Flamingo", "flamingo", "Pink Flamingo! Flamingos have pretty pink feathers and love standing on one leg!", listOf(0xFFFF4081, 0xFFFF80AB, 0xFF212121), starsEarned = 0, isUnlocked = true),
        Level(11, WorldType.TINY_CRITTERS, 5, "Sweet Hummingbird", "hummingbird", "Sweet Hummingbird! Hummingbirds flap their tiny wings super fast and drink sweet flower nectar!", listOf(0xFF00E5FF, 0xFF80D8FF, 0xFFFF4081), starsEarned = 0, isUnlocked = true),

        // Plants & Flowers (5)
        Level(12, WorldType.ENCHANTED_GARDEN, 1, "Golden Sunflower", "sunflower", "Golden Sunflower! Sunflowers always turn their bright yellow heads to follow the warm sunshine!", listOf(0xFFFFEB3B, 0xFFFF9800, 0xFF4CAF50), starsEarned = 0, isUnlocked = true),
        Level(13, WorldType.ENCHANTED_GARDEN, 2, "Magic Rose", "rose", "Magic Rose! Roses are lovely flowers with soft petals and a sweet magical perfume!", listOf(0xFFE91E63, 0xFFFF4081, 0xFF81C784), starsEarned = 0, isUnlocked = true),
        Level(14, WorldType.ENCHANTED_GARDEN, 3, "Desert Cactus", "cactus", "Desert Cactus! Cactus plants grow in sunny deserts and store fresh water inside!", listOf(0xFF4CAF50, 0xFF66BB6A, 0xFFFF9800), starsEarned = 0, isUnlocked = true),
        Level(15, WorldType.ENCHANTED_GARDEN, 4, "Mighty Oak Tree", "tree", "Mighty Oak Tree! Big trees give fresh air, cool shade, and homes for little birds!", listOf(0xFF2E7D32, 0xFF4CAF50, 0xFF795548), starsEarned = 0, isUnlocked = true),
        Level(16, WorldType.ENCHANTED_GARDEN, 5, "Sweet Strawberry", "strawberry", "Sweet Strawberry! Strawberries are juicy red fruits with tiny seeds and green leafy hats!", listOf(0xFFFF1744, 0xFFD50000, 0xFF4CAF50), starsEarned = 0, isUnlocked = true),

        // Insects (4)
        Level(17, WorldType.TINY_CRITTERS, 1, "Fancy Butterfly", "butterfly", "Fancy Butterfly! Butterflies dance in the flower garden with beautiful patterned wings!", listOf(0xFFAB47BC, 0xFFCE93D8, 0xFF212121), starsEarned = 0, isUnlocked = true),
        Level(18, WorldType.TINY_CRITTERS, 2, "Busy Honeybee", "bee", "Busy Honeybee! Honeybees buzz happily and make delicious sweet golden honey!", listOf(0xFFFFC107, 0xFFFFD54F, 0xFF212121), starsEarned = 0, isUnlocked = true),
        Level(19, WorldType.TINY_CRITTERS, 3, "Lucky Ladybug", "ladybug", "Lucky Ladybug! Ladybugs are bright red beetles with cute black polka dots!", listOf(0xFFD50000, 0xFFFF1744, 0xFF212121), starsEarned = 0, isUnlocked = true),
        Level(20, WorldType.TINY_CRITTERS, 4, "Silly Snail", "snail", "Silly Snail! Snails carry their cozy spiral houses everywhere they slide!", listOf(0xFF8D6E63, 0xFFFFB74D, 0xFF81C784), starsEarned = 0, isUnlocked = true),

        // Chibi & Fantasy (4)
        Level(21, WorldType.CHIBI_FRIENDS, 1, "Chibi Kitten", "chibi_cat", "Chibi Kitten! Cute little kittens love playing with yarn balls and purring softly!", listOf(0xFFFFB74D, 0xFFFFE0B2, 0xFFFF4081), starsEarned = 0, isUnlocked = true),
        Level(22, WorldType.CHIBI_FRIENDS, 2, "Playful Puppy", "puppy", "Playful Puppy! Puppies wag their tails with joy and love fetching rubber balls!", listOf(0xFF8D6E63, 0xFF6D4C41, 0xFFA1887F), starsEarned = 0, isUnlocked = true),
        Level(23, WorldType.CHIBI_FRIENDS, 3, "Magic Unicorn", "unicorn", "Magic Unicorn! Unicorns are magical creatures with sparkling spiral horns and rainbow manes!", listOf(0xFFEA80FC, 0xFFFFD54F, 0xFFFCE4EC), starsEarned = 0, isUnlocked = true),
        Level(24, WorldType.COSMIC_VOYAGE, 1, "Cosmic Rocket", "rocket", "Cosmic Rocket! 3, 2, 1, Blast off into the stars to explore new planets!", listOf(0xFF304FFE, 0xFF3F51B5, 0xFF00E5FF), starsEarned = 0, isUnlocked = true)
    )

    private val _levelsFlow = MutableStateFlow(allLevels)
    val levelsFlow: StateFlow<List<Level>> = _levelsFlow.asStateFlow()

    private val _userProgress = MutableStateFlow(
        UserProgress(
            totalStars = 3,
            completedLevels = setOf(1),
            unlockedWorlds = WorldType.values().toSet()
        )
    )
    val userProgress: StateFlow<UserProgress> = _userProgress.asStateFlow()

    fun completeLevel(levelId: Int, starsEarned: Int) {
        val currentLevels = _levelsFlow.value.toMutableList()
        val index = currentLevels.indexOfFirst { it.id == levelId }
        if (index != -1) {
            val oldLevel = currentLevels[index]
            val updatedStars = maxOf(oldLevel.starsEarned, starsEarned)
            currentLevels[index] = oldLevel.copy(starsEarned = updatedStars)

            _levelsFlow.value = currentLevels

            val newCompleted = _userProgress.value.completedLevels + levelId
            val newTotalStars = currentLevels.sumOf { it.starsEarned }

            _userProgress.value = UserProgress(
                totalStars = newTotalStars,
                completedLevels = newCompleted,
                unlockedWorlds = WorldType.values().toSet()
            )
        }
    }

    fun getLevelById(id: Int): Level? {
        return _levelsFlow.value.find { it.id == id }
    }
}
