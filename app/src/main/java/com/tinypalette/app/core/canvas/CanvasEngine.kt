package com.tinypalette.app.core.canvas

import android.graphics.*
import com.tinypalette.app.core.theme.ColorPalettes
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

/**
 * High-performance Dual-Layer Canvas Engine with multi-brush simulation & custom paper styles.
 * - Layer 1 (Bottom): User Color Bitmap where fills and strokes are painted.
 * - Layer 2 (Top): Vector Line Art Path rendered on top so kids cannot color over outlines.
 */
class CanvasEngine(
    val width: Int,
    val height: Int,
    var paperType: CanvasPaperType = CanvasPaperType.WHITE_PAPER
) {
    var colorBitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        private set
    private var drawCanvas: Canvas = Canvas(colorBitmap)

    private val lineArtPath: Path = Path()
    private val lineArtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val eraserPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }

    private val undoRedoBuffer = UndoRedoBuffer(maxHistorySteps = 6)

    // Current Active Stroke Path
    private val currentStrokePath = Path()
    private var lastX: Float = 0f
    private var lastY: Float = 0f
    private var sparkleHueIndex: Int = 0

    init {
        clearColorLayer()
    }

    fun setVectorLineArt(path: Path) {
        lineArtPath.reset()
        lineArtPath.set(path)
        clearColorLayer()
        undoRedoBuffer.recordState(colorBitmap)
    }

    fun setPaperStyle(style: CanvasPaperType) {
        paperType = style
        clearColorLayer()
    }

    fun clearColorLayer() {
        when (paperType) {
            CanvasPaperType.WHITE_PAPER -> {
                colorBitmap.eraseColor(Color.WHITE)
            }
            CanvasPaperType.BLACKBOARD -> {
                colorBitmap.eraseColor(Color.rgb(38, 50, 56)) // Slate chalkboard
            }
            CanvasPaperType.SKETCH_PAD -> {
                colorBitmap.eraseColor(Color.rgb(255, 248, 225)) // Warm pastel cream
            }
            CanvasPaperType.GRID_PAPER -> {
                colorBitmap.eraseColor(Color.WHITE)
                drawGridPattern()
            }
            CanvasPaperType.DOT_GRID -> {
                colorBitmap.eraseColor(Color.WHITE)
                drawDotGridPattern()
            }
        }

        if (!lineArtPath.isEmpty) {
            drawCanvas.drawPath(lineArtPath, lineArtPaint)
        }
    }

    private fun drawGridPattern() {
        val gridPaint = Paint().apply {
            color = Color.rgb(224, 242, 254)
            strokeWidth = 1.5f
            style = Paint.Style.STROKE
        }
        val gridSize = 32f
        var x = 0f
        while (x < width) {
            drawCanvas.drawLine(x, 0f, x, height.toFloat(), gridPaint)
            x += gridSize
        }
        var y = 0f
        while (y < height) {
            drawCanvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
            y += gridSize
        }
    }

    private fun drawDotGridPattern() {
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(176, 190, 197)
            style = Paint.Style.FILL
        }
        val step = 32f
        var x = step
        while (x < width) {
            var y = step
            while (y < height) {
                drawCanvas.drawCircle(x, y, 2.5f, dotPaint)
                y += step
            }
            x += step
        }
    }

    fun onTouchDown(x: Float, y: Float, tool: ToolType, color: Int, brushSize: Float) {
        if (tool == ToolType.BUCKET_FILL) {
            undoRedoBuffer.recordState(colorBitmap)
            ScanlineFloodFill.floodFill(
                bitmap = colorBitmap,
                startX = x.toInt().coerceIn(0, width - 1),
                startY = y.toInt().coerceIn(0, height - 1),
                replacementColor = color,
                boundaryColor = Color.BLACK
            )
            if (!lineArtPath.isEmpty) {
                drawCanvas.drawPath(lineArtPath, lineArtPaint)
            }
            return
        }

        undoRedoBuffer.recordState(colorBitmap)
        currentStrokePath.reset()
        currentStrokePath.moveTo(x, y)
        lastX = x
        lastY = y
    }

    fun onTouchMove(x: Float, y: Float, tool: ToolType, color: Int, brushSize: Float) {
        if (tool == ToolType.BUCKET_FILL) return

        val midX = (lastX + x) / 2
        val midY = (lastY + y) / 2
        currentStrokePath.quadTo(lastX, lastY, midX, midY)

        when (tool) {
            ToolType.PENCIL -> {
                strokePaint.xfermode = null
                strokePaint.color = color
                strokePaint.strokeWidth = maxOf(2f, brushSize * 0.45f)
                strokePaint.alpha = 230
                drawCanvas.drawPath(currentStrokePath, strokePaint)
            }
            ToolType.PEN -> {
                strokePaint.xfermode = null
                strokePaint.color = color
                strokePaint.strokeWidth = brushSize * 0.85f
                strokePaint.alpha = 255
                drawCanvas.drawPath(currentStrokePath, strokePaint)
            }
            ToolType.CRAYON -> {
                strokePaint.xfermode = null
                strokePaint.color = color
                strokePaint.alpha = 210
                strokePaint.strokeWidth = brushSize + Random.nextInt(-3, 4)
                drawCanvas.drawPath(currentStrokePath, strokePaint)
            }
            ToolType.BRUSH -> {
                strokePaint.xfermode = null
                strokePaint.color = color
                strokePaint.alpha = 240
                strokePaint.strokeWidth = brushSize * 1.2f
                drawCanvas.drawPath(currentStrokePath, strokePaint)
            }
            ToolType.SPARKLE -> {
                strokePaint.xfermode = null
                val rainbowColor = ColorPalettes.RainbowColors[sparkleHueIndex % ColorPalettes.RainbowColors.size]
                sparkleHueIndex++
                strokePaint.color = (rainbowColor.value.toLong() and 0xFFFFFFFFL).toInt()
                strokePaint.alpha = 255
                strokePaint.strokeWidth = brushSize
                drawCanvas.drawPath(currentStrokePath, strokePaint)
            }
            ToolType.ERASER -> {
                eraserPaint.strokeWidth = brushSize * 1.6f
                drawCanvas.drawPath(currentStrokePath, eraserPaint)
            }
            ToolType.BUCKET_FILL -> {}
        }

        currentStrokePath.reset()
        currentStrokePath.moveTo(midX, midY)
        lastX = x
        lastY = y
    }

    fun onTouchUp(x: Float, y: Float, tool: ToolType, color: Int, brushSize: Float) {
        if (tool != ToolType.BUCKET_FILL) {
            currentStrokePath.lineTo(x, y)
            when (tool) {
                ToolType.ERASER -> drawCanvas.drawPath(currentStrokePath, eraserPaint)
                else -> drawCanvas.drawPath(currentStrokePath, strokePaint)
            }
            currentStrokePath.reset()
        }

        // Keep vector line art clean on top
        if (!lineArtPath.isEmpty) {
            drawCanvas.drawPath(lineArtPath, lineArtPaint)
        }
    }

    fun undo(): Boolean {
        return undoRedoBuffer.undo(colorBitmap) { restored ->
            val tempCanvas = Canvas(colorBitmap)
            tempCanvas.drawBitmap(restored, 0f, 0f, null)
            if (!lineArtPath.isEmpty) {
                drawCanvas.drawPath(lineArtPath, lineArtPaint)
            }
        }
    }

    fun redo(): Boolean {
        return undoRedoBuffer.redo(colorBitmap) { restored ->
            val tempCanvas = Canvas(colorBitmap)
            tempCanvas.drawBitmap(restored, 0f, 0f, null)
            if (!lineArtPath.isEmpty) {
                drawCanvas.drawPath(lineArtPath, lineArtPaint)
            }
        }
    }

    fun canUndo(): Boolean = undoRedoBuffer.canUndo()
    fun canRedo(): Boolean = undoRedoBuffer.canRedo()

    fun calculateColoredPercentage(): Float {
        val pixels = IntArray(width * height)
        colorBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        var coloredPixels = 0
        var totalCanvasPixels = 0

        for (p in pixels) {
            totalCanvasPixels++
            if (p != Color.WHITE && p != Color.BLACK && Color.alpha(p) > 50) {
                coloredPixels++
            }
        }

        return if (totalCanvasPixels > 0) coloredPixels.toFloat() / totalCanvasPixels.toFloat() else 0f
    }

    fun saveToWebP(outputFile: File): Boolean {
        return try {
            FileOutputStream(outputFile).use { out ->
                colorBitmap.compress(Bitmap.CompressFormat.WEBP, 85, out)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun release() {
        undoRedoBuffer.clearAll()
        if (!colorBitmap.isRecycled) {
            colorBitmap.recycle()
        }
    }
}
