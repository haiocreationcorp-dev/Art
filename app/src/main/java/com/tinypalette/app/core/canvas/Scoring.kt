package com.tinypalette.app.core.canvas

/** Star rules (SPEC R-4). */
object Scoring {
    const val ONE_STAR = 0.15f
    const val TWO_STARS = 0.50f
    const val THREE_STARS = 0.80f

    /** Share (0..1) of the picture's own pixels that carry paint. */
    fun paintedFraction(colorPixels: IntArray, map: RegionMap): Float {
        if (map.insidePixelCount == 0) return 0f
        var painted = 0
        val labels = map.labels
        for (i in labels.indices) {
            if (labels[i] > 0 && (colorPixels[i] ushr 24) > 0) painted++
        }
        return painted.toFloat() / map.insidePixelCount
    }

    /** 0 = not enough colouring yet, otherwise 1..3. */
    fun starsFor(fraction: Float): Int = when {
        fraction >= THREE_STARS -> 3
        fraction >= TWO_STARS -> 2
        fraction >= ONE_STAR -> 1
        else -> 0
    }
}
