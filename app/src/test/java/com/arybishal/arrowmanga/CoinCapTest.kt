package com.arybishal.arrowmanga

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoinCapTest {
    private fun decoder(): LevelDecoder {
        val stream = javaClass.classLoader!!.getResourceAsStream("levels.bin")
            ?: error("levels.bin missing from test resources")
        return LevelDecoder(stream.use { it.readBytes() })
    }

    /**
     * v0.4.2 arrow coins (user: coins were still left on the board
     * at level end — extra coins must not sit there). Scattered
     * plain board coins are gone; collectible coins ride ON arrows
     * (badge, +1 when the arrow exits) plus key coins (must be
     * consumed to unlock). Total per level: normal ~10, Boss 12,
     * God 15, never above 15, keys included. In ANY completing
     * order every coin is collected and zero remain at the win.
     * Daily Challenge levels are a subset of 32-250, covered here.
     */
    @Test fun all500LevelsArrowCoinsZeroRemainAnyOrder() {
        val dec = decoder()
        var maxTotal = 0
        var minTotal = Int.MAX_VALUE
        for (n in 1..500) {
            val level = dec.decode(n)!!
            val dots = Difficulty.dotsFor(level)
            val locks = Difficulty.locksFor(n)
            val keyCells = locks.values.toSet()
            val coinArrows = Difficulty.coinArrowsFor(level)
            val total = coinArrows.size + keyCells.size
            maxTotal = maxOf(maxTotal, total)
            minTotal = minOf(minTotal, total)

            // Cap + target (fewer only when the level has too few
            // arrows to carry the target, e.g. tutorials).
            assertTrue("level $n total coins $total > 15", total <= 15)
            val target = Difficulty.coinTargetFor(n)
            val expected = keyCells.size +
                minOf((target - keyCells.size).coerceAtLeast(0), level.arrows.size)
            assertEquals("level $n coin total", expected, total)
            if (level.arrows.size + keyCells.size >= target) {
                assertEquals("level $n must hit target $target", target, total)
            }
            // No scattered plain coins; only key coins are collectible
            // dots, blue deflectors are never coins.
            assertEquals(
                "level $n collectible dots must be exactly the keys",
                keyCells,
                dots.values.filter { it.collectible }.map { it.cell }.toSet()
            )
            assertTrue(
                "level $n plain non-key dot remains",
                dots.values.none { it.deflectTo == null && it.cell !in keyCells }
            )

            // Random valid orders: shuffled greedy attempts until we
            // have several distinct completing orders; each must
            // collect every coin with zero remaining at the win.
            var completions = 0
            var attempt = 0
            while (completions < 3 && attempt < 80) {
                val result = simulate(level, dots, locks, coinArrows, attempt)
                attempt++
                if (result == null) continue // dead-end order, not valid
                completions++
                assertEquals(
                    "level $n order $attempt left arrow coins",
                    coinArrows, result.first
                )
                assertEquals(
                    "level $n order $attempt left key coins",
                    keyCells, result.second
                )
            }
            assertTrue(
                "level $n: only $completions completing orders found",
                completions >= 1
            )
        }
        assertEquals("some God level must reach the 15 max", 15, maxTotal)
        println("coin totals per level: min=$minTotal max=$maxTotal")
    }

    /**
     * One shuffled-greedy playthrough. Returns (collected arrow
     * coins, collected key coins) on a win, or null on dead-end.
     */
    private fun simulate(
        level: Level, startDots: Map<Cell, OrphanDot>,
        locks: Map<Int, Cell>, coinArrows: Set<Int>, attempt: Int
    ): Pair<Set<Int>, Set<Cell>>? {
        val remaining = level.arrows.indices.toMutableSet()
        var dots = startDots
        val gotArrows = HashSet<Int>()
        val gotKeys = HashSet<Cell>()
        val rng = kotlin.random.Random(attempt * 7919L + level.number)
        while (remaining.isNotEmpty()) {
            val order = when (attempt) {
                0 -> remaining.sorted()
                1 -> remaining.sortedDescending()
                else -> remaining.shuffled(rng)
            }
            var progressed = false
            for (idx in order) {
                val info = GameLogic.exitInfo(level, remaining, dots, idx, locks = locks)
                if (!info.blocked) {
                    if (idx in coinArrows) gotArrows += idx
                    for (cell in info.consumed) {
                        if (dots[cell]?.collectible == true) gotKeys += cell
                    }
                    dots = dots - info.consumed
                    remaining.remove(idx)
                    progressed = true
                    break
                }
            }
            if (!progressed) return null
        }
        // Zero collectible coins remain on the board at the win.
        assertTrue(
            "level ${level.number} collectible dot left at win",
            dots.values.none { it.collectible }
        )
        return gotArrows to gotKeys
    }
}
