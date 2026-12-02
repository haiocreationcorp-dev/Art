package com.tinypalette.app.data.pets

import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.model.Level
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** One pet per world (SPEC P-1). It is earned by finishing every picture of that world. */
enum class PetType(val petName: String, val world: WorldType) {
    DOG("Biscuit", WorldType.SAFARI),
    BIRD("Tweety", WorldType.SKY),
    BUNNY("Hopper", WorldType.GARDEN),
    FISH("Bubbles", WorldType.CRITTERS),
    CAT("Whiskers", WorldType.CHIBI),
    ALIEN("Zippy", WorldType.COSMIC);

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

    /** (pictures finished, pictures in the world). A picture counts once it has at least one star. */
    fun progress(world: WorldType): Pair<Int, Int> {
        val inWorld = levels.filter { it.world == world }
        return inWorld.count { starsOf(it.id) >= 1 } to inWorld.size
    }

    fun refresh(): List<PetType> {
        val gained = PetType.entries.filter { pet ->
            pet !in _earned.value && progress(pet.world).let { (done, total) -> total > 0 && done == total }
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
