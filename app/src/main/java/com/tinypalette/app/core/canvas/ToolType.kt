package com.tinypalette.app.core.canvas

/**
 * Available drawing tools for kids in TinyPalette.
 */
enum class ToolType {
    /** Fine precision graphite pencil */
    PENCIL,

    /** Textured tactile waxy crayon */
    CRAYON,

    /** Smooth vector ink pen / marker */
    PEN,

    /** Soft watercolor / gouache paintbrush */
    BRUSH,

    /** Magical rainbow sparkle brush that cycles hues */
    SPARKLE,

    /** Tap-to-fill enclosed region */
    BUCKET_FILL,

    /** Precision eraser that cleans color layer without removing vector lines */
    ERASER
}

/**
 * Canvas background style for custom canvas / doodle pad.
 */
enum class CanvasPaperType {
    WHITE_PAPER,
    GRID_PAPER,
    DOT_GRID,
    BLACKBOARD,
    SKETCH_PAD
}
