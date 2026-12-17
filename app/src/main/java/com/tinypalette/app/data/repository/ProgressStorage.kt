package com.tinypalette.app.data.repository

import android.content.Context

/** Tiny persistence boundary so the progression rules can be unit-tested on the JVM. */
interface ProgressStorage {
    /** Stars keyed by each level's stable, category-scoped [com.tinypalette.app.data.model.Level.key]. */
    fun loadStars(): Map<String, Int>
    fun saveStars(key: String, stars: Int)
    fun loadPaper(): Int
    fun savePaper(index: Int)
}

/** On-device storage only (no cloud, no backup). */
class PrefsProgressStorage(context: Context) : ProgressStorage {
    private val prefs = context.applicationContext.getSharedPreferences("tinypalette_progress", Context.MODE_PRIVATE)

    override fun loadStars(): Map<String, Int> =
        prefs.all.entries
            .filter { it.key.startsWith(STAR_PREFIX) && it.value is Int }
            .associate { it.key.removePrefix(STAR_PREFIX) to (it.value as Int).coerceIn(0, 3) }

    override fun saveStars(key: String, stars: Int) {
        prefs.edit().putInt(STAR_PREFIX + key, stars).apply()
    }

    override fun loadPaper(): Int = prefs.getInt("doodle_paper", 0)

    override fun savePaper(index: Int) {
        prefs.edit().putInt("doodle_paper", index).apply()
    }

    private companion object {
        const val STAR_PREFIX = "stars_"
    }
}
