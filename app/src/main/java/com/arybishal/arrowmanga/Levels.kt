package com.arybishal.arrowmanga

import kotlin.math.roundToInt

/*
 * ArrowManga game model + level decoding.
 *
 * Ported (logic translated, not copied) from the open-source
 * gtxPrime/arrow-escape project, used under the MIT License with the
 * project owner's authorization. See Settings > Credits in the app.
 */

/** A grid cell. [row] grows downwards, [col] grows rightwards. */
data class Cell(val row: Int, val col: Int)

/** Exit / step direction. Ordinals match the binary format: 0=up, 1=down, 2=left, 3=right. */
enum class Dir(val dr: Int, val dc: Int) {
    UP(-1, 0), DOWN(1, 0), LEFT(0, -1), RIGHT(0, 1);

    companion object {
        fun of(index: Int): Dir = entries[index.coerceIn(0, 3)]
    }
}

enum class LevelType(val label: String) {
    TUTORIAL("Tutorial"), NORMAL(""), BOSS("Boss"), GOD("God");

    val isSpecial: Boolean get() = this == BOSS || this == GOD
}

/**
 * One bent arrow ("snake"). [path] is head-first: path[0] carries the
 * arrowhead and the arrow exits from the head towards [dir];
 * path.last() is the tail. Consecutive cells are orthogonally adjacent.
 *
 * [mechanic] 0 = standard, 1 = color-lock pair: two arrows sharing a
 * [colorGroup] exit together, and only when both exit paths are clear
 * (each one ignores its partner while checking).
 */
data class ArrowModel(
    val index: Int,
    val path: List<Cell>,
    val dir: Dir,
    val mechanic: Int = 0,
    val colorGroup: Int? = null,
    val isPartOfPattern: Boolean = false
) {
    val head: Cell get() = path.first()
    val isPaired: Boolean get() = colorGroup != null
}

/**
 * An isolated cell that deflects an exiting arrow. [type] 0..3 deflects
 * the exit path to that direction (same encoding as [Dir]); 4 is neutral
 * (consumed, no deflection). A dot is consumed the first time an exiting
 * arrow passes through it.
 */
data class OrphanDot(val cell: Cell, val type: Int) {
    val deflectTo: Dir? get() = if (type in 0..3) Dir.of(type) else null
}

data class Level(
    val number: Int,
    val gridSize: Int,
    val maskShape: Int,
    val difficultyIndex: Int,
    val name: String,
    val arrows: List<ArrowModel>,
    /** Raw stored solution indices. Byte-sized in the file, so entries can
     *  wrap for levels with >255 arrows; gameplay never relies on this. */
    val solutionOrder: List<Int>,
    /** Silhouette cells that belong to the board shape. */
    val mask: Set<Cell>,
    val orphanDots: List<OrphanDot>
) {
    val type: LevelType get() = levelTypeFor(number)
    val difficultyLabel: String
        get() = DIFFICULTY_LABELS[difficultyIndex.coerceIn(0, DIFFICULTY_LABELS.lastIndex)]

    companion object {
        val DIFFICULTY_LABELS =
            listOf("Tutorial", "Easy", "Medium", "Hard", "Expert", "Master", "Legend")
    }
}

/**
 * Level cadence: 1-3 tutorial, then a repeating 7-level cycle
 * [Normal, Normal, Normal, Boss, Normal, Normal, God].
 */
fun levelTypeFor(level: Int): LevelType {
    if (level <= 3) return LevelType.TUTORIAL
    return when ((level - 4) % 7 + 1) {
        4 -> LevelType.BOSS
        7 -> LevelType.GOD
        else -> LevelType.NORMAL
    }
}

/** Seconds on the clock, or 0 when the level is untimed (God >100, Boss >200). */
fun timerSecondsFor(levelNumber: Int, arrowCount: Int): Int = when {
    levelTypeFor(levelNumber) == LevelType.GOD && levelNumber > 100 -> {
        val base = (45.0 - (levelNumber - 100) * (20.0 / 400.0)).coerceIn(25.0, 45.0)
        val perArrow = (2.5 - (levelNumber - 100) * (1.0 / 400.0)).coerceIn(1.5, 2.5)
        (base + perArrow * arrowCount).roundToInt()
    }
    levelTypeFor(levelNumber) == LevelType.BOSS && levelNumber > 200 -> {
        val base = (40.0 - (levelNumber - 200) * (20.0 / 300.0)).coerceIn(20.0, 40.0)
        val perArrow = (2.2 - (levelNumber - 200) * (0.8 / 300.0)).coerceIn(1.4, 2.2)
        (base + perArrow * arrowCount).roundToInt()
    }
    else -> 0
}

