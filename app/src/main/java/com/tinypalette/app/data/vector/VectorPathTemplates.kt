package com.tinypalette.app.data.vector

import android.graphics.Path
import android.graphics.RectF

/**
 * Procedural Vector Path Templates for Kids Artworks.
 * Generates crisp scalable vector lines for any canvas aspect ratio with 0 KB image storage.
 */
object VectorPathTemplates {

    fun generatePath(templateId: String, width: Float, height: Float): Path {
        val path = Path()
        val centerX = width / 2f
        val centerY = height / 2f
        val scale = minOf(width, height) / 400f

        when (templateId) {
            "turtle" -> { // Matching Reference Image Turtle
                // Shell Dome
                path.addArc(
                    RectF(centerX - 120 * scale, centerY - 100 * scale, centerX + 120 * scale, centerY + 80 * scale),
                    180f, 180f
                )
                // Shell Base
                path.lineTo(centerX + 120 * scale, centerY + 20 * scale)
                path.quadTo(centerX, centerY + 60 * scale, centerX - 120 * scale, centerY + 20 * scale)
                path.close()

                // Shell Hexagon Segments
                path.moveTo(centerX - 40 * scale, centerY - 80 * scale)
                path.lineTo(centerX + 40 * scale, centerY - 80 * scale)
                path.lineTo(centerX + 70 * scale, centerY - 30 * scale)
                path.lineTo(centerX + 20 * scale, centerY + 20 * scale)
                path.lineTo(centerX - 60 * scale, centerY + 20 * scale)
                path.lineTo(centerX - 80 * scale, centerY - 30 * scale)
                path.close()

                // Turtle Head
                path.addOval(
                    RectF(centerX - 180 * scale, centerY - 50 * scale, centerX - 100 * scale, centerY + 30 * scale),
                    Path.Direction.CW
                )
                // Eye
                path.addCircle(centerX - 150 * scale, centerY - 20 * scale, 10 * scale, Path.Direction.CW)
                // Smile
                path.moveTo(centerX - 170 * scale, centerY + 5 * scale)
                path.quadTo(centerX - 150 * scale, centerY + 20 * scale, centerX - 130 * scale, centerY + 5 * scale)

                // Front Leg
                path.addOval(
                    RectF(centerX - 110 * scale, centerY + 20 * scale, centerX - 60 * scale, centerY + 80 * scale),
                    Path.Direction.CW
                )
                // Back Leg
                path.addOval(
                    RectF(centerX + 50 * scale, centerY + 20 * scale, centerX + 100 * scale, centerY + 80 * scale),
                    Path.Direction.CW
                )
                // Tail
                path.moveTo(centerX + 115 * scale, centerY + 10 * scale)
                path.lineTo(centerX + 145 * scale, centerY + 25 * scale)
                path.lineTo(centerX + 115 * scale, centerY + 35 * scale)
            }

            "sunflower" -> {
                // Center Disc
                path.addCircle(centerX, centerY, 60 * scale, Path.Direction.CW)
                // Petals
                for (angle in 0 until 360 step 30) {
                    val rad = Math.toRadians(angle.toDouble())
                    val px = (centerX + Math.cos(rad) * 95 * scale).toFloat()
                    val py = (centerY + Math.sin(rad) * 95 * scale).toFloat()
                    path.addCircle(px, py, 30 * scale, Path.Direction.CW)
                }
                // Stem
                path.moveTo(centerX - 8 * scale, centerY + 60 * scale)
                path.quadTo(centerX - 15 * scale, centerY + 140 * scale, centerX - 25 * scale, centerY + 180 * scale)
                path.lineTo(centerX + 5 * scale, centerY + 180 * scale)
                path.quadTo(centerX + 15 * scale, centerY + 140 * scale, centerX + 8 * scale, centerY + 60 * scale)

                // Leaf
                path.moveTo(centerX + 5 * scale, centerY + 120 * scale)
                path.quadTo(centerX + 80 * scale, centerY + 90 * scale, centerX + 100 * scale, centerY + 120 * scale)
                path.quadTo(centerX + 70 * scale, centerY + 150 * scale, centerX + 5 * scale, centerY + 140 * scale)
            }

            "butterfly" -> {
                // Body & Head
                path.addOval(
                    RectF(centerX - 10 * scale, centerY - 60 * scale, centerX + 10 * scale, centerY + 60 * scale),
                    Path.Direction.CW
                )
                path.addCircle(centerX, centerY - 75 * scale, 15 * scale, Path.Direction.CW)

                // Left Top Wing
                path.moveTo(centerX - 10 * scale, centerY - 40 * scale)
                path.cubicTo(
                    centerX - 120 * scale, centerY - 140 * scale,
                    centerX - 180 * scale, centerY - 20 * scale,
                    centerX - 10 * scale, centerY
                )

                // Right Top Wing
                path.moveTo(centerX + 10 * scale, centerY - 40 * scale)
                path.cubicTo(
                    centerX + 120 * scale, centerY - 140 * scale,
                    centerX + 180 * scale, centerY - 20 * scale,
                    centerX + 10 * scale, centerY
                )

                // Left Bottom Wing
                path.moveTo(centerX - 10 * scale, centerY)
                path.cubicTo(
                    centerX - 140 * scale, centerY + 20 * scale,
                    centerX - 100 * scale, centerY + 110 * scale,
                    centerX - 10 * scale, centerY + 45 * scale
                )

                // Right Bottom Wing
                path.moveTo(centerX + 10 * scale, centerY)
                path.cubicTo(
                    centerX + 140 * scale, centerY + 20 * scale,
                    centerX + 100 * scale, centerY + 110 * scale,
                    centerX + 10 * scale, centerY + 45 * scale
                )
            }

            "chibi_cat" -> {
                // Cat Head
                path.addCircle(centerX, centerY - 20 * scale, 80 * scale, Path.Direction.CW)
                // Left Ear
                path.moveTo(centerX - 60 * scale, centerY - 80 * scale)
                path.lineTo(centerX - 80 * scale, centerY - 150 * scale)
                path.lineTo(centerX - 20 * scale, centerY - 95 * scale)

                // Right Ear
                path.moveTo(centerX + 60 * scale, centerY - 80 * scale)
                path.lineTo(centerX + 80 * scale, centerY - 150 * scale)
                path.lineTo(centerX + 20 * scale, centerY - 95 * scale)

                // Cute Big Eyes
                path.addCircle(centerX - 35 * scale, centerY - 25 * scale, 16 * scale, Path.Direction.CW)
                path.addCircle(centerX + 35 * scale, centerY - 25 * scale, 16 * scale, Path.Direction.CW)

                // Nose & Mouth
                path.moveTo(centerX, centerY - 5 * scale)
                path.lineTo(centerX - 6 * scale, centerY - 12 * scale)
                path.lineTo(centerX + 6 * scale, centerY - 12 * scale)
                path.close()

                // Whiskers Left
                path.moveTo(centerX - 40 * scale, centerY)
                path.lineTo(centerX - 110 * scale, centerY - 10 * scale)
                path.moveTo(centerX - 40 * scale, centerY + 10 * scale)
                path.lineTo(centerX - 110 * scale, centerY + 15 * scale)

                // Whiskers Right
                path.moveTo(centerX + 40 * scale, centerY)
                path.lineTo(centerX + 110 * scale, centerY - 10 * scale)
                path.moveTo(centerX + 40 * scale, centerY + 10 * scale)
                path.lineTo(centerX + 110 * scale, centerY + 15 * scale)

                // Body
                path.addOval(
                    RectF(centerX - 60 * scale, centerY + 40 * scale, centerX + 60 * scale, centerY + 140 * scale),
                    Path.Direction.CW
                )
            }

            "rocket" -> {
                // Main Rocket Body
                path.moveTo(centerX, centerY - 140 * scale)
                path.cubicTo(
                    centerX + 60 * scale, centerY - 40 * scale,
                    centerX + 60 * scale, centerY + 60 * scale,
                    centerX + 45 * scale, centerY + 90 * scale
                )
                path.lineTo(centerX - 45 * scale, centerY + 90 * scale)
                path.cubicTo(
                    centerX - 60 * scale, centerY + 60 * scale,
                    centerX - 60 * scale, centerY - 40 * scale,
                    centerX, centerY - 140 * scale
                )

                // Porthole Window
                path.addCircle(centerX, centerY - 10 * scale, 28 * scale, Path.Direction.CW)

                // Left Fin
                path.moveTo(centerX - 50 * scale, centerY + 40 * scale)
                path.lineTo(centerX - 100 * scale, centerY + 100 * scale)
                path.lineTo(centerX - 45 * scale, centerY + 85 * scale)

                // Right Fin
                path.moveTo(centerX + 50 * scale, centerY + 40 * scale)
                path.lineTo(centerX + 100 * scale, centerY + 100 * scale)
                path.lineTo(centerX + 45 * scale, centerY + 85 * scale)

                // Flame exhaust
                path.moveTo(centerX - 25 * scale, centerY + 90 * scale)
                path.lineTo(centerX, centerY + 150 * scale)
                path.lineTo(centerX + 25 * scale, centerY + 90 * scale)
            }

            else -> { // Default generic smiley template
                path.addCircle(centerX, centerY, 100 * scale, Path.Direction.CW)
                path.addCircle(centerX - 35 * scale, centerY - 25 * scale, 12 * scale, Path.Direction.CW)
                path.addCircle(centerX + 35 * scale, centerY - 25 * scale, 12 * scale, Path.Direction.CW)
                path.moveTo(centerX - 45 * scale, centerY + 20 * scale)
                path.quadTo(centerX, centerY + 65 * scale, centerX + 45 * scale, centerY + 20 * scale)
            }
        }
        return path
    }
}
