package com.example.engine

/**
 * 4-bit tile edge encoding and board validation for LumaLoop.
 *
 * Bit 0 (1): TOP
 * Bit 1 (2): RIGHT
 * Bit 2 (4): BOTTOM
 * Bit 3 (8): LEFT
 */
object TileBitmask {
    const val EMPTY = 0
    const val TOP = 1
    const val RIGHT = 2
    const val BOTTOM = 4
    const val LEFT = 8
    const val ALL = 15

    val DIRECTIONS = intArrayOf(TOP, RIGHT, BOTTOM, LEFT)

    /**
     * Rotates a 4-bit tile bitmask 90 degrees clockwise.
     */
    fun rotateCW(mask: Int): Int = ((mask shl 1) and 15) or ((mask and 8) ushr 3)

    /**
     * Rotates a 4-bit tile bitmask clockwise by [steps] quarter turns.
     */
    fun rotateSteps(mask: Int, steps: Int): Int {
        var current = mask and ALL
        val normalized = ((steps % 4) + 4) % 4
        repeat(normalized) {
            current = rotateCW(current)
        }
        return current
    }

    /**
     * Mirrors a 4-bit bitmask across the vertical axis (swapping LEFT and RIGHT).
     */
    fun mirrorHorizontal(mask: Int): Int {
        var result = mask and (TOP or BOTTOM)
        if ((mask and RIGHT) != 0) result = result or LEFT
        if ((mask and LEFT) != 0) result = result or RIGHT
        return result
    }

    /**
     * Returns true if rotating this tile changes its visual/logical state.
     */
    fun isRotatable(mask: Int): Boolean = mask != EMPTY && mask != ALL

    /**
     * Counts how many edges are active in the given bitmask (0..4).
     */
    fun edgeCount(mask: Int): Int = Integer.bitCount(mask and ALL)

    /**
     * Returns true if [mask] is a straight pipe (TOP|BOTTOM or RIGHT|LEFT).
     */
    fun isStraight(mask: Int): Boolean = mask == (TOP or BOTTOM) || mask == (RIGHT or LEFT)

    /**
     * Returns true if [mask] is a 90-degree corner (2 adjacent edges).
     */
    fun isCorner(mask: Int): Boolean =
        mask == (TOP or RIGHT) ||
            mask == (RIGHT or BOTTOM) ||
            mask == (BOTTOM or LEFT) ||
            mask == (LEFT or TOP)

    /**
     * Evaluates the full grid according to the active [mode].
     */
    fun evaluateBoard(grid: List<List<Int>>, mode: GameMode): BoardEvaluation {
        val rows = grid.size
        if (rows == 0) return BoardEvaluation(0, 0, 0, false)
        val cols = grid[0].size
        var totalEdges = 0
        var matchedEdges = 0

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val mask = grid[r][c]
                if (mask == EMPTY) continue

                if ((mask and TOP) != 0) {
                    totalEdges++
                    if (r > 0 && (grid[r - 1][c] and BOTTOM) != 0) matchedEdges++
                }
                if ((mask and RIGHT) != 0) {
                    totalEdges++
                    if (c + 1 < cols && (grid[r][c + 1] and LEFT) != 0) matchedEdges++
                }
                if ((mask and BOTTOM) != 0) {
                    totalEdges++
                    if (r + 1 < rows && (grid[r + 1][c] and TOP) != 0) matchedEdges++
                }
                if ((mask and LEFT) != 0) {
                    totalEdges++
                    if (c > 0 && (grid[r][c - 1] and RIGHT) != 0) matchedEdges++
                }
            }
        }

        val connectedPairs = matchedEdges / 2
        val isSolved = when (mode) {
            GameMode.CONNECT -> totalEdges > 0 && matchedEdges == totalEdges
            GameMode.BREAK -> totalEdges > 0 && matchedEdges == 0
        }

        return BoardEvaluation(
            totalEdges = totalEdges,
            matchedEdges = matchedEdges,
            connectedPairs = connectedPairs,
            isSolved = isSolved
        )
    }

    /**
     * Returns true if a specific cell's edge [direction] is currently connected to its neighbor.
     */
    fun isEdgeMatched(grid: List<List<Int>>, row: Int, col: Int, direction: Int): Boolean {
        val rows = grid.size
        if (rows == 0) return false
        val cols = grid[0].size
        val mask = grid[row][col]
        if ((mask and direction) == 0) return false
        return when (direction) {
            TOP -> row > 0 && (grid[row - 1][col] and BOTTOM) != 0
            RIGHT -> col + 1 < cols && (grid[row][col + 1] and LEFT) != 0
            BOTTOM -> row + 1 < rows && (grid[row + 1][col] and TOP) != 0
            LEFT -> col > 0 && (grid[row][col - 1] and RIGHT) != 0
            else -> false
        }
    }
}

enum class GameMode(val key: String, val salt: Long) {
    CONNECT("connect", 101L),
    BREAK("break", 7919L);

    companion object {
        fun fromKey(key: String?): GameMode =
            entries.firstOrNull { it.key == key } ?: CONNECT
    }
}

data class BoardEvaluation(
    val totalEdges: Int,
    val matchedEdges: Int,
    val connectedPairs: Int,
    val isSolved: Boolean
)
