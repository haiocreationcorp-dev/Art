package com.tinypalette.app.data

import android.content.Context
import com.tinypalette.app.core.session.SessionData
import com.tinypalette.app.core.session.SessionStorage
import com.tinypalette.app.data.pets.PetStorage

/** Session timer, earned pets, buddy and last screen. On-device only: no cloud, no backup. */
class AppPrefs(context: Context) : SessionStorage, PetStorage {
    private val prefs = context.applicationContext.getSharedPreferences("tinypalette_app", Context.MODE_PRIVATE)

    override fun loadSession() = SessionData(
        playedMs = prefs.getLong("played_ms", 0L),
        restStartWall = prefs.getLong("rest_start", 0L),
        lastActiveWall = prefs.getLong("last_active", 0L)
    )

    override fun saveSession(data: SessionData) {
        prefs.edit()
            .putLong("played_ms", data.playedMs)
            .putLong("rest_start", data.restStartWall)
            .putLong("last_active", data.lastActiveWall)
            .apply()
    }

    override fun loadEarned(): Set<String> =
        prefs.getStringSet("pets_earned", null)?.toSet() ?: emptySet()
    override fun saveEarned(names: Set<String>) { prefs.edit().putStringSet("pets_earned", names).apply() }
    override fun loadBuddy(): String? = prefs.getString("pet_buddy", null)
    override fun saveBuddy(name: String?) { prefs.edit().putString("pet_buddy", name).apply() }

    fun soundOn(): Boolean = prefs.getBoolean("sound_on", true)
    fun setSoundOn(on: Boolean) { prefs.edit().putBoolean("sound_on", on).apply() }

    fun loadResume(): String? = prefs.getString("resume", null)
    fun saveResume(target: ResumeTarget) { prefs.edit().putString("resume", ResumeCodec.encode(target)).apply() }

    /** Up to 4 user-mixed custom colours (ARGB ints), kept newest-last. */
    fun loadCustomColors(): List<Int> =
        prefs.getString("custom_colors", null)
            ?.split(",")?.mapNotNull { it.toIntOrNull() }?.takeLast(4) ?: emptyList()
    fun saveCustomColors(colors: List<Int>) {
        prefs.edit().putString("custom_colors", colors.takeLast(4).joinToString(",")).apply()
    }

    /** Hurdle Hop best score per pet (keyed by [com.tinypalette.app.data.pets.PetType.name]). */
    fun loadBestScore(petName: String): Int = prefs.getInt("hop_best_$petName", 0)
    fun saveBestScore(petName: String, value: Int) { prefs.edit().putInt("hop_best_$petName", value).apply() }
}
