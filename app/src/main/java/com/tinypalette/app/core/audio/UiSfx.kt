package com.tinypalette.app.core.audio

import com.tinypalette.app.R

/**
 * Cute UI sounds played for the interface icons (loaded from res/raw, unlike the synthesised
 * gameplay [Sfx]). Each value points at one bundled clip from the "Cute & Cozy UI" sample pack.
 */
enum class UiSfx(val resId: Int) {
    /** Default press for every kid button that doesn't ask for its own sound. */
    BUTTON(R.raw.ui_button),
    /** Sound switch flipped on / off. */
    TOGGLE_ON(R.raw.ui_toggle_on),
    TOGGLE_OFF(R.raw.ui_toggle_off),
    /** Opening a screen or a world book. */
    OPEN(R.raw.ui_open),
    /** Stepping back out of a screen. */
    CLOSE(R.raw.ui_close),
    /** Exiting / dismissing. */
    CANCEL(R.raw.ui_cancel),
    /** Choosing a picture to colour. */
    CONFIRM(R.raw.ui_confirm),
    /** Tapping a card that is still locked. */
    LOCK(R.raw.ui_lock),
    /** A picture was finished. */
    SUCCESS(R.raw.ui_success),
    /** Picking a colour from the palette. */
    COLOR(R.raw.ui_highlight),
    /** Clearing / deleting the drawing. */
    DELETE(R.raw.ui_delete),
    /** Showing the reference picture (the glowing bulb). */
    HINT(R.raw.ui_hint),
    /** Selecting the pencil tool. */
    PENCIL(R.raw.ui_pencil),
    /** Selecting the brush tool. */
    BRUSH(R.raw.ui_brush),
    /** Selecting the bucket-fill tool. */
    FILL(R.raw.ui_fill),
    /** Selecting the eraser tool (rubbery scrub). */
    ERASER(R.raw.ui_eraser),
    /** Stepping a change backwards. */
    UNDO(R.raw.ui_undo),
    /** Re-applying an undone change. */
    REDO(R.raw.ui_redo),
    /** Real recorded coloring sounds — one per drawing tool. The eraser also uses TOOL_MARKER. */
    TOOL_PENCIL(R.raw.tool_pencil),
    TOOL_CRAYON(R.raw.tool_crayon),
    TOOL_MARKER(R.raw.tool_marker),
    TOOL_BRUSH(R.raw.tool_brush),
    /** Click of the brush-size selector. */
    TOOL_BRUSH_SIZE(R.raw.tool_brush_size),
    /** Picking the Sticker/Stamp tool — a crisp "stick-it" pop with a tiny peel squeak. */
    STICKER_POP(R.raw.ui_sticker_pop),
    /** Toggling Zoom on — a rising magnifier whoosh with a soft latch thump. */
    ZOOM_WHOOSH(R.raw.ui_zoom_whoosh),
    /** Picking a sticker shape from the sticker picker (not the tool icon). */
    STICKER_SELECT(R.raw.ui_sticker_select),
    /** Zoom-in (+) button. */
    ZOOM_IN(R.raw.ui_zoom_in),
    /** Zoom-out (−) button. */
    ZOOM_OUT(R.raw.ui_zoom_out),
}
