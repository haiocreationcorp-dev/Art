package com.tinypalette.app.core.canvas

import android.graphics.Bitmap
import android.graphics.Color
import java.util.ArrayDeque

/**
 * High-performance, non-recursive Scanline Flood Fill algorithm.
 * Optimized for low-end Android tablet hardware to fill regions in < 16ms without frame drops.
 */
object ScanlineFloodFill {

    private const val COLOR_TOLERANCE = 32 // Tolerance for antialiased outline boundaries

    /**
     * Fills an enclosed area in the bitmap starting from (startX, startY) with replacementColor.
     */
    fun floodFill(
        bitmap: Bitmap,
        startX: Int,
        startY: Int,
        replacementColor: Int,
        boundaryColor: Int = Color.BLACK
    ): Boolean {
        val width = bitmap.width
        val height = bitmap.height

        if (startX !in 0 until width || startY !in 0 until height) {
            return false
        }

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val targetColor = pixels[startY * width + startX]

        // If target color is already replacement color or is the boundary outline, do nothing
        if (targetColor == replacementColor || isSimilar(targetColor, boundaryColor)) {
            return false
        }

        // Fast queue using packed (x, y) coordinates: (y shl 16) or x
        val queue = ArrayDeque<Int>(1024)
        queue.push((startY shl 16) or startX)

        while (queue.isNotEmpty()) {
            val packed = queue.pop()
            val x = packed and 0xFFFF
            val y = packed ushr 16

            if (x !in 0 until width || y !in 0 until height) continue

            var currentX = x
            val rowOffset = y * width

            // Move left to find span start
            while (currentX >= 0 && isMatch(pixels[rowOffset + currentX], targetColor, boundaryColor)) {
                currentX--
            }
            currentX++

            var spanAbove = false
            var spanBelow = false

            // Fill span to the right
            while (currentX < width && isMatch(pixels[rowOffset + currentX], targetColor, boundaryColor)) {
                pixels[rowOffset + currentX] = replacementColor

                // Check row above
                if (y > 0) {
                    val aboveIdx = (y - 1) * width + currentX
                    val matchAbove = isMatch(pixels[aboveIdx], targetColor, boundaryColor)
                    if (!spanAbove && matchAbove) {
                        queue.push(((y - 1) shl 16) or currentX)
                        spanAbove = true
                    } else if (spanAbove && !matchAbove) {
                        spanAbove = false
                    }
                }

                // Check row below
                if (y < height - 1) {
                    val belowIdx = (y + 1) * width + currentX
                    val matchBelow = isMatch(pixels[belowIdx], targetColor, boundaryColor)
                    if (!spanBelow && matchBelow) {
                        queue.push(((y + 1) shl 16) or currentX)
                        spanBelow = true
                    } else if (spanBelow && !matchBelow) {
                        spanBelow = false
                    }
                }

                currentX++
            }
        }

        // Apply modified pixels back to bitmap
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return true
    }

    private fun isMatch(pixel: Int, target: Int, boundary: Int): Boolean {
        if (isSimilar(pixel, boundary)) return false
        return isSimilar(pixel, target)
    }

    private fun isSimilar(c1: Int, c2: Int): Boolean {
        if (c1 == c2) return true
        val rDiff = Math.abs(Color.red(c1) - Color.red(c2))
        val gDiff = Math.abs(Color.green(c1) - Color.green(c2))
        val bDiff = Math.abs(Color.blue(c1) - Color.blue(c2))
        return (rDiff + gDiff + bDiff) <= COLOR_TOLERANCE
    }
}
