package com.arybishal.arrowmanga

import org.junit.Assert.*
import org.junit.Test

class LevelsTest {
    private fun loadLevels(): List<Level> {
        val stream = javaClass.classLoader!!.getResourceAsStream("levels.json")
            ?: error("levels.json missing from test resources")
        return LevelParser.parse(stream.bufferedReader().use { it.readText() })
    }

    @Test fun atLeast50Levels() {
        assertTrue("expected >=50 levels", loadLevels().size >= 50)
    }

    @Test fun everyLevelSolvable() {
        for (level in loadLevels()) {
            val order = Solver.solve(level)
            assertNotNull("Level ${level.level} (${level.name}) must be solvable", order)
            assertEquals(level.arrows.size, order!!.size)
        }
    }

    @Test fun arrowsInsideGridAndNoOverlap() {
        for (level in loadLevels()) {
            val seen = HashSet<Cell>()
            for (arrow in level.arrows) {
                assertTrue(arrow.cells.isNotEmpty())
                for (c in arrow.cells) {
                    assertTrue(c.x in 0 until level.cols && c.y in 0 until level.rows)
                    assertTrue("overlap at $c in level ${level.level}", seen.add(c))
                }
                // consecutive cells adjacent
                for (i in 1 until arrow.cells.size) {
                    val a = arrow.cells[i - 1]; val b = arrow.cells[i]
                    assertEquals(1, kotlin.math.abs(a.x - b.x) + kotlin.math.abs(a.y - b.y))
                }
            }
        }
    }

    @Test fun difficultyRises() {
        val levels = loadLevels()
        val firstAvg = levels.take(5).map { it.arrows.size }.average()
        val lastAvg = levels.takeLast(5).map { it.arrows.size }.average()
        assertTrue("later levels must have more arrows ($firstAvg -> $lastAvg)", lastAvg > firstAvg * 2)
    }

    @Test fun versionCompare() {
        assertTrue(isNewerVersion("v0.2.0", "0.1.0"))
        assertFalse(isNewerVersion("v0.1.0", "0.1.0"))
        assertFalse(isNewerVersion("v0.1.0", "0.2.0"))
    }
}
