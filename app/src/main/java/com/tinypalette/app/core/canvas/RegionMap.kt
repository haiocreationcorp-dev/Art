package com.tinypalette.app.core.canvas

/**
 * Pre-computed connected regions of a line-art picture.
 *
 * labels: 0 = outline pixel, > 0 = enclosed picture region, < 0 = background around the picture.
 * Bucket fill is then a single array pass, outlines can never be painted over, and the score only
 * counts pixels that belong to the picture itself.
 */
class RegionMap(
    val width: Int,
    val height: Int,
    val labels: IntArray,
    val insidePixelCount: Int
) {
    /**
     * Region id at a point: > 0 for a picture region, < 0 for the background around the picture
     * (both are fillable), or 0 when the point is on an outline. A tap on an outline snaps to the
     * nearest picture region within [radius] so children don't accidentally recolour the background.
     */
    fun regionAt(x: Int, y: Int, radius: Int = 6): Int {
        if (x !in 0 until width || y !in 0 until height) return 0
        val direct = labels[y * width + x]
        if (direct != 0) return direct
        var best = 0
        var bestDist = Int.MAX_VALUE
        for (dy in -radius..radius) {
            for (dx in -radius..radius) {
                val nx = x + dx
                val ny = y + dy
                if (nx !in 0 until width || ny !in 0 until height) continue
                val l = labels[ny * width + nx]
                if (l > 0) {
                    val d = dx * dx + dy * dy
                    if (d < bestDist) { bestDist = d; best = l }
                }
            }
        }
        return best
    }

    /**
     * Paints every pixel of region [id] (and the outline pixels touching it, so no unpainted halo
     * remains under anti-aliased lines) into [target].
     */
    fun paintRegion(target: IntArray, id: Int, color: Int): Boolean {
        if (id == 0) return false
        var changed = false
        val w = width
        val h = height
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val i = row + x
                val l = labels[i]
                val hit = if (l == id) {
                    true
                } else if (l == 0) {
                    (x > 0 && labels[i - 1] == id) ||
                        (x < w - 1 && labels[i + 1] == id) ||
                        (y > 0 && labels[i - w] == id) ||
                        (y < h - 1 && labels[i + w] == id)
                } else {
                    false
                }
                if (hit) {
                    if (target[i] != color) changed = true
                    target[i] = color
                }
            }
        }
        return changed
    }

    companion object {
        const val BOUNDARY: Byte = 0
        const val INSIDE: Byte = 1
        const val OUTSIDE: Byte = 2

        /**
         * Builds the map from a boundary mask. Every region that touches the image border is the
         * "outside" (negative ids); everything enclosed is a picture region (positive ids).
         */
        fun fromBoundary(boundary: BooleanArray, width: Int, height: Int): RegionMap {
            val kinds = ByteArray(width * height) { if (boundary[it]) BOUNDARY else INSIDE }
            val raw = build(kinds, width, height)
            val labels = raw.labels
            val outside = HashSet<Int>()
            for (x in 0 until width) {
                outside += labels[x]
                outside += labels[(height - 1) * width + x]
            }
            for (y in 0 until height) {
                outside += labels[y * width]
                outside += labels[y * width + width - 1]
            }
            outside.remove(0)
            var inside = 0
            for (i in labels.indices) {
                val l = labels[i]
                if (l > 0) {
                    if (l in outside) labels[i] = -l else inside++
                }
            }
            return RegionMap(width, height, labels, inside)
        }

        /** Labels 4-connected areas of [kinds] (BOUNDARY / INSIDE / OUTSIDE per pixel). */
        fun build(kinds: ByteArray, width: Int, height: Int): RegionMap {
            val labels = IntArray(width * height)
            val stack = IntArray(width * height)
            var nextInside = 1
            var nextOutside = -1
            var insidePixels = 0

            for (start in kinds.indices) {
                val kind = kinds[start]
                if (kind == BOUNDARY || labels[start] != 0) continue
                val id = if (kind == INSIDE) nextInside++ else nextOutside--
                var top = 0
                stack[top++] = start
                labels[start] = id
                while (top > 0) {
                    val i = stack[--top]
                    if (kind == INSIDE) insidePixels++
                    val x = i % width
                    val y = i / width
                    if (x > 0) top = visit(i - 1, kind, id, kinds, labels, stack, top)
                    if (x < width - 1) top = visit(i + 1, kind, id, kinds, labels, stack, top)
                    if (y > 0) top = visit(i - width, kind, id, kinds, labels, stack, top)
                    if (y < height - 1) top = visit(i + width, kind, id, kinds, labels, stack, top)
                }
            }
            return RegionMap(width, height, labels, insidePixels)
        }

        private fun visit(
            n: Int, kind: Byte, id: Int,
            kinds: ByteArray, labels: IntArray, stack: IntArray, top: Int
        ): Int {
            if (kinds[n] == kind && labels[n] == 0) {
                labels[n] = id
                stack[top] = n
                return top + 1
            }
            return top
        }
    }
}
