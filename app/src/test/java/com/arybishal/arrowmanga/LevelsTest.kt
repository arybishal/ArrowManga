package com.arybishal.arrowmanga

import org.junit.Assert.*
import org.junit.Test

class LevelsTest {

    private fun decoder(): LevelDecoder {
        val stream = javaClass.classLoader!!.getResourceAsStream("levels.bin")
            ?: error("levels.bin missing from test resources")
        return LevelDecoder(stream.use { it.readBytes() })
    }

    private fun synthetic(
        grid: Int = 5,
        arrows: List<ArrowModel>,
        dots: List<OrphanDot> = emptyList()
    ) = Level(
        number = 4, gridSize = grid, maskShape = 0, difficultyIndex = 1,
        name = "Synthetic", arrows = arrows, solutionOrder = emptyList(),
        mask = emptySet(), orphanDots = dots
    )

    private fun arrow(
        index: Int, dir: Dir, vararg cells: Pair<Int, Int>,
        mechanic: Int = 0, group: Int? = null
    ) = ArrowModel(
        index = index,
        path = cells.map { Cell(it.first, it.second) },
        dir = dir, mechanic = mechanic, colorGroup = group
    )

    @Test fun decodes500Levels() {
        val d = decoder()
        assertEquals(500, d.levelCount)
        val all = d.decodeAll()
        assertEquals(500, all.size)
        assertEquals((1..500).toList(), all.map { it.number })
        assertNull(d.decode(0))
        assertNull(d.decode(501))
    }

    @Test fun level1Shape() {
        val level = decoder().decode(1)!!
        assertEquals(10, level.gridSize)
        assertEquals("Tutorial 1", level.name)
        assertEquals(3, level.arrows.size)
        // Head-first paths, direction encoding 0=up 1=down 2=left 3=right.
        assertEquals(Cell(4, 5), level.arrows[0].head)
        assertEquals(Dir.RIGHT, level.arrows[0].dir)
        assertEquals(listOf(Cell(4, 5), Cell(4, 4)), level.arrows[0].path)
        assertEquals(Cell(5, 5), level.arrows[1].head)
        assertEquals(Dir.UP, level.arrows[1].dir)
        assertEquals(Cell(7, 5), level.arrows[2].head)
        assertEquals(Dir.UP, level.arrows[2].dir)
    }

    @Test fun allLevelsWellFormed() {
        for (level in decoder().decodeAll()) {
            assertTrue("level ${level.number} grid", level.gridSize in 10..40)
            assertTrue("level ${level.number} has arrows", level.arrows.isNotEmpty())
            val seen = HashSet<Cell>()
            for (a in level.arrows) {
                assertTrue(a.path.isNotEmpty())
                for (c in a.path) {
                    assertTrue(
                        "level ${level.number} cell $c in grid",
                        c.row in 0 until level.gridSize && c.col in 0 until level.gridSize
                    )
                    assertTrue("level ${level.number} overlap at $c", seen.add(c))
                }
                for (i in 1 until a.path.size) {
                    val p = a.path[i - 1]; val q = a.path[i]
                    assertEquals(
                        "level ${level.number} adjacency",
                        1, kotlin.math.abs(p.row - q.row) + kotlin.math.abs(p.col - q.col)
                    )
                }
                if (a.mechanic == 1) assertNotNull("paired arrow needs a group", a.colorGroup)
            }
            for (dot in level.orphanDots) {
                assertTrue(dot.type in 0..4)
                assertTrue(dot.cell.row in 0 until level.gridSize)
                assertTrue(dot.cell.col in 0 until level.gridSize)
            }
            // Color groups, when present, come in pairs.
            val groups = level.arrows.mapNotNull { it.colorGroup }.groupingBy { it }.eachCount()
            for ((g, n) in groups) assertEquals("level ${level.number} group $g size", 2, n)
        }
    }

    @Test fun levelTypeCadence() {
        assertEquals(LevelType.TUTORIAL, levelTypeFor(1))
        assertEquals(LevelType.TUTORIAL, levelTypeFor(3))
        assertEquals(LevelType.NORMAL, levelTypeFor(4))
        assertEquals(LevelType.BOSS, levelTypeFor(7))
        assertEquals(LevelType.GOD, levelTypeFor(10))
        assertEquals(LevelType.BOSS, levelTypeFor(14))
        assertEquals(LevelType.GOD, levelTypeFor(500))
    }

    @Test fun legacyTimersOnlyForLateBossAndGod() {
        assertEquals(0, timerSecondsForLegacy(10, 50))   // God but <= 100
        assertEquals(0, timerSecondsForLegacy(105, 50))  // normal
        assertTrue(timerSecondsForLegacy(115, 50) > 0)   // God > 100 (115 = cycle pos 7)
        assertEquals(0, timerSecondsForLegacy(196, 50))  // Boss but <= 200
        assertTrue(timerSecondsForLegacy(210, 50) > 0)   // Boss > 200 (210 = cycle pos 4)
        // More arrows -> more time.
        assertTrue(timerSecondsForLegacy(115, 100) > timerSecondsForLegacy(115, 10))
    }

