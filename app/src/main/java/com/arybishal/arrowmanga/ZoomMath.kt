package com.arybishal.arrowmanga

import kotlin.math.abs

/**
 * Pure board zoom/pan geometry (unit-tested).
 *
 * Screen mapping of a board point p (board is square, [boardPx] px):
 *   screen = center + offset + scale * (p - center)
 * Offset is clamped so the scaled board always covers the frame:
 * |offset| <= (scale - 1) * boardPx / 2 on each axis. At scale 1 the
 * offset is therefore always zero — the board can never be dragged
 * away or shifted at normal zoom (v0.3.2 bug fix).
 */
object ZoomMath {
    const val MIN_SCALE = 1f
    const val MAX_SCALE = 3f

    /** Board drawing inset, in cells, so edge coins fit inside frame. */
    const val INSET_CELLS = 0.38f

    data class Vec(val x: Float, val y: Float)

    fun clampScale(scale: Float): Float = scale.coerceIn(MIN_SCALE, MAX_SCALE)

    fun maxOffset(scale: Float, boardPx: Float): Float =
        ((clampScale(scale) - 1f) * boardPx / 2f).coerceAtLeast(0f)

    fun clampOffset(scale: Float, boardPx: Float, offset: Vec): Vec {
        val m = maxOffset(scale, boardPx)
        return Vec(offset.x.coerceIn(-m, m), offset.y.coerceIn(-m, m))
    }

    /**
     * New offset after pinch zooming by [zoomChange] around [centroid]
     * (board-local px) plus [pan] px, keeping the board point under the
     * fingers stationary, then clamped. Returns (newScale, newOffset).
     */
    fun applyTransform(
        scale: Float, offset: Vec, boardPx: Float,
        centroid: Vec, pan: Vec, zoomChange: Float
    ): Pair<Float, Vec> {
        val newScale = clampScale(scale * zoomChange)
        val ratio = if (scale == 0f) 1f else newScale / scale
        val center = boardPx / 2f
        val cx = centroid.x - center
        val cy = centroid.y - center
        val raw = Vec(
            cx + pan.x - ratio * (cx - offset.x),
            cy + pan.y - ratio * (cy - offset.y)
        )
        return newScale to clampOffset(newScale, boardPx, raw)
    }

    /** Inverse of the screen mapping: tap px -> board px. */
    fun screenToBoard(
        tap: Vec, scale: Float, offset: Vec, boardPx: Float
    ): Vec {
        val center = boardPx / 2f
        val s = clampScale(scale)
        return Vec(
            center + (tap.x - center - offset.x) / s,
            center + (tap.y - center - offset.y) / s
        )
    }

    /** Cell size with inset padding on every side. */
    fun cellPx(boardPx: Float, gridSize: Int): Float =
        boardPx / (gridSize + 2f * INSET_CELLS)

    fun originPx(boardPx: Float, gridSize: Int): Float =
        INSET_CELLS * cellPx(boardPx, gridSize)

    /** Board px -> fractional cell coordinates (col, row). */
    fun boardToCell(point: Vec, boardPx: Float, gridSize: Int): Vec {
        val cell = cellPx(boardPx, gridSize)
        val origin = originPx(boardPx, gridSize)
        return Vec((point.x - origin) / cell, (point.y - origin) / cell)
    }

    fun isZoomed(scale: Float): Boolean = abs(scale - 1f) > 0.001f
}
