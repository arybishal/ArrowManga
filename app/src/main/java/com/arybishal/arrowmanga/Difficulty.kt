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

    /**
     * v0.4.2 early mechanics (user): deflectors from Level 5,
     * key+lock from Level 10. Levels 1-4 stay plain tutorial;
     * 5-31 use EARLY_MODS, 32+ the ramp (counts preserved).
     */
    fun modsFor(level: Int): RampMod? = when {
        level < 5 -> null
        level < RAMP_START -> EARLY_MODS[level]
        else -> RAMP_MODS[level]
    }

    /**
     * v0.4.2 arrow coins (user: level sakida ni coin baki rahyo —
     * coins were still left on the board at level end; extra coins
     * must not sit there). Scattered plain board coins are REMOVED.
     * Collectible coins now ride ON selected arrows as a gold badge:
     * when that arrow exits, the coin collects +1. Every arrow must
     * exit to win, so in ANY valid order every coin is collected
     * and zero coins remain at level end.
     *
     * Total collectible per level (user final: max 10-15): normal
     * ~10, Boss 12, God 15, never above [MAX_COINS]. Key coins are
     * counted in the total (a key must be collected to unlock its
     * arrow, so it is guaranteed too); arrow-badge coins fill the
     * remainder. Blue deflector discs are NOT coins anymore (no
     * gold ring, no +1) — only their turn mechanic remains.
     * Lock/key and deflector mechanics are unchanged.
     */
    const val MAX_COINS = 15

    /** Total collectible coins targeted for [level] (keys included). */
    fun coinTargetFor(level: Int): Int = when (levelTypeFor(level)) {
        LevelType.GOD -> 15
        LevelType.BOSS -> 12
        else -> 10
    }

    /**
     * Arrow indices carrying a coin badge, spread over the board
     * (greedy max-min distance between arrow heads, deterministic).
     * Locked arrows are avoided while enough others exist so the
     * badge never hides under a padlock.
     */
    fun coinArrowsFor(level: Level): Set<Int> {
        val keyCount = locksFor(level.number).values.toSet().size
        val need = (coinTargetFor(level.number) - keyCount).coerceAtLeast(0)
        if (need == 0 || level.arrows.isEmpty()) return emptySet()
        val locked = locksFor(level.number).keys
        var candidates = level.arrows.map { it.index }.filter { it !in locked }
        if (candidates.size < need) candidates = level.arrows.map { it.index }
        val heads = level.arrows.associate { it.index to it.head }
        // Start from the candidate nearest the board centroid.
        val cr = candidates.sumOf { heads.getValue(it).row }.toDouble() / candidates.size
        val cc = candidates.sumOf { heads.getValue(it).col }.toDouble() / candidates.size
        fun dist2(a: Cell, b: Cell): Int {
            val dr = a.row - b.row; val dc = a.col - b.col
            return dr * dr + dc * dc
        }
        val selected = mutableListOf(
            candidates.minWithOrNull(
                compareBy<Int> {
                    val h = heads.getValue(it)
                    (h.row - cr) * (h.row - cr) + (h.col - cc) * (h.col - cc)
                }.thenBy { it }
            )!!
        )
        while (selected.size < minOf(need, candidates.size)) {
            val next = candidates.filter { it !in selected }.maxWithOrNull(
                compareBy<Int> { cand ->
                    selected.minOf { dist2(heads.getValue(cand), heads.getValue(it)) }
                }.thenBy { -it }
            ) ?: break
            selected += next
        }
        return selected.toSet()
    }

    /**
     * Level dots with ramp deflectors applied. Only deflector discs
     * (blue, not coins) and key coins (collectible, guaranteed:
     * locked arrows cannot exit until the key is consumed) remain
     * on the board — no scattered plain coins.
     */
    fun dotsFor(level: Level): Map<Cell, OrphanDot> {
        val dots = LinkedHashMap<Cell, OrphanDot>()
        for (dot in level.orphanDots) {
            if (dot.deflectTo == null) continue // plain coin: removed (v0.4.2)
            dots[dot.cell] = dot.copy(collectible = false)
        }
        modsFor(level.number)?.deflectors?.forEach { d ->
            val cell = Cell(d.row, d.col)
            dots[cell] = OrphanDot(cell, d.dirIndex, collectible = false)
        }
        // Key coins stay collectible/visible (counted in the cap).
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