    @Test fun scoringAndStars() {
        assertEquals(250, scoreFor(4, 3))
        assertEquals(450, scoreFor(7, 3))    // Boss bonus
        assertEquals(750, scoreFor(10, 3))   // God bonus
        assertEquals(3, starsFor(0)); assertEquals(2, starsFor(1)); assertEquals(1, starsFor(2))
    }

    @Test fun clearArrowExitsBlockedArrowDoesNot() {
        // Arrow 0 exits right, but arrow 1 sits in its path.
        val level = synthetic(
            arrows = listOf(
                arrow(0, Dir.RIGHT, 2 to 1, 2 to 0),
                arrow(1, Dir.UP, 2 to 3, 3 to 3)
            )
        )
        val remaining = setOf(0, 1)
        assertTrue(GameLogic.isBlocked(level, remaining, emptyMap(), 0))
        assertFalse(GameLogic.isBlocked(level, remaining, emptyMap(), 1))
        // Once arrow 1 is gone, arrow 0 is clear and its route leaves the grid.
        val info = GameLogic.exitInfo(level, setOf(0), emptyMap(), 0)
        assertFalse(info.blocked)
        assertEquals(Cell(2, 5), info.route.last())
        assertEquals(1, GameLogic.hint(level, remaining, emptyMap()))
        assertFalse(GameLogic.isDeadlocked(level, remaining, emptyMap()))
    }

    @Test fun orphanDotDeflectsAndNeutralDoesNot() {
        // Arrow 0 heads right into a blocker at (2,4), but a dot at (2,2)
        // deflects it up and out.
        val arrows = listOf(
            arrow(0, Dir.RIGHT, 2 to 0, 3 to 0),
            arrow(1, Dir.DOWN, 2 to 4, 1 to 4)
        )
        val level = synthetic(arrows = arrows)
        val deflect = mapOf(Cell(2, 2) to OrphanDot(Cell(2, 2), 0)) // type 0 = up
        val info = GameLogic.exitInfo(level, setOf(0, 1), deflect, 0)
        assertFalse(info.blocked)
        assertEquals(setOf(Cell(2, 2)), info.consumed)
        assertEquals(Cell(-1, 2), info.route.last())

        // Neutral dot (type 4) is consumed but does not deflect: still blocked.
        val neutral = mapOf(Cell(2, 2) to OrphanDot(Cell(2, 2), 4))
        assertTrue(GameLogic.exitInfo(level, setOf(0, 1), neutral, 0).blocked)

        // Deflector loop: right into an "up" dot, up into a "right" dot,
        // right into a "down" dot, down back onto the first dot -> blocked.
        val loopDots = mapOf(
            Cell(2, 2) to OrphanDot(Cell(2, 2), 0),
            Cell(0, 2) to OrphanDot(Cell(0, 2), 3),
            Cell(0, 4) to OrphanDot(Cell(0, 4), 1),
            Cell(2, 4) to OrphanDot(Cell(2, 4), 2)
        )
        assertTrue(GameLogic.exitInfo(level, setOf(0), loopDots, 0).blocked)
    }

    @Test fun formerColorPairExitsOneArrowAtATime() {
        // v0.3.4: legacy color-pair data no longer couples arrows.
        // Tapping one exits only it; a blocked former partner does not
        // make a clear arrow "invalid".
        val pair = synthetic(
            arrows = listOf(
                arrow(0, Dir.UP, 1 to 1, 2 to 1, mechanic = 1, group = 3),
                arrow(1, Dir.LEFT, 1 to 3, 1 to 4, mechanic = 1, group = 3),
                // Blocks arrow 1's exit, not arrow 0's.
                arrow(2, Dir.DOWN, 1 to 2, 0 to 2)
            )
        )
        val outcome = GameLogic.tapOutcome(pair, setOf(0, 1, 2), emptyMap(), 0)
        assertNotNull(outcome)
        assertEquals(listOf(0), outcome!!.map { it.first })
        assertTrue(GameLogic.isBlocked(pair, setOf(0, 1, 2), emptyMap(), 1))
    }

