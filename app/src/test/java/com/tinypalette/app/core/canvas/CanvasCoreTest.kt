package com.tinypalette.app.core.canvas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RegionMapTest {
    /** 10x10 image with a closed 6x6 square outline at (2,2)..(7,7). */
    private fun squareMap(): RegionMap {
        val w = 10
        val b = BooleanArray(w * w)
        for (i in 2..7) { b[2 * w + i] = true; b[7 * w + i] = true; b[i * w + 2] = true; b[i * w + 7] = true }
        return RegionMap.fromBoundary(b, w, w)
    }

    @Test fun enclosedAreaIsInsideAndOutsideIsNegative() {
        val m = squareMap()
        assertEquals(16, m.insidePixelCount)
        assertTrue(m.labels[4 * 10 + 4] > 0)
        assertTrue(m.labels[0] < 0)
        assertEquals(0, m.labels[2 * 10 + 2])
    }

    @Test fun paintRegionNeverTouchesOutsideAndCoversHalo() {
        val m = squareMap()
        val px = IntArray(100)
        val id = m.regionAt(4, 4)
        assertTrue(m.paintRegion(px, id, 0xFFFF0000.toInt()))
        assertEquals(0, px[0])
        assertEquals(0xFFFF0000.toInt(), px[4 * 10 + 4])
        assertEquals(0xFFFF0000.toInt(), px[2 * 10 + 4]) // outline pixel touching the region
        assertFalse(m.paintRegion(px, id, 0xFFFF0000.toInt()))
    }

    @Test fun regionAtOutlineSnapsToNearestRegion() {
        val m = squareMap()
        assertTrue(m.regionAt(2, 4) > 0)
        assertEquals(0, m.regionAt(-1, 0))
    }
}

class FloodFillTest {
    @Test fun fillsWholeBlankCanvasWithoutOverflow() {
        val w = 1280; val h = 960
        val px = IntArray(w * h)
        assertTrue(FloodFill.fill(px, w, h, 5, 5, 0xFF00FF00.toInt()))
        assertTrue(px.all { it == 0xFF00FF00.toInt() })
    }

    @Test fun stopsAtBarrier() {
        val w = 6; val h = 4
        val px = IntArray(w * h)
        for (y in 0 until h) px[y * w + 3] = 0xFF000000.toInt()
        FloodFill.fill(px, w, h, 0, 0, 0xFFFF0000.toInt(), tolerance = 10)
        assertEquals(0xFFFF0000.toInt(), px[1])
        assertEquals(0, px[4])
    }

    @Test fun sameColourAndOutOfBoundsDoNothing() {
        val px = IntArray(4) { 7 }
        assertFalse(FloodFill.fill(px, 2, 2, 0, 0, 7))
        assertFalse(FloodFill.fill(px, 2, 2, 5, 5, 1))
    }
}

class SnapshotHistoryTest {
    @Test fun undoRedoRoundTrip() {
        val h = SnapshotHistory(3)
        val cur = intArrayOf(1, 1, 1)
        h.record(cur); cur.fill(2)
        h.record(cur); cur.fill(3)
        assertTrue(h.undo(cur)); assertEquals(2, cur[0])
        assertTrue(h.undo(cur)); assertEquals(1, cur[0])
        assertFalse(h.undo(cur))
        assertTrue(h.redo(cur)); assertEquals(2, cur[0])
        assertTrue(h.redo(cur)); assertEquals(3, cur[0])
        assertFalse(h.canRedo())
    }

    @Test fun depthIsCappedAndNewActionClearsRedo() {
        val h = SnapshotHistory(1, maxSteps = 8)
        val cur = intArrayOf(0)
        repeat(20) { cur[0] = it; h.record(cur) }
        assertEquals(8, h.undoDepth)
        h.undo(cur)
        assertTrue(h.canRedo())
        h.record(cur)
        assertFalse(h.canRedo())
    }
}

class ScoringTest {
    @Test fun starThresholds() {
        assertEquals(0, Scoring.starsFor(0.14f))
        assertEquals(1, Scoring.starsFor(0.15f))
        assertEquals(2, Scoring.starsFor(0.50f))
        assertEquals(3, Scoring.starsFor(0.80f))
    }

    @Test fun scoreCountsOnlyPictureRegions() {
        val w = 10
        val b = BooleanArray(w * w)
        for (i in 2..7) { b[2 * w + i] = true; b[7 * w + i] = true; b[i * w + 2] = true; b[i * w + 7] = true }
        val m = RegionMap.fromBoundary(b, w, w)
        val px = IntArray(w * w) { 0xFF123456.toInt() } // whole canvas painted
        assertEquals(1f, Scoring.paintedFraction(px, m), 0.001f)
        assertEquals(0f, Scoring.paintedFraction(IntArray(w * w), m), 0.001f)
    }
}
