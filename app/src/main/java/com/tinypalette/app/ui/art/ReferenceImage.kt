package com.tinypalette.app.ui.art

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * The finished, fully-coloured picture bundled with the app (assets/refs/<key>.webp) — this is what
 * the reference "hint" shows so a child can see what the picture is meant to look like once coloured.
 *
 * Falls back to [ArtThumbnail] (palette-tinted / line-art vector) while the image loads and whenever a
 * finished image is not bundled for that [artKey], so levels without a stored reference still work.
 */
object RefImageStore {
    // Full-size bitmaps for the enlarged hint view (one at a time), kept for the process so the bulb
    // doesn't re-decode on every open.
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    // Small, downsampled previews for the gallery/shelf cards. Bounded (LRU) so scrolling through
    // every world can't pile up full-size bitmaps and blow the heap.
    private const val THUMB_CACHE_MAX = 32
    private val thumbCache = object : LinkedHashMap<String, ImageBitmap>(THUMB_CACHE_MAX + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>): Boolean =
            size > THUMB_CACHE_MAX
    }

    /** Returns the finished reference, or null if none is bundled for [artKey]. */
    fun load(context: Context, artKey: String): ImageBitmap? {
        cache[artKey]?.let { return it }
        val bmp = runCatching {
            context.applicationContext.assets.open("refs/$artKey.webp").use {
                BitmapFactory.decodeStream(it)
            }
        }.getOrNull() ?: return null
        return bmp.asImageBitmap().also { cache[artKey] = it }
    }

    /**
     * A downsampled preview of the finished reference for a small card, or null if none is bundled.
     * Decoded at ~[maxDim] px on the longest edge (so 144 pictures stay cheap) and LRU-cached.
     */
    fun loadThumb(context: Context, artKey: String, maxDim: Int = 420): ImageBitmap? {
        synchronized(thumbCache) { thumbCache[artKey]?.let { return it } }
        val assets = context.applicationContext.assets
        val path = "refs/$artKey.webp"
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) } }
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return null
        var sample = 1
        while (longest / (sample * 2) >= maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = runCatching {
            assets.open(path).use { BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull() ?: return null
        val img = bmp.asImageBitmap()
        synchronized(thumbCache) { thumbCache[artKey] = img }
        return img
    }

    fun has(context: Context, artKey: String): Boolean = load(context, artKey) != null
}

/**
 * Shows the bundled finished reference image for [artKey]. Falls back to the vector [ArtThumbnail]
 * (tinted with [palette]) while loading or when no finished image exists for the picture.
 */
@Composable
fun ReferenceImage(
    artKey: String,
    templateId: String,
    palette: List<Int>?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    val context = LocalContext.current
    var image by remember(artKey) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(artKey) {
        image = withContext(Dispatchers.IO) { RefImageStore.load(context, artKey) }
    }
    val bmp = image
    if (bmp == null) {
        ArtThumbnail(templateId, modifier, palette)
    } else {
        Image(bmp, contentDescription = null, modifier = modifier, contentScale = contentScale)
    }
}

/**
 * Pure cover image for book-shelf thumbnails: just the finished reference WebP for [artKey], with
 * no vector / line-art rendering. While the image loads (or when no reference is bundled) the
 * composable renders a blank transparent area so the book card's own background shows through.
 */
@Composable
fun CoverReference(
    artKey: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    var image by remember(artKey) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(artKey) {
        image = withContext(Dispatchers.IO) { RefImageStore.loadThumb(context, artKey) }
    }
    image?.let { Image(it, contentDescription = null, modifier = modifier, contentScale = contentScale) }
}
