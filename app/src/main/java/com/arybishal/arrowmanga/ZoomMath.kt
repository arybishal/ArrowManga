package com.arybishal.arrowmanga

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Pure board zoom/pan/view geometry (unit-tested).
 *
 * The board frame is a rectangle sized to the level's content bounding
 * box (v0.3.4: previously a square min(w,h) board inside a tall frame,
 * so God/Boss silhouettes that span only part of the grid rendered
 * small with big empty bands). Screen mapping of a board point p:
 *   screen = center + offset + scale * (p - center)
 * Offset is clamped so the scaled board always covers the frame:
 * |offset| <= (scale - 1) * frame / 2 on each axis. At scale 1 the
 * offset is therefore always zero — the board can never be dragged
 * away or shifted at normal zoom.
 */
object ZoomMath {
    const val MIN_SCALE = 1f
    const val MAX_SCALE = 3f

    /** Pinching out below this scale snaps back to exactly 1x. */
    const val SNAP_THRESHOLD = 1.08f

    /** "Reset zoom" button shows only above this scale. */
    const val ZOOMED_THRESHOLD = 1.05f

    /** Board drawing inset, in cells, so edge coins fit inside frame. */
    const val INSET_CELLS = 0.38f

    /**
     * Minimum view span in cells: small/tutorial boards keep some
     * breathing room instead of ballooning to fill the frame.
     */
    const val MIN_VIEW_SPAN = 12f

    data class Vec(val x: Float, val y: Float)

    fun clampScale(scale: Float): Float = scale.coerceIn(MIN_SCALE, MAX_SCALE)

    /** Scale after a pinch ends / pinches out near 1x: exactly 1. */
    fun settledScale(scale: Float): Float =
        if (scale < SNAP_THRESHOLD) 1f else clampScale(scale)

    fun isZoomed(scale: Float): Boolean = scale > ZOOMED_THRESHOLD

    fun clampOffset(scale: Float, boardW: Float, boardH: Float, offset: Vec): Vec {
        val s = clampScale(scale)
        val mx = ((s - 1f) * boardW / 2f).coerceAtLeast(0f)
        val my = ((s - 1f) * boardH / 2f).coerceAtLeast(0f)
        return Vec(offset.x.coerceIn(-mx, mx), offset.y.coerceIn(-my, my))
    }

    /**
     * New offset after pinch zooming by [zoomChange] around [centroid]
     * (frame-local px) plus [pan] px, keeping the board point under the
     * fingers stationary, then clamped. Returns (newScale, newOffset).
     */
    fun applyTransform(
        scale: Float, offset: Vec, boardW: Float, boardH: Float,
        centroid: Vec, pan: Vec, zoomChange: Float
    ): Pair<Float, Vec> {
        val newScale = clampScale(scale * zoomChange)
        val ratio = if (scale == 0f) 1f else newScale / scale
        val cx = centroid.x - boardW / 2f
        val cy = centroid.y - boardH / 2f
        val raw = Vec(
            cx + pan.x - ratio * (cx - offset.x),
            cy + pan.y - ratio * (cy - offset.y)
        )
        return newScale to clampOffset(newScale, boardW, boardH, raw)
    }

    /** Inverse of the screen mapping: tap px -> board px. */
    fun screenToBoard(
        tap: Vec, scale: Float, offset: Vec, boardW: Float, boardH: Float
    ): Vec {
        val s = clampScale(scale)
        return Vec(
            boardW / 2f + (tap.x - boardW / 2f - offset.x) / s,
            boardH / 2f + (tap.y - boardH / 2f - offset.y) / s
        )
    }

    /**
     * Visible cell window: [minCol]/[minRow] are the (fractional) cell
     * coordinates at the frame's inner edge before the coin inset,
     * [cols]/[rows] the span in cells. Frame aspect = totalCols/totalRows.
     */
    data class View(val minCol: Float, val minRow: Float, val cols: Float, val rows: Float) {
        val totalCols: Float get() = cols + 2f * INSET_CELLS
        val totalRows: Float get() = rows + 2f * INSET_CELLS
        val aspect: Float get() = totalCols / totalRows
    }

    /**
     * View framing the content bounding box (inclusive cell bounds),
     * expanded to at least [MIN_VIEW_SPAN] cells (or the whole grid
     * when the grid is smaller) and centered on the content.
     */
    fun viewFor(
        minCol: Int, maxCol: Int, minRow: Int, maxRow: Int, gridSize: Int
    ): View {
        val minSpan = min(MIN_VIEW_SPAN, gridSize.toFloat())
        val cols = max((maxCol - minCol + 1).toFloat(), minSpan)
        val rows = max((maxRow - minRow + 1).toFloat(), minSpan)
        val centerCol = (minCol + maxCol + 1) / 2f
        val centerRow = (minRow + maxRow + 1) / 2f
        return View(centerCol - cols / 2f, centerRow - rows / 2f, cols, rows)
    }

    /**
     * Tap hit radius in cells (distance to the drawn polyline).
     * v0.3.5: 0.5 was too tight on dense boards — taps between the
     * thin lines registered nothing and the game felt unplayable
     * (user video, Level 16: repeated taps, Moves stayed 0).
     * Nearest arrow within this radius wins.
     */
    const val HIT_RADIUS_CELLS = 0.75f

    /**
     * Frame size (w,h) fitting [availW]x[availH] at the view aspect.
     * Never exceeds the available box on either axis.
     */
    fun frameSize(availW: Float, availH: Float, view: View): Vec {
        val w = min(availW, availH * view.aspect)
        return Vec(w, w / view.aspect)
    }

    /**
     * Cell size in px for a [frameW]x[frameH] frame showing [view]:
     * the SMALLER of the width/height fits, so the whole view —
     * every arrow and coin — always fits inside the frame at 1x,
     * even if the frame aspect and view aspect disagree (v0.3.5:
     * width-only cell sizing overflowed the frame whenever they did).
     */
    fun cellPx(frameW: Float, frameH: Float, view: View): Float =
        min(frameW / view.totalCols, frameH / view.totalRows)

    /** Px x-coordinate of cell column 0's left edge (view centered). */
    fun originXPx(frameW: Float, frameH: Float, view: View): Float {
        val cell = cellPx(frameW, frameH, view)
        val left = (frameW - view.totalCols * cell) / 2f
        return left + (INSET_CELLS - view.minCol) * cell
    }

    /** Px y-coordinate of cell row 0's top edge (view centered). */
    fun originYPx(frameW: Float, frameH: Float, view: View): Float {
        val cell = cellPx(frameW, frameH, view)
        val top = (frameH - view.totalRows * cell) / 2f
        return top + (INSET_CELLS - view.minRow) * cell
    }

    /** Board px -> fractional cell coordinates (col, row). */
    fun boardToCell(point: Vec, frameW: Float, frameH: Float, view: View): Vec {
        val cell = cellPx(frameW, frameH, view)
        return Vec(
            (point.x - originXPx(frameW, frameH, view)) / cell,
            (point.y - originYPx(frameW, frameH, view)) / cell
        )
    }

    /**
     * Distance from point [p] to segment [a]-[b], in cell units.
     * Tap hit-testing measures distance to the arrow's drawn polyline
     * (not just cell centers) so the arrow the player actually touches
     * is the one selected on dense boards (v0.3.4).
     */
    fun distanceToSegment(p: Vec, a: Vec, b: Vec): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len2 = dx * dx + dy * dy
        val t = if (len2 <= 0f) 0f else
            (((p.x - a.x) * dx + (p.y - a.y) * dy) / len2).coerceIn(0f, 1f)
        return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
    }
}
