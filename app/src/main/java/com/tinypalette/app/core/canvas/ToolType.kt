package com.tinypalette.app.core.canvas

/** Drawing tools available to kids. */
enum class ToolType {
    PENCIL,
    CRAYON,
    MARKER,
    BRUSH,
    SPARKLE,
    STAMP,
    BUCKET_FILL,
    ERASER
}

/** Paper styles for the free Doodle Pad. Coloring pictures always use [WHITE_PAPER]. */
enum class CanvasPaperType {
    WHITE_PAPER,
    GRID_PAPER,
    DOT_GRID,
    BLACKBOARD,
    SKETCH_PAD
}

/** Sticker shapes for the stamp tool. */
enum class StampType { STAR, HEART, FLOWER, PAW, SMILE, MOON }
