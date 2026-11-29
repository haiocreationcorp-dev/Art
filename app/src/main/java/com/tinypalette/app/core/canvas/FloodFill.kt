package com.tinypalette.app.core.canvas

/**
 * Non-recursive scanline flood fill over an ARGB int array (used by the free Doodle Pad,
 * where there is no pre-computed region map). Never overflows the call stack.
 */
object FloodFill {

    /**
     * Fills the area around ([startX], [startY]) whose pixels are within [tolerance]
     * (sum of per-channel differences incl. alpha) of the start pixel.
     * @return true if any pixel changed.
     */
    fun fill(
        pixels: IntArray,
        width: Int,
        height: Int,
        startX: Int,
        startY: Int,
        color: Int,
        tolerance: Int = 96
    ): Boolean {
        if (startX !in 0 until width || startY !in 0 until height) return false
        val target = pixels[startY * width + startX]
        if (target == color) return false

        val done = BooleanArray(width * height)
        var stack = IntArray(4096)
        var top = 0

        fun push(i: Int) {
            if (top == stack.size) stack = stack.copyOf(stack.size * 2)
            stack[top++] = i
        }

        fun matches(i: Int) = !done[i] && distance(pixels[i], target) <= tolerance

        push(startY * width + startX)
        while (top > 0) {
            val idx = stack[--top]
            if (!matches(idx)) continue
            val y = idx / width
            val rowStart = y * width
            var left = idx - rowStart
            while (left > 0 && matches(rowStart + left - 1)) left--
            var x = left
            var above = false
            var below = false
            while (x < width && matches(rowStart + x)) {
                val i = rowStart + x
                pixels[i] = color
                done[i] = true
                if (y > 0) {
                    val m = matches(i - width)
                    if (m && !above) { push(i - width); above = true } else if (!m) above = false
                }
                if (y < height - 1) {
                    val m = matches(i + width)
                    if (m && !below) { push(i + width); below = true } else if (!m) below = false
                }
                x++
            }
        }
        return true
    }

    internal fun distance(a: Int, b: Int): Int =
        Math.abs((a ushr 24) - (b ushr 24)) +
            Math.abs(((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)) +
            Math.abs(((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)) +
            Math.abs((a and 0xFF) - (b and 0xFF))
}
