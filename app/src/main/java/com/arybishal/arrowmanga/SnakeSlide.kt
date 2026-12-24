package com.arybishal.arrowmanga

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * True snake slide (v0.3.7, user: "arrow smoothly bagera salalala
 * sarp jastae gari janu parne, gako xaian").
 *
 * Why the v0.3.3 attempt still felt wrong on the phone:
 *  1. Easing CubicBezier(0.45,0,0.80,0.45) accelerates hard — most of
 *     the travel happens in the last fraction, so the arrow crawls,
 *     then whips out. No constant "flowing" speed.
 *  2. Arc mapping used raw cell counts ((cells+2)*cellPx) over a
 *     corner-filleted spine whose true arc length is SHORTER at every
 *     bend, so the head sped up / jumped through bends instead of
 *     flowing at one speed.
 *  3. The whole filleted spine + cumulative-length table was rebuilt
 *     inside the Canvas draw on every frame (allocations on dense
 *     67-arrow boards), risking dropped frames.
 *
 * This track is precomputed ONCE per slide (cell coordinates, so it
 * is resolution/zoom independent): the spine (tail -> head -> exit
 * route -> straight extension past the frame) with large rounded
 * corners (quadratic-bezier fillets, trim 0.45 cell) sampled into a
 * dense polyline with a true cumulative arc-length table. The arrow
 * body is a fixed-arc-length ribbon: head and tail both advance by
 * the same arc distance, every body point follows the exact path the
 * head took — train on a track, salalala.
 */
class SnakeTrack private constructor(
    private val points: List<ZoomMath.Vec>,
    private val cum: FloatArray,
    /** Arc position of the arrowhead at travel 0. */
    val headArc0: Float,
    /** Fixed ribbon length (arc distance tail -> head). */
    val bodyLength: Float,
    /** Arc position where the exit route ends (first cell outside). */
    val routeEndArc: Float,
    private val vertexArc: FloatArray,
    /** Cap on travel: tail past the visible frame edge (v0.3.8). */
    private val travelCap: Float = Float.POSITIVE_INFINITY
) {
    val totalLength: Float get() = cum.last()

    /**
     * Arc distance the whole arrow travels until the tail is clear.
     * Capped at the visible frame edge when a view is given: the exit
     * route runs to the GRID edge, but the frame clips at the content
     * view (e.g. Level 22 view cols 4..20 of a 25 grid), so uncapped
     * travel kept the arrow sliding invisibly for ~0.5s after it had
     * vanished, delaying removal / arrows-left / win (user video
     * 2026-12-25).
     */
    val totalTravel: Float get() = min(routeEndArc + CLEAR_CELLS, travelCap)

    /**
     * Travel at which the tail passes the frame edge of [view] in the
     * final exit direction (+ small margin), or POSITIVE_INFINITY when
     * the track never crosses that edge.
     */
    fun travelUntilTailPast(view: ZoomMath.View): Float {
        val dir = tangentAt(routeEndArc)
        val edge = when {
            dir.x > 0.5f -> view.minCol + view.cols + ZoomMath.INSET_CELLS
            dir.x < -0.5f -> view.minCol - ZoomMath.INSET_CELLS
            dir.y > 0.5f -> view.minRow + view.rows + ZoomMath.INSET_CELLS
            else -> view.minRow - ZoomMath.INSET_CELLS
        }
        fun coord(p: ZoomMath.Vec) = if (kotlin.math.abs(dir.x) > 0.5f) p.x else p.y
        val sign = if (kotlin.math.abs(dir.x) > 0.5f) dir.x else dir.y
        var edgeArc = Float.POSITIVE_INFINITY
        for (i in 1 until points.size) {
            if (cum[i] < headArc0) continue
            val a = (coord(points[i - 1]) - edge) * sign
            val b = (coord(points[i]) - edge) * sign
            if (a < 0f && b >= 0f) {
                val f = if (b - a > 1e-6f) -a / (b - a) else 0f
                edgeArc = cum[i - 1] + f * (cum[i] - cum[i - 1])
                break
            }
        }
        if (!edgeArc.isFinite()) return Float.POSITIVE_INFINITY
        // Tail arc at travel 0 is headArc0 - bodyLength.
        return edgeArc - (headArc0 - bodyLength) + FRAME_CLEAR_MARGIN
    }

    fun withTravelCap(cap: Float): SnakeTrack =
        SnakeTrack(points, cum, headArc0, bodyLength, routeEndArc, vertexArc, cap)

    /** Point at arc distance [arc] (clamped to the track ends). */
    fun pointAt(arc: Float): ZoomMath.Vec {
        val target = arc.coerceIn(0f, totalLength)
        // Binary search: first segment whose end >= target.
        var lo = 1
        var hi = cum.size - 1
        while (lo < hi) {
            val mid = (lo + hi) / 2
            if (cum[mid] < target) lo = mid + 1 else hi = mid
        }
        val seg = cum[lo] - cum[lo - 1]
        val f = if (seg > 1e-6f) (target - cum[lo - 1]) / seg else 0f
        val a = points[lo - 1]
        val b = points[lo]
        return ZoomMath.Vec(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
    }

    /**
     * Unit tangent at [arc], central difference over ±[window] cells
     * so the arrowhead rotates smoothly through bends instead of
     * snapping 90 degrees at a corner.
     */
    fun tangentAt(arc: Float, window: Float = 0.30f): ZoomMath.Vec {
        val ahead = pointAt(arc + window)
        val behind = pointAt(arc - window)
        val dx = ahead.x - behind.x
        val dy = ahead.y - behind.y
        val len = hypot(dx, dy)
        return if (len > 1e-6f) ZoomMath.Vec(dx / len, dy / len)
        else ZoomMath.Vec(1f, 0f)
    }

    /**
     * Body ribbon points, HEAD FIRST, when the arrow has travelled
     * [travel] cells of arc. Samples every [step] cells and always
     * ends exactly at the tail, so ribbon length never breathes.
     */
    fun bodyPoints(travel: Float, step: Float = SAMPLE_STEP): List<ZoomMath.Vec> {
        val headArc = headArc0 + travel
        val tailArc = headArc - bodyLength
        val count = max(2, (bodyLength / step).toInt() + 1)
        val out = ArrayList<ZoomMath.Vec>(count + 1)
        var i = 0
        while (i < count) {
            out += pointAt(headArc - i * step)
            i++
        }
        val tail = pointAt(tailArc)
        val last = out.last()
        if (hypot(tail.x - last.x, tail.y - last.y) > 1e-4f) out += tail
        return out
    }

    fun headPoint(travel: Float): ZoomMath.Vec = pointAt(headArc0 + travel)
    fun tailPoint(travel: Float): ZoomMath.Vec =
        pointAt(headArc0 + travel - bodyLength)
    fun headTangent(travel: Float): ZoomMath.Vec = tangentAt(headArc0 + travel)

    /**
     * Travel distance at which the head reaches spine vertex
     * [vertexIndex] (0 = tail, pathSize-1 = head start, then route
     * cells). Used for exact coin-contact timing.
     */
    fun travelToVertex(vertexIndex: Int): Float =
        (vertexArc[vertexIndex.coerceIn(0, vertexArc.size - 1)] - headArc0)
            .coerceAtLeast(0f)

    companion object {
        /** Corner fillet trim in cells — big, soft bends. */
        const val FILLET_CELLS = 0.45f
        /** Ribbon sampling step in cells. */
        const val SAMPLE_STEP = 0.08f
        /** Extra cells past the route end so the tail clears the frame. */
        const val CLEAR_CELLS = 2.0f
        /** Margin past the frame edge before the slide ends (cells). */
        const val FRAME_CLEAR_MARGIN = 0.35f
        private const val BEZIER_STEPS = 20

        private fun center(cell: Cell) =
            ZoomMath.Vec(cell.col + 0.5f, cell.row + 0.5f)

        /**
         * Track for a sliding arrow: spine = tail..head (path is
         * head-first, so reversed) + exit [route], extended straight
         * past the route end far enough for the whole body + clear
         * margin to leave.
         */
        fun forExit(
            arrow: ArrowModel, route: List<Cell>, view: ZoomMath.View? = null
        ): SnakeTrack {
            val spineCells = arrow.path.reversed() + route
            val spine = spineCells.map { center(it) }.toMutableList()
            // Straight extension beyond the route end.
            val lastDir = directionOf(spine[spine.size - 2], spine.last())
            val extLen = arrow.path.size + CLEAR_CELLS + 2f
            spine += ZoomMath.Vec(
                spine.last().x + lastDir.x * extLen,
                spine.last().y + lastDir.y * extLen
            )
            val track = build(spine, headVertex = arrow.path.size - 1,
                routeEndVertex = spineCells.size - 1)
            return if (view == null) track
            else track.withTravelCap(track.travelUntilTailPast(view))
        }

        /**
         * Track for a static (not sliding) arrow, tail -> head only.
         * Rendering static arrows from the same track guarantees the
         * first slide frame matches the resting shape exactly — no
         * pop when the tap lands.
         */
        fun forStatic(arrow: ArrowModel): SnakeTrack {
            // Extend straight in the exit direction past the head:
            // the exit route always starts that way, so the resting
            // ribbon (incl. the fillet at the head bend) is identical
            // to the slide track at travel 0 — zero pop on tap.
            val spine = arrow.path.reversed().map { center(it) } +
                ZoomMath.Vec(
                    arrow.head.col + 0.5f + arrow.dir.dc * 2f,
                    arrow.head.row + 0.5f + arrow.dir.dr * 2f
                )
            return build(spine, headVertex = arrow.path.size - 1,
                routeEndVertex = spine.size - 1)
        }

        private fun directionOf(a: ZoomMath.Vec, b: ZoomMath.Vec): ZoomMath.Vec {
            val dx = b.x - a.x
            val dy = b.y - a.y
            val len = hypot(dx, dy)
            return if (len > 1e-6f) ZoomMath.Vec(dx / len, dy / len)
            else ZoomMath.Vec(1f, 0f)
        }

        private fun build(
            spine: List<ZoomMath.Vec>, headVertex: Int, routeEndVertex: Int
        ): SnakeTrack {
            require(spine.size >= 2) { "spine needs at least 2 points" }
            val points = ArrayList<ZoomMath.Vec>()
            // Arc position of each original spine vertex on the
            // filleted curve (bezier midpoint for a cut corner).
            val vertexArc = FloatArray(spine.size)
            var arcSoFar = 0f
            fun addPoint(p: ZoomMath.Vec): Float {
                if (points.isNotEmpty()) {
                    val prev = points.last()
                    arcSoFar += hypot(p.x - prev.x, p.y - prev.y)
                }
                points += p
                return arcSoFar
            }
            vertexArc[0] = addPoint(spine.first())
            for (i in 1 until spine.size - 1) {
                val prev = spine[i - 1]
                val corner = spine[i]
                val next = spine[i + 1]
                val dPrev = hypot(corner.x - prev.x, corner.y - prev.y)
                val dNext = hypot(next.x - corner.x, next.y - corner.y)
                val inDir = directionOf(prev, corner)
                val outDir = directionOf(corner, next)
                val straight = inDir.x * outDir.x + inDir.y * outDir.y > 0.999f
                if (straight || dPrev < 1e-6f || dNext < 1e-6f) {
                    vertexArc[i] = addPoint(corner)
                    continue
                }
                val trim = min(FILLET_CELLS, min(dPrev, dNext) * 0.5f)
                val a = ZoomMath.Vec(
                    corner.x - inDir.x * trim, corner.y - inDir.y * trim
                )
                val b = ZoomMath.Vec(
                    corner.x + outDir.x * trim, corner.y + outDir.y * trim
                )
                addPoint(a)
                for (step in 1 until BEZIER_STEPS) {
                    val t = step.toFloat() / BEZIER_STEPS
                    val u = 1f - t
                    val p = ZoomMath.Vec(
                        a.x * u * u + corner.x * 2f * u * t + b.x * t * t,
                        a.y * u * u + corner.y * 2f * u * t + b.y * t * t
                    )
                    val arc = addPoint(p)
                    if (step == BEZIER_STEPS / 2) vertexArc[i] = arc
                }
                addPoint(b)
            }
            vertexArc[spine.size - 1] = addPoint(spine.last())

            val cum = FloatArray(points.size)
            for (i in 1 until points.size) {
                cum[i] = cum[i - 1] + hypot(
                    points[i].x - points[i - 1].x,
                    points[i].y - points[i - 1].y
                )
            }
            val headArc0 = vertexArc[headVertex]
            return SnakeTrack(
                points = points,
                cum = cum,
                headArc0 = headArc0,
                bodyLength = headArc0 - vertexArc[0],
                routeEndArc = vertexArc[routeEndVertex],
                vertexArc = vertexArc
            )
        }
    }
}

/**
 * Slide timing: gentle ease-in over the first 15% of the duration,
 * then CONSTANT flow speed until the tail leaves the frame — no
 * whip acceleration, no sudden stop. Velocity starts at 35% of flow
 * speed so the arrow reacts to the tap immediately but softly.
 */
object SnakeTiming {
    const val MS_PER_CELL = 100f
    const val MIN_DURATION_MS = 350
    const val MAX_DURATION_MS = 2000
    private const val RAMP = 0.15f
    private const val START_VELOCITY = 0.35f
    // Normalised so progress(1) = 1: integral of the velocity shape.
    private val NORM = 1f / (RAMP * (START_VELOCITY + (1f - START_VELOCITY) * 0.5f) +
        (1f - RAMP))

    fun durationMs(totalTravelCells: Float): Int =
        (totalTravelCells * MS_PER_CELL).toInt()
            .coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)

    /** Eased progress 0..1 for time fraction [t] 0..1. */
    fun progress(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return if (x < RAMP) {
            val u = x / RAMP
            // Integral of START + (1-START)*smoothstep(u), scaled.
            val smoothIntegral = u * u * u - 0.5f * u * u * u * u
            NORM * RAMP * (START_VELOCITY * u +
                (1f - START_VELOCITY) * smoothIntegral)
        } else {
            val rampIntegral = RAMP * (START_VELOCITY +
                (1f - START_VELOCITY) * 0.5f)
            NORM * (rampIntegral + (x - RAMP))
        }
    }

    /** Instantaneous velocity relative to average (1 = average). */
    fun velocity(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return if (x < RAMP) {
            val u = x / RAMP
            NORM * (START_VELOCITY + (1f - START_VELOCITY) *
                (3f * u * u - 2f * u * u * u))
        } else NORM
    }

    /** Inverse of [progress] (for exact coin-contact timing). */
    fun timeFractionForProgress(p: Float): Float {
        val target = p.coerceIn(0f, 1f)
        var lo = 0f
        var hi = 1f
        repeat(32) {
            val mid = (lo + hi) / 2f
            if (progress(mid) < target) lo = mid else hi = mid
        }
        return (lo + hi) / 2f
    }
}
