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

    @Test fun timersOnlyForLateBossAndGod() {
        assertEquals(0, timerSecondsFor(10, 50))   // God but <= 100
        assertEquals(0, timerSecondsFor(105, 50))  // normal
        assertTrue(timerSecondsFor(115, 50) > 0)   // God > 100 (115 = cycle pos 7)
        assertEquals(0, timerSecondsFor(196, 50))  // Boss but <= 200
        assertTrue(timerSecondsFor(210, 50) > 0)   // Boss > 200 (210 = cycle pos 4)
        // More arrows -> more time.
        assertTrue(timerSecondsFor(115, 100) > timerSecondsFor(115, 10))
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

    @Test fun colorPairExitsTogetherOnlyWhenBothClear() {
        // Pair members face each other: each path crosses the partner,
        // which is ignored, so together they can exit.
        val pair = synthetic(
            arrows = listOf(
                arrow(0, Dir.RIGHT, 1 to 1, 1 to 0, mechanic = 1, group = 3),
                arrow(1, Dir.LEFT, 1 to 3, 1 to 4, mechanic = 1, group = 3)
            )
        )
        val outcome = GameLogic.tapOutcome(pair, setOf(0, 1), emptyMap(), 0)
        assertNotNull(outcome)
        assertEquals(setOf(0, 1), outcome!!.map { it.first }.toSet())
        assertEquals(1, GameLogic.partnerOf(pair, setOf(0, 1), 0))

        // A third arrow blocks one member: the whole pair is blocked.
        val blockedPair = synthetic(
            arrows = pair.arrows + arrow(2, Dir.DOWN, 3 to 3, 3 to 4).copy(index = 2)
                .let { it.copy(path = listOf(Cell(1, 2), Cell(0, 2))) }
        )
        assertNull(GameLogic.tapOutcome(blockedPair, setOf(0, 1, 2), emptyMap(), 0))
        assertTrue(GameLogic.isBlocked(blockedPair, setOf(0, 1, 2), emptyMap(), 1))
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
}
