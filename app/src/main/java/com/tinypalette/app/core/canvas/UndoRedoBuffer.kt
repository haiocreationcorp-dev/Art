package com.tinypalette.app.core.canvas

import android.graphics.Bitmap

/**
 * Memory-efficient circular Undo/Redo stack for low-RAM tablets (<100MB active heap).
 * Uses bounded history with immediate bitmap recycling to prevent GC pressure.
 */
class UndoRedoBuffer(
    private val maxHistorySteps: Int = 6
) {
    private val undoStack = mutableListOf<Bitmap>()
    private val redoStack = mutableListOf<Bitmap>()

    fun recordState(currentBitmap: Bitmap) {
        if (currentBitmap.isRecycled) return

        val snapshot = currentBitmap.copy(currentBitmap.config ?: Bitmap.Config.ARGB_8888, true)
        
        while (undoStack.size >= maxHistorySteps) {
            val recycled = undoStack.removeAt(0)
            if (!recycled.isRecycled) {
                recycled.recycle()
            }
        }
        
        undoStack.add(snapshot)
        clearRedo()
    }

    fun canUndo(): Boolean = undoStack.isNotEmpty()

    fun canRedo(): Boolean = redoStack.isNotEmpty()

    fun undo(currentBitmap: Bitmap, onRestore: (Bitmap) -> Unit): Boolean {
        if (!canUndo() || currentBitmap.isRecycled) return false

        // Save current into redo stack
        val currentSnapshot = currentBitmap.copy(currentBitmap.config ?: Bitmap.Config.ARGB_8888, true)
        while (redoStack.size >= maxHistorySteps) {
            val recycled = redoStack.removeAt(0)
            if (!recycled.isRecycled) recycled.recycle()
        }
        redoStack.add(currentSnapshot)

        val previousSnapshot = undoStack.removeAt(undoStack.lastIndex)
        onRestore(previousSnapshot)
        if (!previousSnapshot.isRecycled) {
            previousSnapshot.recycle()
        }
        return true
    }

    fun redo(currentBitmap: Bitmap, onRestore: (Bitmap) -> Unit): Boolean {
        if (!canRedo() || currentBitmap.isRecycled) return false

        val nextSnapshot = redoStack.removeAt(redoStack.lastIndex)
        
        // Push current back to undo
        val currentSnapshot = currentBitmap.copy(currentBitmap.config ?: Bitmap.Config.ARGB_8888, true)
        while (undoStack.size >= maxHistorySteps) {
            val recycled = undoStack.removeAt(0)
            if (!recycled.isRecycled) recycled.recycle()
        }
        undoStack.add(currentSnapshot)
        
        onRestore(nextSnapshot)
        if (!nextSnapshot.isRecycled) {
            nextSnapshot.recycle()
        }
        return true
    }

    fun clearRedo() {
        for (bmp in redoStack) {
            if (!bmp.isRecycled) {
                bmp.recycle()
            }
        }
        redoStack.clear()
    }

    fun clearAll() {
        for (bmp in undoStack) {
            if (!bmp.isRecycled) {
                bmp.recycle()
            }
        }
        undoStack.clear()
        clearRedo()
    }
}
