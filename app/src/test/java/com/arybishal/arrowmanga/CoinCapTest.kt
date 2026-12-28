package com.arybishal.arrowmanga

import org.junit.Assert.assertTrue
import org.junit.Test

class CoinCapTest {
    private fun decoder(): LevelDecoder {
        val stream = javaClass.classLoader!!.getResourceAsStream("levels.bin")
            ?: error("levels.bin missing from test resources")
        return LevelDecoder(stream.use { it.readBytes() })
    }

    /**
     * v0.4.1 coin cap: every level (daily levels are a subset) has
     * at most 15 collectible coins, and a solver playthrough
     * collects every one of them. Non-coin deflectors keep their
     * turn mechanic; plain non-coins are gone.
     */
    @Test fun all500LevelsCoinCapAndAllCoinsCollectible() {
        val dec = decoder()
        var maxCoins = 0
        for (n in 1..500) {
            val level = dec.decode(n)!!
            val dots = Difficulty.dotsFor(level)
            val locks = Difficulty.locksFor(n)
            val coins = dots.values.filter { it.collectible }.map { it.cell }.toSet()
            assertTrue("level $n has ${coins.size} coins > 15", coins.size <= 15)
            maxCoins = maxOf(maxCoins, coins.size)
            // Key coins are always visible collectible coins.
            assertTrue("level $n key coin not a coin", coins.containsAll(locks.values))
            // No plain non-coin dots remain rendered.
            assertTrue("level $n plain non-coin dot",
                dots.values.none { it.deflectTo == null && !it.collectible })

            // Solver playthrough (greedy + fallbacks): must finish
            // and consume every coin.
            var collected: Set<Cell>? = null
            for (strategy in 0..40) {
                collected = simulate(level, dots, locks, strategy)
                if (collected != null) break
            }
            assertTrue("level $n unsolvable under coin cap", collected != null)
            assertTrue(
                "level $n coins not all collectible: missing ${coins - collected!!}",
                collected.containsAll(coins))
        }
        assertTrue("expected some level at the 15 cap", maxCoins == 15)
    }

    /** Returns consumed coin cells, or null if this strategy dead-ends. */
    private fun simulate(
        level: Level, startDots: Map<Cell, OrphanDot>,
        locks: Map<Int, Cell>, strategy: Int
    ): Set<Cell>? {
        val remaining = level.arrows.indices.toMutableSet()
        var dots = startDots
        val collected = HashSet<Cell>()
        val rng = kotlin.random.Random(strategy * 1000L + level.number)
        while (remaining.isNotEmpty()) {
            val order = when (strategy) {
                0 -> remaining.sorted()
                1 -> remaining.sortedDescending()
                else -> remaining.shuffled(rng)
            }
            var progressed = false
            for (idx in order) {
                val info = GameLogic.exitInfo(level, remaining, dots, idx, locks = locks)
                if (!info.blocked) {
                    for (cell in info.consumed) {
                        if (dots[cell]?.collectible == true) collected += cell
                    }
                    dots = dots - info.consumed
                    remaining.remove(idx)
                    progressed = true
                    break
                }
            }
            if (!progressed) return null
        }
        return collected
    }
}
