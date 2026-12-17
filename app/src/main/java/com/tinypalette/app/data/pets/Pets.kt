package com.tinypalette.app.data.pets

import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.model.Level
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * One pet reward per playable world (the 12 worlds that have pictures). A pet is earned by finishing
 * every picture in its world; each world's pet is distinct, so the collection shows 12 different
 * friends. [com.tinypalette.app.ui.pets.PetArt] draws each one in code.
 */
enum class PetType(val petName: String, val world: WorldType, val welcome: Boolean = false) {
    // Welcome / starter pet — granted on first launch, no world to finish. World is a harmless
    // default (SAFARI) so downstream code that reads pet.world.* keeps working; the Pet Corner
    // checks [welcome] to show a friendly "starter friend" label instead of world progress.
    SQUIRREL("Nutty", WorldType.SAFARI, welcome = true), // squirrel
    DOG("Biscuit", WorldType.SAFARI),      // puppy
    BIRD("Tweety", WorldType.SKY),         // budgie
    FISH("Bubbles", WorldType.OCEAN),      // goldfish
    FROG("Lily", WorldType.CRITTERS),      // frog
    BUNNY("Hopper", WorldType.GARDEN),     // rabbit
    LAMB("Woolly", WorldType.FRUITY),      // lamb
    HAMSTER("Cookie", WorldType.KITCHEN),  // hamster
    CAT("Whiskers", WorldType.CHIBI),      // kitten
    LION("Leo", WorldType.FANTASY),        // lion
    DINO("Roary", WorldType.DINO),         // baby dino
    ALIEN("Zippy", WorldType.COSMIC),      // alien
    PIG("Rosie", WorldType.SPORTS);        // piglet

    companion object {
        fun parse(name: String?): PetType? = entries.firstOrNull { it.name == name }
    }
}

interface PetStorage {
    fun loadEarned(): Set<String>
    fun saveEarned(names: Set<String>)
    fun loadBuddy(): String?
    fun saveBuddy(name: String?)
}

/**
 * Earned pets are stored and never lost (P-2). [starsOf] is read lazily, so [refresh] must be called
 * after a result is recorded; it returns the pets that were earned by that call.
 */
class PetsRepository(
    private val storage: PetStorage,
    private val levels: List<Level>,
    private val starsOf: (Int) -> Int
) {
    private val _earned = MutableStateFlow(storage.loadEarned().mapNotNull { PetType.parse(it) }.toSet())
    val earned: StateFlow<Set<PetType>> = _earned

    private val _buddy = MutableStateFlow(PetType.parse(storage.loadBuddy())?.takeIf { it in _earned.value })
    val buddy: StateFlow<PetType?> = _buddy

    init {
        // Welcome pets are the user's starter friends — unlocked the first time the app opens
        // (no world needs to be finished for them). Grant any that aren't already in the saved set.
        val welcome = PetType.entries.filter { it.welcome }.toSet()
        val missing = welcome - _earned.value
        if (missing.isNotEmpty()) {
            val all = _earned.value + missing
            storage.saveEarned(all.map { it.name }.toSet())
            _earned.value = all
        }
    }

    /** (pictures finished, pictures in the world). A picture counts once it has at least one star. */
    fun progress(world: WorldType): Pair<Int, Int> {
        val inWorld = levels.filter { it.world == world }
        return inWorld.count { starsOf(it.id) >= 1 } to inWorld.size
    }

    fun refresh(): List<PetType> {
        // Welcome pets are never "earned" via world-finish — they're already unlocked on first launch.
        val gained = PetType.entries.filter { pet ->
            !pet.welcome && pet !in _earned.value &&
                progress(pet.world).let { (done, total) -> total > 0 && done >= total }
        }
        if (gained.isNotEmpty()) {
            val all = _earned.value + gained
            storage.saveEarned(all.map { it.name }.toSet())
            _earned.value = all
        }
        return gained
    }

    /** The buddy must be a pet that was earned. Returns false when it was refused. */
    fun setBuddy(pet: PetType?): Boolean {
        if (pet != null && pet !in _earned.value) return false
        storage.saveBuddy(pet?.name)
        _buddy.value = pet
        return true
    }
}
