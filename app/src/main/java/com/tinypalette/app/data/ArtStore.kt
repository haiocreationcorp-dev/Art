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

    /**
     * Loads a saved colour layer downsampled for a small on-screen preview (book pages). Returns
     * null when the picture was never painted. Cheap enough to call per visible card.
     */
    fun loadThumb(key: String, maxDim: Int = 420): Bitmap? {
        val f = file(key)
        if (!f.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeFile(f.path, bounds) }
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return null
        var sample = 1
        while (longest / (sample * 2) >= maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = runCatching { BitmapFactory.decodeFile(f.path, opts) }.getOrNull() ?: return null
        // A picture that was opened but never actually coloured is saved as a fully-transparent
        // layer. Treat that as "not painted" so the card falls back to the finished reference image
        // instead of showing bare line art.
        if (isFullyTransparent(bmp)) { bmp.recycle(); return null }
        return bmp
    }

    /** True when every pixel is transparent. Scans row-by-row and bails on the first opaque pixel. */
    private fun isFullyTransparent(bmp: Bitmap): Boolean {
        val w = bmp.width
        val h = bmp.height
        if (w <= 0 || h <= 0) return true
        val row = IntArray(w)
        for (y in 0 until h) {
            bmp.getPixels(row, 0, w, 0, y, w, 1)
            for (px in row) if (px ushr 24 != 0) return false
        }
        return true
    }

    /** True when a saved painting exists for [key] (no decode). */
    fun exists(key: String): Boolean = file(key).exists()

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
