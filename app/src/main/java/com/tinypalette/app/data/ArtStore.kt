package com.tinypalette.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.util.concurrent.Executors

/**
 * Saves every picture's colour layer as a PNG in app-private storage (never shared, never backed
 * up). Writes are serialised on one background thread and use temp-file + rename so a crash
 * can never leave a half-written artwork.
 */
class ArtStore(context: Context) {
    private val dir = File(context.applicationContext.filesDir, "art").apply { mkdirs() }
    private val io = Executors.newSingleThreadExecutor { r -> Thread(r, "art-store").apply { isDaemon = true } }

    /** Set by the open studio; invoked from Activity.onStop so work is never lost. */
    @Volatile
    var flushHook: (() -> Unit)? = null

    fun load(key: String): Bitmap? {
        val f = file(key)
        if (!f.exists()) return null
        return runCatching { BitmapFactory.decodeFile(f.path) }.getOrNull()
    }

    /** Takes ownership of [snapshot] (recycled after writing). */
    fun saveAsync(key: String, snapshot: Bitmap) {
        io.execute {
            try {
                val tmp = File(dir, "$key.tmp")
                tmp.outputStream().use { snapshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
                val dest = file(key)
                if (!tmp.renameTo(dest)) {
                    dest.delete()
                    tmp.renameTo(dest)
                }
            } catch (_: Exception) {
                // Saving is best-effort; the child keeps painting.
            } finally {
                if (!snapshot.isRecycled) snapshot.recycle()
            }
        }
    }

    fun delete(key: String) {
        io.execute { file(key).delete() }
    }

    private fun file(key: String) = File(dir, "$key.png")
}