/** 3 stars for a flawless clear, 2 after one lost life, otherwise 1. */
fun starsFor(livesLost: Int): Int = when {
    livesLost <= 0 -> 3
    livesLost == 1 -> 2
    else -> 1
}

/** Base 100 + 50 per remaining life + 200 Boss / 500 God bonus. Score only — coins are Economy's flat values. */
fun scoreFor(levelNumber: Int, livesRemaining: Int): Int =
    100 + 50 * livesRemaining + when (levelTypeFor(levelNumber)) {
        LevelType.BOSS -> 200
        LevelType.GOD -> 500
        else -> 0
    }

/**
 * Decoder for levels.bin ("LVLB" v2):
 *  - header 8B: magic, uint16 LE version, uint16 LE level count
 *  - index: count x uint32 LE offsets, relative to the data section start
 *  - per level: uint16 number, u8 grid, u8 maskShape, u8 difficulty,
 *    u8 nameLen + UTF-8 name, uint16 arrowCount, then per arrow
 *    (row, col, packed dir|mechanic<<2|pattern<<4, colorGroup 0xFF=null,
 *    stepCount, step direction bytes), uint16 solutionCount + u8 indices,
 *    mask bitmask ceil(grid^2/8) bytes MSB-first, uint16 dotCount +
 *    (row, col, type) triples.
 */
class LevelDecoder(private val bytes: ByteArray) {
    val levelCount: Int
    private val dataStart: Int

    init {
        require(bytes.size >= 8) { "levels.bin too small" }
        require(
            bytes[0] == 'L'.code.toByte() && bytes[1] == 'V'.code.toByte() &&
                bytes[2] == 'L'.code.toByte() && bytes[3] == 'B'.code.toByte()
        ) { "Invalid levels.bin: bad magic" }
        val version = u16(4)
        require(version == 2) { "Unsupported levels.bin version: $version" }
        levelCount = u16(6)
        dataStart = 8 + levelCount * 4
        require(bytes.size >= dataStart) { "levels.bin truncated in index table" }
    }

    private fun u8(pos: Int): Int = bytes[pos].toInt() and 0xFF
    private fun u16(pos: Int): Int = u8(pos) or (u8(pos + 1) shl 8)
    private fun u32(pos: Int): Long =
        u8(pos).toLong() or (u8(pos + 1).toLong() shl 8) or
            (u8(pos + 2).toLong() shl 16) or (u8(pos + 3).toLong() shl 24)

    /** Decode by 1-based level number, or null when out of range. */
    fun decode(levelNumber: Int): Level? {
        val idx = levelNumber - 1
        if (idx !in 0 until levelCount) return null
        var pos = dataStart + u32(8 + idx * 4).toInt()
        fun nextU8(): Int = u8(pos++)
        fun nextU16(): Int {
            val v = u16(pos); pos += 2; return v
        }

        val number = nextU16()
        val grid = nextU8()
        val maskShape = nextU8()
        val difficulty = nextU8()
        val nameLen = nextU8()
        val name = String(bytes, pos, nameLen, Charsets.UTF_8); pos += nameLen
        val arrowCount = nextU16()

        val arrows = ArrayList<ArrowModel>(arrowCount)
        repeat(arrowCount) { i ->
            val row = nextU8(); val col = nextU8()
            val packed = nextU8()
            val colorRaw = nextU8()
            val stepCount = nextU8()
            val path = ArrayList<Cell>(stepCount + 1)
            var cell = Cell(row, col)
            path += cell
            repeat(stepCount) {
                val d = Dir.of(nextU8())
                cell = Cell(cell.row + d.dr, cell.col + d.dc)
                path += cell
            }
            arrows += ArrowModel(
                index = i,
                path = path,
                dir = Dir.of(packed and 0x3),
                mechanic = (packed shr 2) and 0x3,
                colorGroup = if (colorRaw == 0xFF) null else colorRaw,
                isPartOfPattern = ((packed shr 4) and 0x1) == 1
            )
        }

        val solution = List(nextU16()) { nextU8() }

        val mask = HashSet<Cell>()
        val maskBytes = (grid * grid + 7) / 8
        for (bit in 0 until grid * grid) {
            if (u8(pos + (bit shr 3)) and (0x80 shr (bit and 7)) != 0) {
                mask += Cell(bit / grid, bit % grid)
            }
        }
        pos += maskBytes

        val dots = List(nextU16()) {
            val r = nextU8(); val c = nextU8(); val t = nextU8().coerceIn(0, 4)
            OrphanDot(Cell(r, c), t)
        }

        return Level(number, grid, maskShape, difficulty, name, arrows, solution, mask, dots)
    }

    fun decodeAll(): List<Level> = (1..levelCount).mapNotNull { decode(it) }
}