    @Test fun all500LevelsSolvableOneArrowAtATime() {
        // Greedy solver under the v0.3.4 one-tap-one-arrow rule: every
        // level must clear under at least one move-ordering strategy
        // (fewest/most deflector coins consumed, lowest/highest index).
        val strategies: List<Comparator<Pair<Int, ExitInfo>>> = listOf(
            compareBy({ it.second.consumed.size }, { it.first }),
            compareBy({ -it.second.consumed.size }, { it.first }),
            compareBy { it.first },
            compareBy { -it.first }
        )
        for (level in decoder().decodeAll()) {
            val cleared = strategies.any { strategy ->
                var remaining = level.arrows.indices.toSet()
                var dots = level.orphanDots.associateBy { it.cell }
                while (remaining.isNotEmpty()) {
                    val move = remaining
                        .mapNotNull { i ->
                            GameLogic.tapOutcome(level, remaining, dots, i)
                                ?.let { i to it[0].second }
                        }
                        .minWithOrNull(strategy)
                        ?: break
                    remaining = remaining - move.first
                    dots = dots - move.second.consumed
                }
                remaining.isEmpty()
            }
            assertTrue("level ${level.number} not solvable one-at-a-time", cleared)
        }
    }

    @Test fun tapValidationMatchesBoard() {
        // Clear path: accepted, exactly the tapped arrow exits.
        val clear = synthetic(
            arrows = listOf(
                arrow(0, Dir.RIGHT, 2 to 1, 2 to 0),
                arrow(1, Dir.UP, 4 to 4, 4 to 3)
            )
        )
        val outcome = GameLogic.tapOutcome(clear, setOf(0, 1), emptyMap(), 0)
        assertNotNull(outcome)
        assertEquals(listOf(0), outcome!!.map { it.first })

        // Blocked path: rejected.
        val blocked = synthetic(
            arrows = listOf(
                arrow(0, Dir.RIGHT, 2 to 1, 2 to 0),
                arrow(1, Dir.UP, 2 to 3, 3 to 3)
            )
        )
        assertNull(GameLogic.tapOutcome(blocked, setOf(0, 1), emptyMap(), 0))

        // Deflector coin turns the exit around the blocker: accepted,
        // and the coin cell is consumed.
        val dots = mapOf(Cell(2, 2) to OrphanDot(Cell(2, 2), 0)) // up
        val deflected = GameLogic.tapOutcome(blocked, setOf(0, 1), dots, 0)
        assertNotNull(deflected)
        assertEquals(setOf(Cell(2, 2)), deflected!![0].second.consumed)

        // An arrow already sliding out must not block the next tap:
        // arrow 1 sits in arrow 0's path but is exiting, so 0 is clear.
        val duringExit = GameLogic.tapOutcome(
            blocked, setOf(0, 1), emptyMap(), 0, sliding = setOf(1)
        )
        assertNotNull(duringExit)
        assertEquals(listOf(0), duringExit!!.map { it.first })
    }

    @Test fun deadlockDetection() {
        // Two arrows facing each other, neither can move.
        val level = synthetic(
            arrows = listOf(
                arrow(0, Dir.RIGHT, 2 to 1, 2 to 0),
                arrow(1, Dir.LEFT, 2 to 3, 2 to 4)
            )
        )
        assertTrue(GameLogic.isDeadlocked(level, setOf(0, 1), emptyMap()))
        assertNull(GameLogic.hint(level, setOf(0, 1), emptyMap()))
        assertFalse(GameLogic.isDeadlocked(level, emptySet(), emptyMap()))
        // Sliding arrows suppress deadlock (board still settling).
        assertFalse(GameLogic.isDeadlocked(level, setOf(0, 1), emptyMap(), sliding = setOf(0)))
    }

    @Test fun versionCompare() {
        assertTrue(isNewerVersion("v0.2.0", "0.1.0"))
        assertFalse(isNewerVersion("v0.1.0", "0.1.0"))
        assertFalse(isNewerVersion("v0.1.0", "0.2.0"))
    }

    @Test fun level22VideoRedArrowsWereLegitimatelyBlocked() {
        // User video 2026-12-25, Level 22, 39 arrows left: tapped
        // arrows 27 and 38 turned red and cost hearts. Reconstructed
        // board (remaining set + dots, one dot consumed at (20,6))
        // proves both were blocked via deflector coins, not a
        // validation bug: 27 head (7,8) LEFT -> coin (7,7) deflects
        // UP -> coin (2,7) deflects RIGHT -> arrow 13 at (2,8).
        // 38 head (21,17) RIGHT -> coin (21,20) deflects UP ->
        // arrow 0 tail at (19,20).
        val level = decoder().decode(22)!!
        val remaining = setOf(0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,16,17,
            18,19,21,22,24,26,27,28,30,31,32,35,36,37,38,39,43,45,48,49,58,66)
        val dots = level.orphanDots
            .filter { it.cell != Cell(20, 6) }.associateBy { it.cell }
        assertNull(GameLogic.tapOutcome(level, remaining, dots, 27))
        assertNull(GameLogic.tapOutcome(level, remaining, dots, 38))
        // And the board was not deadlocked: clear arrows existed.
        assertNotNull(GameLogic.hint(level, remaining, dots))
    }
}
