package com.arybishal.arrowmanga

data class Cell(val x: Int, val y: Int)

enum class Dir(val dx: Int, val dy: Int) {
    UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);
    companion object {
        fun of(s: String): Dir = when (s.lowercase()) {
            "up" -> UP; "down" -> DOWN; "left" -> LEFT; else -> RIGHT
        }
    }
}

/** cells ordered tail -> head; head is last; dir is the exit direction. */
data class Arrow(val cells: List<Cell>, val dir: Dir) {
    val head: Cell get() = cells.last()
}

data class Level(
    val level: Int,
    val name: String,
    val shape: String,
    val difficulty: String,
    val cols: Int,
    val rows: Int,
    val arrows: List<Arrow>
)

/**
 * Minimal parser for our own levels.json schema (avoids org.json so the same
 * code runs in JVM unit tests for the solver verification).
 * Schema: {"levels":[{"level":1,"name":"Heart","shape":"heart",
 * "difficulty":"Tutorial","cols":8,"rows":8,
 * "arrows":[{"cells":[[x,y],...],"dir":"up"}]}]}
 */
object LevelParser {
    fun parse(json: String): List<Level> {
        val levels = mutableListOf<Level>()
        // Split per level object by the "level": key occurrences.
        val levelStarts = Regex(""""level"\s*:\s*(\d+)""").findAll(json).toList()
        for ((i, m) in levelStarts.withIndex()) {
            val start = m.range.first
            val end = if (i + 1 < levelStarts.size) levelStarts[i + 1].range.first else json.length
            val chunk = json.substring(start, end)
            fun str(key: String): String =
                Regex(""""$key"\s*:\s*"([^"]*)"""").find(chunk)?.groupValues?.get(1) ?: ""
            fun int(key: String): Int =
                Regex(""""$key"\s*:\s*(\d+)""").find(chunk)?.groupValues?.get(1)?.toInt() ?: 0
            val arrows = mutableListOf<Arrow>()
            // Each arrow: "cells":[[x,y],...],"dir":"up"
            val arrowRegex = Regex(""""cells"\s*:\s*\[((?:\s*\[\s*-?\d+\s*,\s*-?\d+\s*\]\s*,?)+)\]\s*,\s*"dir"\s*:\s*"(\w+)"""")
            for (am in arrowRegex.findAll(chunk)) {
                val cells = Regex("""\[\s*(-?\d+)\s*,\s*(-?\d+)\s*\]""")
                    .findAll(am.groupValues[1])
                    .map { Cell(it.groupValues[1].toInt(), it.groupValues[2].toInt()) }
                    .toList()
                if (cells.isNotEmpty()) arrows += Arrow(cells, Dir.of(am.groupValues[2]))
            }
            levels += Level(
                level = m.groupValues[1].toInt(),
                name = str("name"), shape = str("shape"), difficulty = str("difficulty"),
                cols = int("cols"), rows = int("rows"), arrows = arrows
            )
        }
        return levels.sortedBy { it.level }
    }
}

object Solver {
    /** True if arrow [idx] can slide out: ray from head to edge hits no other remaining arrow. */
    fun canExit(level: Level, remaining: Set<Int>, idx: Int): Boolean {
        val arrow = level.arrows[idx]
        val occupied = HashSet<Cell>()
        for (j in remaining) if (j != idx) occupied.addAll(level.arrows[j].cells)
        var c = Cell(arrow.head.x + arrow.dir.dx, arrow.head.y + arrow.dir.dy)
        while (c.x in 0 until level.cols && c.y in 0 until level.rows) {
            if (c in occupied) return false
            c = Cell(c.x + arrow.dir.dx, c.y + arrow.dir.dy)
        }
        return true
    }

    fun movable(level: Level, remaining: Set<Int>): List<Int> =
        remaining.filter { canExit(level, remaining, it) }

    /** Greedy solve: repeatedly remove any movable arrow. Returns removal order or null. */
    fun solve(level: Level): List<Int>? {
        val remaining = level.arrows.indices.toMutableSet()
        val order = mutableListOf<Int>()
        while (remaining.isNotEmpty()) {
            val next = movable(level, remaining).firstOrNull() ?: return null
            remaining.remove(next); order += next
        }
        return order
    }
}
