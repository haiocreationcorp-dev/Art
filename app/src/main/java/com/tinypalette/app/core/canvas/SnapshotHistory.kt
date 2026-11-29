package com.tinypalette.app.core.canvas

/**
 * Bounded undo/redo over raw ARGB pixel arrays. Snapshot arrays are pooled, so drawing never
 * allocates after warm-up (low-RAM tablets, no GC hitches).
 */
class SnapshotHistory(
    private val pixelCount: Int,
    val maxSteps: Int = 8
) {
    private val undoStack = ArrayDeque<IntArray>()
    private val redoStack = ArrayDeque<IntArray>()
    private val pool = ArrayDeque<IntArray>()

    val undoDepth: Int get() = undoStack.size
    val redoDepth: Int get() = redoStack.size

    fun canUndo() = undoStack.isNotEmpty()
    fun canRedo() = redoStack.isNotEmpty()

    /** Call BEFORE a change: stores the current pixels and drops the redo branch. */
    fun record(current: IntArray) {
        while (undoStack.size >= maxSteps) pool.addLast(undoStack.removeFirst())
        undoStack.addLast(copyOf(current))
        while (redoStack.isNotEmpty()) pool.addLast(redoStack.removeLast())
    }

    /** Discards the newest undo entry (used when an action turned out to change nothing). */
    fun dropLast() {
        if (undoStack.isNotEmpty()) pool.addLast(undoStack.removeLast())
    }

    /** Restores the previous state into [current]. */
    fun undo(current: IntArray): Boolean {
        if (undoStack.isEmpty()) return false
        redoStack.addLast(copyOf(current))
        val snap = undoStack.removeLast()
        System.arraycopy(snap, 0, current, 0, pixelCount)
        pool.addLast(snap)
        return true
    }

    /** Re-applies the state that was undone into [current]. */
    fun redo(current: IntArray): Boolean {
        if (redoStack.isEmpty()) return false
        undoStack.addLast(copyOf(current))
        val snap = redoStack.removeLast()
        System.arraycopy(snap, 0, current, 0, pixelCount)
        pool.addLast(snap)
        return true
    }

    fun clear() {
        while (undoStack.isNotEmpty()) pool.addLast(undoStack.removeLast())
        while (redoStack.isNotEmpty()) pool.addLast(redoStack.removeLast())
    }

    private fun copyOf(src: IntArray): IntArray {
        val dst = if (pool.isNotEmpty()) pool.removeLast() else IntArray(pixelCount)
        System.arraycopy(src, 0, dst, 0, pixelCount)
        return dst
    }
}
