package com.tinypalette.app.core.canvas

/**
 * Bounded undo/redo over the canvas pixels. Each step is stored run-length-encoded (RLE): colouring
 * art is mostly flat regions, so a snapshot usually shrinks 20-50x versus a raw copy, which keeps the
 * whole 20-deep history cheap in RAM. If an image would not compress (would be >= a raw copy) it is
 * kept raw instead, so a step never costs more than the plain pixel array did.
 */
class SnapshotHistory(
    private val pixelCount: Int,
    val maxSteps: Int = 8
) {
    // Each entry is an RLE stream [count, value, count, value, ...]; a raw copy has length == pixelCount.
    private val undoStack = ArrayDeque<IntArray>()
    private val redoStack = ArrayDeque<IntArray>()

    val undoDepth: Int get() = undoStack.size
    val redoDepth: Int get() = redoStack.size

    fun canUndo() = undoStack.isNotEmpty()
    fun canRedo() = redoStack.isNotEmpty()

    /** Call BEFORE a change: stores the current pixels and drops the redo branch. */
    fun record(current: IntArray) {
        while (undoStack.size >= maxSteps) undoStack.removeFirst()
        undoStack.addLast(encode(current))
        redoStack.clear()
    }

    /** Discards the newest undo entry (used when an action turned out to change nothing). */
    fun dropLast() {
        if (undoStack.isNotEmpty()) undoStack.removeLast()
    }

    /** Restores the previous state into [current]. */
    fun undo(current: IntArray): Boolean {
        if (undoStack.isEmpty()) return false
        redoStack.addLast(encode(current))
        decode(undoStack.removeLast(), current)
        return true
    }

    /** Re-applies the state that was undone into [current]. */
    fun redo(current: IntArray): Boolean {
        if (redoStack.isEmpty()) return false
        undoStack.addLast(encode(current))
        decode(redoStack.removeLast(), current)
        return true
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    /** Run-length-encode, falling back to a raw copy when RLE would not be smaller. */
    private fun encode(src: IntArray): IntArray {
        var runs = 0
        var i = 0
        while (i < pixelCount) {
            val v = src[i]
            var j = i + 1
            while (j < pixelCount && src[j] == v) j++
            runs++
            i = j
        }
        if (runs * 2 >= pixelCount) return src.copyOf(pixelCount) // no gain: keep raw (length == pixelCount)

        val out = IntArray(runs * 2)
        var k = 0
        i = 0
        while (i < pixelCount) {
            val v = src[i]
            var j = i + 1
            while (j < pixelCount && src[j] == v) j++
            out[k++] = j - i
            out[k++] = v
            i = j
        }
        return out
    }

    private fun decode(enc: IntArray, dst: IntArray) {
        if (enc.size == pixelCount) {           // raw copy
            System.arraycopy(enc, 0, dst, 0, pixelCount)
            return
        }
        var p = 0
        var k = 0
        while (k < enc.size) {
            val count = enc[k]
            val value = enc[k + 1]
            k += 2
            val end = p + count
            while (p < end) dst[p++] = value
        }
    }
}
