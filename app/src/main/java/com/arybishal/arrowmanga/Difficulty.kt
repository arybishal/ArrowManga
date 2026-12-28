package com.arybishal.arrowmanga

import kotlin.math.roundToInt

/**
 * v0.4.0 difficulty ramp (user 2026-12-26: "Level 32 paxi add gardae
 * jam, tae level anisar le game easy vo" — from Level 32 add
 * difficulty progressively, the game is too easy for its level).
 *
 * Baseline measured offline over all 500 levels (greedy-solver
 * trajectory): avg clear arrows available per step was 6.2 at
 * 32-60 rising only to 8.9 at 251-500, with 17-28 arrows clear at
 * level start — almost any tap worked. The ramp attacks that:
 *
 *  - Extra blue deflectors: plain gold coins converted to blue
 *    deflector coins (still +1 collectible), 4 per level at 32-60
 *    rising to 10 at 251-500 (+2 Boss / +4 God). Placements were
 *    generated offline (DifficultyData.kt) so the known solution
 *    route is preserved exactly: the first solution arrow crossing
 *    the coin already travels in the deflector's direction.
 *  - Locked arrows: arrows that are clear at level start are locked
 *    (padlock) until their key coin is collected, 3 per level at
 *    32-60 rising to 6 at 251-500 (+1 Boss / +2 God). Keys are
 *    consumed early in the known solution, locked arrows exit late
 *    in it, so the solution still works.
 *  - Hearts: 3 -> 2 from Level 61, God levels 2 (32-60) then 1.
 *  - Timer on every level from 32, seconds-per-arrow tightening
 *    by band (Boss/God tighter still; the old late Boss/God timer
 *    formula still wins where it is tighter).
 *  - Hint cost 100 -> 150 (121+) -> 200 (251+); no hint on God.
 *
 * Every modified level (all 469 levels 32-500) is solver-verified
 * in DifficultyTest. Levels 1-31 are untouched.
 */
object Difficulty {
    const val RAMP_START = 32

    fun tierLabel(level: Int): String = when {
        level < RAMP_START -> ""
        level <= 60 -> "Hard"
        level <= 120 -> "Expert"
        level <= 250 -> "Master"
        else -> "Legend"
    }

    fun heartsFor(level: Int): Int {
        if (level < RAMP_START) return 3
        return when (levelTypeFor(level)) {
            LevelType.GOD -> if (level <= 60) 2 else 1
            LevelType.BOSS -> 2
            else -> if (level <= 60) 3 else 2
        }
    }

    /** Hint coin cost, or -1 when hints are disabled (God from 32). */
    fun hintCostFor(level: Int): Int {
        if (level >= RAMP_START && levelTypeFor(level) == LevelType.GOD) return -1
        return when {
            level <= 120 -> Economy.HINT_COST_COINS
            level <= 250 -> 150
            else -> 200
        }
    }

    fun timerSecondsFor(level: Int, arrowCount: Int): Int {
        val legacy = timerSecondsForLegacy(level, arrowCount)
        if (level < RAMP_START) return legacy
        val perArrow = when {
            level <= 60 -> 5.0
            level <= 120 -> 4.5
            level <= 250 -> 4.0
            else -> 3.5
        }
        val factor = when (levelTypeFor(level)) {
            LevelType.GOD -> 0.75
            LevelType.BOSS -> 0.85
            else -> 1.0
        }
        val ramp = (30 + perArrow * arrowCount * factor).roundToInt()
        return if (legacy > 0) minOf(legacy, ramp) else ramp
    }

    fun modsFor(level: Int): RampMod? =
        if (level < RAMP_START) null else RAMP_MODS[level]

    /**
     * Level dots with ramp deflectors applied + v0.4.1 coin cap
     * (user: too many coins, max 10-15 per level). At most
     * [MAX_COINS] dots are collectible coins (gold ring, +1): the
     * precomputed COIN_CELLS (key coins + coins on the known
     * solution route, so every coin is collectible in one correct
     * playthrough). Other plain coins are removed (subtle mask dot
     * remains); other deflectors keep their turn mechanic but are
     * not coins (blue disc, no gold ring, no +1). Lock/key and
     * deflector mechanics are unchanged.
     */
    const val MAX_COINS = 15

    fun dotsFor(level: Level): Map<Cell, OrphanDot> {
        val coins = COIN_CELLS[level.number] ?: emptySet()
        val dots = LinkedHashMap<Cell, OrphanDot>()
        for (dot in level.orphanDots) {
            val isCoin = dot.cell in coins
            if (dot.deflectTo == null && !isCoin) continue // plain non-coin: removed
            dots[dot.cell] = dot.copy(collectible = isCoin)
        }
        modsFor(level.number)?.deflectors?.forEach { d ->
            val cell = Cell(d.row, d.col)
            dots[cell] = OrphanDot(cell, d.dirIndex, collectible = cell in coins)
        }
        // Key coins must stay collectible/visible even if data drifts.
        locksFor(level.number).values.forEach { cell ->
            val cur = dots[cell]
            dots[cell] = cur?.copy(collectible = true) ?: OrphanDot(cell, 4, collectible = true)
        }
        return dots
    }

    /** Arrow index -> key coin cell that must be collected first. */
    fun locksFor(level: Int): Map<Int, Cell> =
        modsFor(level)?.locks?.associate { it.arrowIndex to Cell(it.keyRow, it.keyCol) }
            ?: emptyMap()
}

data class ExtraDeflector(val row: Int, val col: Int, val dirIndex: Int)
data class LockedArrow(val arrowIndex: Int, val keyRow: Int, val keyCol: Int)
data class RampMod(val deflectors: List<ExtraDeflector>, val locks: List<LockedArrow>)
