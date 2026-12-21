package com.arybishal.arrowmanga

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoomMathTest {
    private val board = 1000f

    @Test fun scaleClamped() {
        assertEquals(1f, ZoomMath.clampScale(0.2f), 0.001f)
        assertEquals(3f, ZoomMath.clampScale(9f), 0.001f)
        assertEquals(2f, ZoomMath.clampScale(2f), 0.001f)
    }

    @Test fun offsetZeroAtNormalZoom() {
        val o = ZoomMath.clampOffset(1f, board, ZoomMath.Vec(400f, -300f))
        assertEquals(0f, o.x, 0.001f)
        assertEquals(0f, o.y, 0.001f)
    }

    @Test fun panClampedToBoardEdges() {
        // scale 2 => max offset = (2-1)*1000/2 = 500
        val o = ZoomMath.clampOffset(2f, board, ZoomMath.Vec(900f, -900f))
        assertEquals(500f, o.x, 0.001f)
        assertEquals(-500f, o.y, 0.001f)
        val inside = ZoomMath.clampOffset(2f, board, ZoomMath.Vec(120f, -80f))
        assertEquals(120f, inside.x, 0.001f)
        assertEquals(-80f, inside.y, 0.001f)
    }

    @Test fun pinchKeepsFocalPointStationary() {
        val centroid = ZoomMath.Vec(700f, 300f)
        val (scale, offset) = ZoomMath.applyTransform(
            1f, ZoomMath.Vec(0f, 0f), board, centroid, ZoomMath.Vec(0f, 0f), 2f
        )
        assertEquals(2f, scale, 0.001f)
        // Board point under centroid before zoom maps back to centroid.
        val back = ZoomMath.screenToBoard(centroid, scale, offset, board)
        assertEquals(700f, back.x, 0.01f)
        assertEquals(300f, back.y, 0.01f)
    }

    @Test fun zoomOutToOneResetsOffset() {
        val (scale, offset) = ZoomMath.applyTransform(
            2f, ZoomMath.Vec(300f, 200f), board,
            ZoomMath.Vec(500f, 500f), ZoomMath.Vec(50f, 50f), 0.1f
        )
        assertEquals(1f, scale, 0.001f)
        assertEquals(0f, offset.x, 0.001f)
        assertEquals(0f, offset.y, 0.001f)
    }

    @Test fun tapInverseAtZoomAndPan() {
        // Board point (250,750) at scale 2, offset (100,-50):
        // screen = 500 + offset + 2*(p-500) = (100, 950)
        val p = ZoomMath.screenToBoard(
            ZoomMath.Vec(100f, 950f), 2f, ZoomMath.Vec(100f, -50f), board
        )
        assertEquals(250f, p.x, 0.01f)
        assertEquals(750f, p.y, 0.01f)
    }

    @Test fun edgeCoinFitsInsideFrame() {
        val grid = 10
        val cell = ZoomMath.cellPx(board, grid)
        val origin = ZoomMath.originPx(board, grid)
        val coinRadius = cell * 0.32f
        // First/last cell centers minus/plus coin radius stay in frame.
        assertTrue(origin + cell * 0.5f - coinRadius > 0f)
        assertTrue(origin + cell * (grid - 0.5f) + coinRadius < board)
    }

    @Test fun cellMappingRoundTrip() {
        val grid = 14
        val cell = ZoomMath.cellPx(board, grid)
        val origin = ZoomMath.originPx(board, grid)
        val center = ZoomMath.Vec(origin + 3.5f * cell, origin + 7.5f * cell)
        val frac = ZoomMath.boardToCell(center, board, grid)
        assertEquals(3.5f, frac.x, 0.01f)
        assertEquals(7.5f, frac.y, 0.01f)
    }
}
