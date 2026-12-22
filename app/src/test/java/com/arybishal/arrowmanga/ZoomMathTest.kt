package com.arybishal.arrowmanga

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoomMathTest {
    private val w = 1000f
    private val h = 800f

    @Test fun scaleClamped() {
        assertEquals(1f, ZoomMath.clampScale(0.2f), 0.001f)
        assertEquals(3f, ZoomMath.clampScale(9f), 0.001f)
        assertEquals(2f, ZoomMath.clampScale(2f), 0.001f)
    }

    @Test fun pinchOutNearOneSnapsToExactlyOne() {
        // v0.3.4 bug: pinch-out stopped at ~1.03x, board stayed slightly
        // zoomed and the Reset zoom button never disappeared.
        assertEquals(1f, ZoomMath.settledScale(1.03f), 0.001f)
        assertEquals(1f, ZoomMath.settledScale(1.079f), 0.001f)
        assertEquals(1.2f, ZoomMath.settledScale(1.2f), 0.001f)
        assertFalse(ZoomMath.isZoomed(1.03f))
        assertFalse(ZoomMath.isZoomed(1f))
        assertTrue(ZoomMath.isZoomed(1.2f))
    }

    @Test fun offsetZeroAtNormalZoom() {
        val o = ZoomMath.clampOffset(1f, w, h, ZoomMath.Vec(400f, -300f))
        assertEquals(0f, o.x, 0.001f)
        assertEquals(0f, o.y, 0.001f)
    }

    @Test fun panClampedToBoardEdges() {
        // scale 2 => max offset x = (2-1)*1000/2 = 500, y = 400
        val o = ZoomMath.clampOffset(2f, w, h, ZoomMath.Vec(900f, -900f))
        assertEquals(500f, o.x, 0.001f)
        assertEquals(-400f, o.y, 0.001f)
        val inside = ZoomMath.clampOffset(2f, w, h, ZoomMath.Vec(120f, -80f))
        assertEquals(120f, inside.x, 0.001f)
        assertEquals(-80f, inside.y, 0.001f)
    }

    @Test fun pinchKeepsFocalPointStationary() {
        val centroid = ZoomMath.Vec(700f, 300f)
        val (scale, offset) = ZoomMath.applyTransform(
            1f, ZoomMath.Vec(0f, 0f), w, h, centroid, ZoomMath.Vec(0f, 0f), 2f
        )
        assertEquals(2f, scale, 0.001f)
        val back = ZoomMath.screenToBoard(centroid, scale, offset, w, h)
        assertEquals(700f, back.x, 0.01f)
        assertEquals(300f, back.y, 0.01f)
    }

    @Test fun zoomOutToOneResetsOffset() {
        val (scale, offset) = ZoomMath.applyTransform(
            2f, ZoomMath.Vec(300f, 200f), w, h,
            ZoomMath.Vec(500f, 400f), ZoomMath.Vec(50f, 50f), 0.1f
        )
        assertEquals(1f, scale, 0.001f)
        assertEquals(0f, offset.x, 0.001f)
        assertEquals(0f, offset.y, 0.001f)
    }

    @Test fun tapInverseAtZoomAndPan() {
        // Board point (250,600) at scale 2, offset (100,-50):
        // screen = center + offset + 2*(p-center) = (100, 750)
        val p = ZoomMath.screenToBoard(
            ZoomMath.Vec(100f, 750f), 2f, ZoomMath.Vec(100f, -50f), w, h
        )
        assertEquals(250f, p.x, 0.01f)
        assertEquals(600f, p.y, 0.01f)
    }

    @Test fun viewFramesContentNotWholeGrid() {
        // Level 17 God: grid 28, content cols 3..24, rows 2..24.
        val view = ZoomMath.viewFor(3, 24, 2, 24, gridSize = 28)
        assertEquals(22f, view.cols, 0.001f)
        assertEquals(23f, view.rows, 0.001f)
        // Cells are bigger than whole-grid framing would give.
        val cell = ZoomMath.cellPx(w, w / view.aspect, view)
        assertTrue(cell > w / (28f + 2f * ZoomMath.INSET_CELLS))
        // Edge content centers (plus coin radius) stay inside frame.
        val originX = ZoomMath.originXPx(w, w / view.aspect, view)
        val originY = ZoomMath.originYPx(w, w / view.aspect, view)
        val coinR = cell * 0.32f
        assertTrue(originX + 3.5f * cell - coinR > 0f)
        assertTrue(originX + 24.5f * cell + coinR < w)
        val frameH = w / view.aspect
        assertTrue(originY + 2.5f * cell - coinR > 0f)
        assertTrue(originY + 24.5f * cell + coinR < frameH)
    }

    @Test fun smallBoardViewDoesNotBalloon() {
        // Tutorial: grid 10, tiny content — view stays the whole grid.
        val view = ZoomMath.viewFor(4, 5, 4, 8, gridSize = 10)
        assertEquals(10f, view.cols, 0.001f)
        assertEquals(10f, view.rows, 0.001f)
        // Small content on a big grid: at least MIN_VIEW_SPAN cells.
        val view2 = ZoomMath.viewFor(10, 13, 10, 12, gridSize = 27)
        assertEquals(ZoomMath.MIN_VIEW_SPAN, view2.cols, 0.001f)
        assertEquals(ZoomMath.MIN_VIEW_SPAN, view2.rows, 0.001f)
    }

    @Test fun cellMappingRoundTrip() {
        val view = ZoomMath.viewFor(3, 24, 2, 24, gridSize = 28)
        val cell = ZoomMath.cellPx(w, h, view)
        val point = ZoomMath.Vec(
            ZoomMath.originXPx(w, h, view) + 7.5f * cell,
            ZoomMath.originYPx(w, h, view) + 11.5f * cell
        )
        val frac = ZoomMath.boardToCell(point, w, h, view)
        assertEquals(7.5f, frac.x, 0.01f)
        assertEquals(11.5f, frac.y, 0.01f)
    }

    @Test fun hitTestDistanceToDrawnSegment() {
        // Horizontal arrow segment from (1.5,2.5) to (4.5,2.5).
        val a = ZoomMath.Vec(1.5f, 2.5f)
        val b = ZoomMath.Vec(4.5f, 2.5f)
        // Tap midway along the shaft, offset 0.2 cells: near.
        assertEquals(
            0.2f,
            ZoomMath.distanceToSegment(ZoomMath.Vec(3f, 2.7f), a, b), 0.001f
        )
        // Tap beyond the head clamps to the endpoint.
        assertEquals(
            1f,
            ZoomMath.distanceToSegment(ZoomMath.Vec(5.5f, 2.5f), a, b), 0.001f
        )
        // Degenerate segment = point distance.
        assertEquals(
            0.5f,
            ZoomMath.distanceToSegment(ZoomMath.Vec(2f, 2.5f), a, a), 0.001f
        )
    }
    @Test fun cellSizeUsesSmallerFitWhenAspectsDisagree() {
        // v0.3.5 overflow: width-only sizing in a short frame pushed
        // rows past the frame bottom. Cell must fit BOTH axes and
        // the view must be centered, never spilling.
        val view = ZoomMath.viewFor(3, 17, 0, 21, gridSize = 22) // Level 16
        for ((fw, fh) in listOf(1000f to 600f, 600f to 1400f, 1080f to 1700f)) {
            val cell = ZoomMath.cellPx(fw, fh, view)
            assertTrue(view.totalCols * cell <= fw + 0.01f)
            assertTrue(view.totalRows * cell <= fh + 0.01f)
            val ox = ZoomMath.originXPx(fw, fh, view)
            val oy = ZoomMath.originYPx(fw, fh, view)
            // Content extremes incl. coin radius stay inside frame.
            val r = cell * 0.34f
            assertTrue(ox + 3.5f * cell - r >= -0.01f)
            assertTrue(ox + 17.5f * cell + r <= fw + 0.01f)
            assertTrue(oy + 0.5f * cell - r >= -0.01f)
            assertTrue(oy + 21.5f * cell + r <= fh + 0.01f)
        }
    }

    @Test fun frameSizeNeverExceedsAvailableBox() {
        val view = ZoomMath.viewFor(4, 20, 0, 24, gridSize = 25) // Level 25
        for ((aw, ah) in listOf(1080f to 2400f, 720f to 1100f, 1000f to 700f)) {
            val f = ZoomMath.frameSize(aw, ah, view)
            assertTrue(f.x <= aw + 0.01f)
            assertTrue(f.y <= ah + 0.01f)
            assertEquals(view.aspect, f.x / f.y, 0.001f)
        }
    }

    @Test fun all500LevelsFitInsideFrameAtStart() {
        val stream = javaClass.classLoader!!.getResourceAsStream("levels.bin")
            ?: error("levels.bin missing from test resources")
        val levels = LevelDecoder(stream.use { it.readBytes() }).decodeAll()
        assertEquals(500, levels.size)
        // Board-area boxes for typical phones (1080x2400, smaller).
        val boxes = listOf(1010f to 1650f, 680f to 1050f, 1010f to 2300f)
        for (level in levels) {
            val cells = level.mask + level.arrows.flatMap { it.path } +
                level.orphanDots.map { it.cell }
            val view = if (cells.isEmpty() || level.mask.isEmpty())
                ZoomMath.viewFor(0, level.gridSize - 1, 0, level.gridSize - 1, level.gridSize)
            else ZoomMath.viewFor(
                cells.minOf { it.col }, cells.maxOf { it.col },
                cells.minOf { it.row }, cells.maxOf { it.row }, level.gridSize
            )
            val minC = cells.minOf { it.col }; val maxC = cells.maxOf { it.col }
            val minR = cells.minOf { it.row }; val maxR = cells.maxOf { it.row }
            for ((aw, ah) in boxes) {
                val f = ZoomMath.frameSize(aw, ah, view)
                val cell = ZoomMath.cellPx(f.x, f.y, view)
                val ox = ZoomMath.originXPx(f.x, f.y, view)
                val oy = ZoomMath.originYPx(f.x, f.y, view)
                val r = cell * 0.34f // coin radius / arrowhead reach
                val tag = "level ${level.number} box ${aw}x$ah"
                assertTrue("$tag left", ox + (minC + 0.5f) * cell - r >= -0.5f)
                assertTrue("$tag right", ox + (maxC + 0.5f) * cell + r <= f.x + 0.5f)
                assertTrue("$tag top", oy + (minR + 0.5f) * cell - r >= -0.5f)
                assertTrue("$tag bottom", oy + (maxR + 0.5f) * cell + r <= f.y + 0.5f)
            }
        }
    }
}
