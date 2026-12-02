package com.tinypalette.app.core.session

/** What survives an app kill or a reboot. Times are wall-clock milliseconds; 0 means "not set". */
data class SessionData(
    val playedMs: Long = 0L,
    val restStartWall: Long = 0L,
    val lastActiveWall: Long = 0L
)

interface SessionStorage {
    fun loadSession(): SessionData
    fun saveSession(data: SessionData)
}

/**
 * Play-time rules (SPEC S-1…S-6).
 *
 * - Play time is added by the caller only while the app is visible, unlocked and not charging.
 * - At [limitMs] a rest of [restMs] starts. It is stored with wall-clock time, so it survives a
 *   kill and a reboot. If the clock is moved backwards the rest restarts from "now" (full length).
 * - When the rest is over nothing is asked: the next session just starts at zero.
 * - Being away for at least [restMs] is a natural break and also resets the counter.
 * - A grown-up can end a rest early ([grownUpOverride]) which starts a fresh session.
 */
class SessionGuard(
    private val storage: SessionStorage,
    val limitMs: Long = DEFAULT_LIMIT_MS,
    val restMs: Long = DEFAULT_REST_MS
) {
    private var data: SessionData = storage.loadSession().let {
        SessionData(it.playedMs.coerceAtLeast(0L), it.restStartWall.coerceAtLeast(0L), it.lastActiveWall.coerceAtLeast(0L))
    }

    val playedMs: Long get() = data.playedMs

    /** Milliseconds of rest still to go, or 0 when the child may play. */
    fun restRemainingMs(now: Long): Long {
        if (data.restStartWall <= 0L) return 0L
        if (now < data.restStartWall) update(data.copy(restStartWall = now)) // clock moved back
        val left = data.restStartWall + restMs - now
        if (left > 0L) return left
        update(SessionData(lastActiveWall = now)) // rest finished: fresh session, no password
        return 0L
    }

    fun isResting(now: Long): Boolean = restRemainingMs(now) > 0L

    /** Call when the app comes to the foreground. */
    fun onAppOpened(now: Long) {
        if (isResting(now)) return
        val away = now - data.lastActiveWall
        val naturalBreak = data.lastActiveWall > 0L && away >= restMs
        update(data.copy(playedMs = if (naturalBreak) 0L else data.playedMs, lastActiveWall = now))
    }

    /** Adds [deltaMs] of play. Returns true when this call started a rest. */
    fun addPlayTime(deltaMs: Long, now: Long): Boolean {
        if (deltaMs <= 0L || isResting(now)) return false
        val played = data.playedMs + deltaMs
        if (played >= limitMs) {
            update(SessionData(playedMs = 0L, restStartWall = now, lastActiveWall = now))
            return true
        }
        update(data.copy(playedMs = played, lastActiveWall = now))
        return false
    }

    /** A grown-up passed the maths gate: end the rest and start a fresh session. */
    fun grownUpOverride(now: Long) {
        update(SessionData(lastActiveWall = now))
    }

    private fun update(next: SessionData) {
        data = next
        storage.saveSession(next)
    }

    companion object {
        const val DEFAULT_LIMIT_MS = 90L * 60_000L
        const val DEFAULT_REST_MS = 30L * 60_000L
    }
}
