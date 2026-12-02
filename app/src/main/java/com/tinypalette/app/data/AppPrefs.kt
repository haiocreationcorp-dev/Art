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

    override fun loadEarned(): Set<String> {
        val stored = prefs.getStringSet("pets_earned", null)
        if (stored != null) return stored.toSet()
        // Demo/Testing mode: default to unlocking all pets
        return com.tinypalette.app.data.pets.PetType.entries.map { it.name }.toSet()
    }
    override fun saveEarned(names: Set<String>) { prefs.edit().putStringSet("pets_earned", names).apply() }
    override fun loadBuddy(): String? = prefs.getString("pet_buddy", null)
    override fun saveBuddy(name: String?) { prefs.edit().putString("pet_buddy", name).apply() }

    fun soundOn(): Boolean = prefs.getBoolean("sound_on", true)
    fun setSoundOn(on: Boolean) { prefs.edit().putBoolean("sound_on", on).apply() }

    fun loadResume(): String? = prefs.getString("resume", null)
    fun saveResume(target: ResumeTarget) { prefs.edit().putString("resume", ResumeCodec.encode(target)).apply() }
}
