package com.arybishal.arrowmanga

import org.junit.Assert.*
import org.junit.Test

class DifficultyTest {

    private fun decoder(): LevelDecoder {
        val stream = javaClass.classLoader!!.getResourceAsStream("levels.bin")
            ?: error("levels.bin missing from test resources")
        return LevelDecoder(stream.use { it.readBytes() })
    }

    @Test fun rampBands() {
        // Levels 1-31 untouched.
        assertEquals(3, Difficulty.heartsFor(31))
        assertEquals(100, Difficulty.hintCostFor(31))
        assertNull(Difficulty.modsFor(31))
        assertEquals("", Difficulty.tierLabel(31))
        // Tiers rise with level.
        assertEquals("Hard", Difficulty.tierLabel(32))
        assertEquals("Expert", Difficulty.tierLabel(61))
        assertEquals("Master", Difficulty.tierLabel(121))
        assertEquals("Legend", Difficulty.tierLabel(251))
        // Hearts tighten.
        assertEquals(3, Difficulty.heartsFor(32))          // normal 32-60
        assertEquals(2, Difficulty.heartsFor(35))          // Boss
        assertEquals(2, Difficulty.heartsFor(38))          // God 32-60
        assertEquals(2, Difficulty.heartsFor(100))         // normal 61+
        assertEquals(1, Difficulty.heartsFor(108))         // God 61+
        // Hint cost rises, God has no hint.
        assertEquals(100, Difficulty.hintCostFor(100))
        assertEquals(150, Difficulty.hintCostFor(200))
        assertEquals(200, Difficulty.hintCostFor(300))
        assertEquals(-1, Difficulty.hintCostFor(108))      // God
        assertEquals(-1, Difficulty.hintCostFor(500))      // God
        // Timer on every ramp level, tighter per arrow later.
        assertTrue(Difficulty.timerSecondsFor(32, 61) > 0)
        assertTrue(
            Difficulty.timerSecondsFor(32, 100).toDouble() / 100 >
                Difficulty.timerSecondsFor(400, 100).toDouble() / 100
        )
        assertTrue(Difficulty.timerSecondsFor(108, 75) <
            Difficulty.timerSecondsFor(107, 75))           // God tighter
    }

    @Test fun everyRampLevelHasMods() {
        for (n in 32..500) {
            val mods = Difficulty.modsFor(n)
            assertNotNull("level $n has no ramp mods", mods)
            assertTrue("level $n no extra deflectors", mods!!.deflectors.isNotEmpty())
        }
    }

    @Test fun lockedArrowBlockedUntilKeyCollected() {
        val level = decoder().decode(32)!!
        val locks = Difficulty.locksFor(32)
        assertTrue(locks.isNotEmpty())
        val dots = Difficulty.dotsFor(level)
        val (lockedIdx, keyCell) = locks.entries.first()
        // Locked while key coin is on the board...
        assertNull(GameLogic.tapOutcome(
            level, level.arrows.indices.toSet(), dots, lockedIdx, locks = locks))
        // ...and hint never points at a locked arrow.
        val hint = GameLogic.hint(
            level, level.arrows.indices.toSet(), dots, locks = locks)
        assertNotNull(hint)
        assertFalse(hint in locks.keys)
        // After key collection the lock no longer applies (arrow may
        // still be blocked by other arrows, but not by the lock).
        val afterKey = GameLogic.tapOutcome(
            level, level.arrows.indices.toSet(), dots - keyCell,
            lockedIdx, locks = locks)
        val withoutLocks = GameLogic.tapOutcome(
            level, level.arrows.indices.toSet(), dots - keyCell, lockedIdx)
        assertEquals(withoutLocks == null, afterKey == null)
    }

    @Test fun allRampLevelsSolvableWithMods() {
        // Solver verification: every level 32-500, with extra blue
        // deflectors + locked arrows applied, must clear under at
        // least one greedy move-ordering strategy (same strategies
        // as the base-game solvability test). Hard, not impossible.
        val strategies: List<Comparator<Pair<Int, ExitInfo>>> = listOf(
            compareBy({ it.second.consumed.size }, { it.first }),
            compareBy({ -it.second.consumed.size }, { it.first }),
            compareBy { it.first },
            compareBy { -it.first }
        )
        var lockLevels = 0
        for (level in decoder().decodeAll()) {
            if (level.number < Difficulty.RAMP_START) continue
            val locks = Difficulty.locksFor(level.number)
            if (locks.isNotEmpty()) lockLevels++
            // No dead-end at start, hint available where allowed.
            val startDots = Difficulty.dotsFor(level)
            assertFalse(
                "level ${level.number} deadlocked at start",
                GameLogic.isDeadlocked(
                    level, level.arrows.indices.toSet(), startDots, locks = locks)
            )
            val cleared = strategies.any { strategy ->
                var remaining = level.arrows.indices.toSet()
                var dots = startDots
                while (remaining.isNotEmpty()) {
                    val move = remaining
                        .mapNotNull { i ->
                            GameLogic.tapOutcome(level, remaining, dots, i, locks = locks)
                                ?.let { i to it[0].second }
                        }
                        .minWithOrNull(strategy)
                        ?: break
                    remaining = remaining - move.first
                    dots = dots - move.second.consumed
                }
                remaining.isEmpty()
            }
            assertTrue("level ${level.number} not solvable with ramp mods", cleared)
        }
        assertTrue("locks on most ramp levels", lockLevels > 400)
    }
}