/** Result of tracing one arrow's exit route. */
data class ExitInfo(
    val blocked: Boolean,
    /** Orphan-dot cells the route passes through (consumed on exit). */
    val consumed: Set<Cell> = emptySet(),
    /** Cells the head travels through after leaving its start cell,
     *  ending with the first cell outside the grid. Empty when blocked. */
    val route: List<Cell> = emptyList()
)

/**
 * Pure exit / blocked / deadlock rules over a live board snapshot.
 * [remaining] holds indices of arrows still on the board; arrows in
 * [sliding] are already on their way out and no longer block others.
 * [dots] is the live orphan-dot map keyed by cell.
 */
object GameLogic {

    fun exitInfo(
        level: Level,
        remaining: Set<Int>,
        dots: Map<Cell, OrphanDot>,
        arrowIndex: Int,
        ignoreIndex: Int? = null,
        sliding: Set<Int> = emptySet()
    ): ExitInfo {
        val arrow = level.arrows[arrowIndex]
        val occupied = HashSet<Cell>()
        for (j in remaining) {
            if (j == arrowIndex || j == ignoreIndex || j in sliding) continue
            occupied.addAll(level.arrows[j].path)
        }
        var dir = arrow.dir
        var cell = Cell(arrow.head.row + dir.dr, arrow.head.col + dir.dc)
        val consumed = LinkedHashSet<Cell>()
        val route = ArrayList<Cell>()
        val visited = HashSet<Cell>()
        while (cell.row in 0 until level.gridSize && cell.col in 0 until level.gridSize) {
            if (!visited.add(cell)) return ExitInfo(blocked = true) // deflector loop
            route += cell
            val dot = dots[cell]
            if (dot != null) {
                consumed += cell
                dot.deflectTo?.let { dir = it }
            } else if (cell in occupied) {
                return ExitInfo(blocked = true)
            }
            cell = Cell(cell.row + dir.dr, cell.col + dir.dc)
        }
        route += cell // first cell outside the grid
        return ExitInfo(blocked = false, consumed = consumed, route = route)
    }

    /** The other remaining arrow sharing [arrowIndex]'s color group, if exactly one. */
    fun partnerOf(level: Level, remaining: Set<Int>, arrowIndex: Int): Int? {
        val group = level.arrows[arrowIndex].colorGroup ?: return null
        val members = remaining.filter { level.arrows[it].colorGroup == group }
        return if (members.size == 2) members.first { it != arrowIndex } else null
    }

    /**
     * What happens when [arrowIndex] is tapped: the list of arrows that
     * exit together (itself, plus its color partner when paired) with
     * their exit routes, or null when the tap is blocked. A pair exits
     * only if both paths are clear, each ignoring the other.
     */
    fun tapOutcome(
        level: Level,
        remaining: Set<Int>,
        dots: Map<Cell, OrphanDot>,
        arrowIndex: Int,
        sliding: Set<Int> = emptySet()
    ): List<Pair<Int, ExitInfo>>? {
        val partner = partnerOf(level, remaining, arrowIndex)
        if (partner == null) {
            val info = exitInfo(level, remaining, dots, arrowIndex, sliding = sliding)
            return if (info.blocked) null else listOf(arrowIndex to info)
        }
        val mine = exitInfo(level, remaining, dots, arrowIndex, ignoreIndex = partner, sliding = sliding)
        val theirs = exitInfo(level, remaining, dots, partner, ignoreIndex = arrowIndex, sliding = sliding)
        return if (mine.blocked || theirs.blocked) null
        else listOf(arrowIndex to mine, partner to theirs)
    }

    fun isBlocked(
        level: Level,
        remaining: Set<Int>,
        dots: Map<Cell, OrphanDot>,
        arrowIndex: Int,
        sliding: Set<Int> = emptySet()
    ): Boolean = tapOutcome(level, remaining, dots, arrowIndex, sliding) == null

    /** First arrow (or pair member) that can exit now — used for hints. */
    fun hint(
        level: Level,
        remaining: Set<Int>,
        dots: Map<Cell, OrphanDot>,
        sliding: Set<Int> = emptySet()
    ): Int? = remaining.sorted().firstOrNull {
        it !in sliding && tapOutcome(level, remaining, dots, it, sliding) != null
    }

    /** True when arrows remain but none of them (or their pairs) can exit. */
    fun isDeadlocked(
        level: Level,
        remaining: Set<Int>,
        dots: Map<Cell, OrphanDot>,
        sliding: Set<Int> = emptySet()
    ): Boolean {
        if (remaining.isEmpty() || sliding.isNotEmpty()) return false
        return hint(level, remaining, dots, sliding) == null
    }
}
