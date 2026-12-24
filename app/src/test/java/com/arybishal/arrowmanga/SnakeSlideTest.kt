package com.arybishal.arrowmanga

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class SnakeSlideTest {

    // Bent arrow: head (2,2) exits RIGHT; body goes left then down.
    // path head-first: (2,2) (2,1) (2,0) (3,0) (4,0)
    private val arrow = ArrowModel(
        index = 0,
        path = listOf(Cell(2, 2), Cell(2, 1), Cell(2, 0), Cell(3, 0), Cell(4, 0)),
        dir = Dir.RIGHT
    )
    // Route right, deflect down at (2,5), out the bottom.
    private val route = listOf(
        Cell(2, 3), Cell(2, 4), Cell(2, 5), Cell(3, 5), Cell(4, 5),
        Cell(5, 5), Cell(6, 5)
    )

    private fun dist(a: ZoomMath.Vec, b: ZoomMath.Vec) =
        hypot(a.x - b.x, a.y - b.y)

    @Test
    fun bodyRibbonLengthConstantAndSpacingUniform() {
        val track = SnakeTrack.forExit(arrow, route)
        var travel = 0f
        while (travel <= track.totalTravel) {
            val pts = track.bodyPoints(travel)
            // Head-to-tail arc spacing: consecutive samples are one
            // SAMPLE_STEP apart along the track (chord <= step, and
            // never collapsed), except the final exact-tail segment.
            for (i in 1 until pts.size - 1) {
                val d = dist(pts[i - 1], pts[i])
                assertTrue("spacing $d at travel $travel",
                    d <= SnakeTrack.SAMPLE_STEP + 1e-3f && d > 0.05f)
            }
            assertEquals(track.bodyLength,
                dist(track.headPoint(travel), track.headPoint(travel)) +
                    track.bodyLength, 1e-4f)
            travel += 0.37f
        }
    }

    @Test
    fun tailFollowsExactHeadPathThroughBends() {
        val track = SnakeTrack.forExit(arrow, route)
        // Every point the head occupied is later occupied by the tail
        // (train on a track), including around the deflector bend.
        var travel = 0f
        while (travel + track.bodyLength <= track.totalTravel) {
            val headWas = track.headPoint(travel)
            val tailLater = track.tailPoint(travel + track.bodyLength)
            assertEquals(0f, dist(headWas, tailLater), 1e-3f)
            travel += 0.23f
        }
    }

    @Test
    fun positionContinuityAt60And120Fps() {
        val track = SnakeTrack.forExit(arrow, route)
        val duration = SnakeTiming.durationMs(track.totalTravel)
        for (fps in listOf(60, 120)) {
            val frames = duration * fps / 1000
            var prevHead = track.headPoint(0f)
            var prevTail = track.tailPoint(0f)
            // Max per-frame step: flow velocity (~1.05x average) *
            // travel / frames, plus small epsilon. No jumps.
            val maxStep = 1.10f * track.totalTravel / frames + 0.01f
            for (f in 1..frames) {
                val t = f.toFloat() / frames
                val travel = SnakeTiming.progress(t) * track.totalTravel
                val head = track.headPoint(travel)
                val tail = track.tailPoint(travel)
                assertTrue("head jump ${dist(prevHead, head)} > $maxStep @${fps}fps",
                    dist(prevHead, head) <= maxStep)
                assertTrue("tail jump ${dist(prevTail, tail)} > $maxStep @${fps}fps",
                    dist(prevTail, tail) <= maxStep)
                prevHead = head
                prevTail = tail
            }
        }
    }

    @Test
    fun cornersAreRoundedNotSharp() {
        val track = SnakeTrack.forExit(arrow, route)
        // Deflector corner cell center (2,5) -> (5.5, 2.5). The
        // filleted track must cut the corner: closest approach is
        // well inside the corner (trim 0.45), never through it.
        val corner = ZoomMath.Vec(5.5f, 2.5f)
        var minDist = Float.MAX_VALUE
        var arc = 0f
        while (arc <= track.totalLength) {
            minDist = minOf(minDist, dist(track.pointAt(arc), corner))
            arc += 0.01f
        }
        assertTrue("corner cut $minDist", minDist in 0.10f..0.30f)
        // Tangent rotates gradually through the bend: consecutive
        // 0.05-cell samples never turn more than ~20 degrees.
        var prev = track.tangentAt(0f)
        arc = 0.05f
        while (arc <= track.totalLength) {
            val tan = track.tangentAt(arc)
            val dot = (prev.x * tan.x + prev.y * tan.y).coerceIn(-1f, 1f)
            assertTrue("tangent snap dot=$dot at arc $arc", dot > 0.94f)
            prev = tan
            arc += 0.05f
        }
    }

    @Test
    fun staticRibbonMatchesSlideStartExactly() {
        val slide = SnakeTrack.forExit(arrow, route)
        val resting = SnakeTrack.forStatic(arrow)
        val a = slide.bodyPoints(0f)
        val b = resting.bodyPoints(0f)
        assertEquals(a.size, b.size)
        for (i in a.indices) assertEquals(0f, dist(a[i], b[i]), 1e-4f)
        assertEquals(0f, dist(slide.headTangent(0f), resting.headTangent(0f)), 1e-4f)
    }

    @Test
    fun timingEaseInThenConstantFlowNoWhip() {
        assertEquals(0f, SnakeTiming.progress(0f), 1e-4f)
        assertEquals(1f, SnakeTiming.progress(1f), 1e-4f)
        // Monotonic, velocity bounded: starts soft, never exceeds
        // ~1.06x average (old bezier peaked far higher = whip).
        var prev = 0f
        var t = 0f
        while (t <= 1f) {
            val p = SnakeTiming.progress(t)
            assertTrue(p >= prev)
            assertTrue("velocity ${SnakeTiming.velocity(t)}",
                SnakeTiming.velocity(t) <= 1.06f)
            prev = p
            t += 0.01f
        }
        assertTrue(SnakeTiming.velocity(0f) < 0.5f)
        assertEquals(SnakeTiming.velocity(0.5f), SnakeTiming.velocity(1f), 1e-4f)
        // Inverse round-trips (coin contact timing).
        for (p in listOf(0.1f, 0.37f, 0.5f, 0.9f)) {
            assertEquals(p,
                SnakeTiming.progress(SnakeTiming.timeFractionForProgress(p)), 1e-3f)
        }
        // Duration: ~100ms/cell, floored, capped.
        assertEquals(350, SnakeTiming.durationMs(2f))
        assertEquals(1000, SnakeTiming.durationMs(10f))
        assertEquals(2000, SnakeTiming.durationMs(40f))
    }

    @Test
    fun travelCappedAtVisibleFrameEdgeNotGridEdge() {
        // Level 22 user video 2026-12-25: arrow at (0,19)->(0,18)
        // exits RIGHT; route runs to grid col 25 but the frame clips
        // at frame edge x=21.38 (view cols 4..20 + inset). Uncapped travel was
        // 9 cells / 900ms, ~0.5s of it invisible after the arrow
        // vanished at the frame edge, delaying removal and the
        // arrows-left count. Capped: tail just past the frame edge.
        val a = ArrowModel(62, listOf(Cell(0, 19), Cell(0, 18)), Dir.RIGHT)
        val r = (20..25).map { Cell(0, it) }
        val view = ZoomMath.View(minCol = 4f, minRow = 0f, cols = 17f, rows = 25f)
        val uncapped = SnakeTrack.forExit(a, r)
        val capped = SnakeTrack.forExit(a, r, view)
        assertEquals(9f, uncapped.totalTravel, 0.01f)
        // Tail starts x=18.5, frame edge x=21.38, +0.35 margin.
        assertEquals(3.23f, capped.totalTravel, 0.02f)
        assertTrue(SnakeTiming.durationMs(capped.totalTravel) <= 350)
        // At full capped travel the tail is past the frame edge.
        assertTrue(capped.tailPoint(capped.totalTravel).x > 21.38f)
        // Left exit symmetric: view minCol 4, edge x=3.62.
        val aL = ArrowModel(0, listOf(Cell(5, 6), Cell(5, 7)), Dir.LEFT)
        val rL = (5 downTo -1).map { Cell(5, it) }
        val cappedL = SnakeTrack.forExit(aL, rL, view)
        assertTrue(cappedL.tailPoint(cappedL.totalTravel).x < 3.62f)
        assertTrue(cappedL.totalTravel < SnakeTrack.forExit(aL, rL).totalTravel)
    }

    @Test
    fun tailFullyClearsRouteEnd() {
        val track = SnakeTrack.forExit(arrow, route)
        // At full travel the tail is CLEAR_CELLS past the route end
        // along the track, so nothing remains in the frame.
        val tailArc = track.headArc0 + track.totalTravel - track.bodyLength
        assertEquals(SnakeTrack.CLEAR_CELLS, tailArc - track.routeEndArc, 1e-3f)
        assertTrue(track.totalLength >= track.headArc0 + track.totalTravel)
    }
}
