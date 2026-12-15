package com.example.engine

import kotlin.random.Random

data class GeneratedLevel(
    val levelNumber: Int,
    val mode: GameMode,
    val rows: Int,
    val cols: Int,
    val initialGrid: List<List<Int>>,
    val solvedGrid: List<List<Int>>,
    val silhouette: SilhouetteMilestone?
)

/**
 * Deterministic, symmetric Connect Mode & guaranteed-solvable Break Mode level generator.
 */
object LevelGenerator {

    fun generate(
        levelNumber: Int,
        mode: GameMode,
        shuffleSalt: Long = 0L
    ): GeneratedLevel {
        val safeLevel = levelNumber.coerceAtLeast(1)
        val baseSeed = safeLevel.toLong() * 9973L + mode.salt
        val structureRng = Random(baseSeed)
        val scrambleRng = Random(baseSeed xor (shuffleSalt * 31337L + 0x517CC1B727220A95L))

        return when (mode) {
            GameMode.CONNECT -> generateConnectLevel(safeLevel, structureRng, scrambleRng)
            GameMode.BREAK -> generateBreakLevel(safeLevel, structureRng, scrambleRng)
        }
    }

    /**
     * Generates today's shared offline Daily Zen puzzle from a YYYYMMDD date key.
     * Alternates between a curated symmetric silhouette and a 6x6 sacred mandala.
     */
    fun generateDaily(dateKey: Int, shuffleSalt: Long = 0L): GeneratedLevel {
        val baseSeed = dateKey.toLong() * 2654435761L xor 0x4C554D41L
        val structureRng = Random(baseSeed)
        val scrambleRng = Random(baseSeed xor (shuffleSalt * 31337L + 0x7F4A7C15L))
        val silhouette = SilhouetteCatalog.forDailySeed(dateKey)
        return generateConnectLevelWithSilhouette(
            levelNumber = dateKey,
            forcedSilhouette = silhouette,
            structureRng = structureRng,
            scrambleRng = scrambleRng
        )
    }

    private fun generateConnectLevel(
        levelNumber: Int,
        structureRng: Random,
        scrambleRng: Random
    ): GeneratedLevel {
        val silhouette = SilhouetteCatalog.forLevel(levelNumber, GameMode.CONNECT)
        return generateConnectLevelWithSilhouette(
            levelNumber = levelNumber,
            forcedSilhouette = silhouette,
            structureRng = structureRng,
            scrambleRng = scrambleRng
        )
    }

    private fun generateConnectLevelWithSilhouette(
        levelNumber: Int,
        forcedSilhouette: SilhouetteMilestone?,
        structureRng: Random,
        scrambleRng: Random
    ): GeneratedLevel {
        val silhouette = forcedSilhouette
        val activeMask: List<List<Boolean>>
        val rows: Int
        val cols: Int

        if (silhouette != null) {
            rows = silhouette.rows
            cols = silhouette.cols
            activeMask = silhouette.activeMask
        } else {
            val dims = proceduralDimensions(levelNumber)
            rows = dims.first
            cols = dims.second
            activeMask = buildSymmetricMandalaMask(rows, cols, levelNumber, structureRng)
        }

        val solved = Array(rows) { IntArray(cols) }
        val halfCols = (cols + 1) / 2
        val edgeProbability = when {
            silhouette != null -> 0.58
            levelNumber == 1 -> 0.65
            levelNumber <= 5 -> 0.58
            else -> 0.54
        }

        // 1. Symmetrically spawn horizontal and vertical shared edges on the left half + mirror.
        for (r in 0 until rows) {
            for (c in 0 until halfCols) {
                if (!activeMask[r][c]) continue
                val mirrorC = cols - 1 - c

                // Right neighbor edge
                if (c + 1 < cols && activeMask[r][c + 1]) {
                    val isCenterCrossing = (c + 1 == mirrorC)
                    if (isCenterCrossing) {
                        if (structureRng.nextDouble() < edgeProbability) {
                            addSymmetricEdge(solved, r, c, r, c + 1, cols)
                        }
                    } else if (c + 1 < halfCols || (cols % 2 == 1 && c + 1 == halfCols - 1)) {
                        if (structureRng.nextDouble() < edgeProbability) {
                            addSymmetricEdge(solved, r, c, r, c + 1, cols)
                        }
                    }
                }

                // Bottom neighbor edge
                if (r + 1 < rows && activeMask[r + 1][c]) {
                    if (structureRng.nextDouble() < edgeProbability) {
                        addSymmetricEdge(solved, r, c, r + 1, c, cols)
                    }
                }
            }
        }

        // 2. Guarantee every active cell has at least one edge to an adjacent active neighbor
        // so silhouettes stay unmistakable and no active cell disappears.
        for (r in 0 until rows) {
            for (c in 0 until halfCols) {
                if (!activeMask[r][c] || solved[r][c] != TileBitmask.EMPTY) continue
                val neighbors = activeNeighbors(activeMask, r, c)
                if (neighbors.isNotEmpty()) {
                    val isolatedNeighbor = neighbors.firstOrNull { (nr, nc) ->
                        solved[nr][nc] == TileBitmask.EMPTY
                    }
                    val (nr, nc) = isolatedNeighbor ?: neighbors[structureRng.nextInt(neighbors.size)]
                    addSymmetricEdge(solved, r, c, nr, nc, cols)
                }
            }
        }

        // 3. Ensure at least two rotatable tiles exist (avoid all-15 cross grids).
        val rotatableCoords = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (TileBitmask.isRotatable(solved[r][c])) {
                    rotatableCoords.add(r to c)
                }
            }
        }
        if (rotatableCoords.isEmpty()) {
            // Remove one symmetric edge to break any all-15 grid
            outer@ for (r in 0 until rows) {
                for (c in 0 until halfCols) {
                    if ((solved[r][c] and TileBitmask.RIGHT) != 0 && c + 1 < cols) {
                        removeSymmetricEdge(solved, r, c, r, c + 1, cols)
                        break@outer
                    }
                    if ((solved[r][c] and TileBitmask.BOTTOM) != 0 && r + 1 < rows) {
                        removeSymmetricEdge(solved, r, c, r + 1, c, cols)
                        break@outer
                    }
                }
            }
        }

        val solvedList = solved.map { it.toList() }
        val scrambled = scrambleConnectGrid(solvedList, scrambleRng)

        return GeneratedLevel(
            levelNumber = levelNumber,
            mode = GameMode.CONNECT,
            rows = rows,
            cols = cols,
            initialGrid = scrambled,
            solvedGrid = solvedList,
            silhouette = silhouette
        )
    }

    private fun generateBreakLevel(
        levelNumber: Int,
        structureRng: Random,
        scrambleRng: Random
    ): GeneratedLevel {
        val (rows, cols) = breakDimensions(levelNumber)
        val solved = Array(rows) { IntArray(cols) }

        // 1. Construct a guaranteed-valid Break Mode solution (zero touching opposite edges).
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                // Leave occasional breathing space on larger grids
                val skipChance = if (rows >= 5 && cols >= 5) 0.14 else 0.0
                if (structureRng.nextDouble() < skipChance) {
                    solved[r][c] = TileBitmask.EMPTY
                    continue
                }

                var forbidden = 0
                if (r > 0 && (solved[r - 1][c] and TileBitmask.BOTTOM) != 0) {
                    forbidden = forbidden or TileBitmask.TOP
                }
                if (c > 0 && (solved[r][c - 1] and TileBitmask.RIGHT) != 0) {
                    forbidden = forbidden or TileBitmask.LEFT
                }

                val allowed = TileBitmask.DIRECTIONS.filter { (it and forbidden) == 0 }
                // RIGHT and BOTTOM are always allowed, so allowed.size >= 2.
                val stubCount = when {
                    allowed.size >= 3 && levelNumber >= 6 && structureRng.nextDouble() < 0.18 -> 3
                    structureRng.nextDouble() < 0.58 -> 2
                    else -> 1
                }.coerceAtMost(allowed.size)

                val chosen = allowed.shuffled(structureRng).take(stubCount)
                var mask = 0
                for (dir in chosen) {
                    mask = mask or dir
                }
                solved[r][c] = mask
            }
        }

        // Ensure enough non-empty adjacent pairs exist so we can guarantee >= 2 collisions.
        if (countAdjacentNonEmptyPairs(solved) < 2) {
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (solved[r][c] == TileBitmask.EMPTY) {
                        var forbidden = 0
                        if (r > 0 && (solved[r - 1][c] and TileBitmask.BOTTOM) != 0) {
                            forbidden = forbidden or TileBitmask.TOP
                        }
                        if (c > 0 && (solved[r][c - 1] and TileBitmask.RIGHT) != 0) {
                            forbidden = forbidden or TileBitmask.LEFT
                        }
                        if (r + 1 < rows && (solved[r + 1][c] and TileBitmask.TOP) != 0) {
                            forbidden = forbidden or TileBitmask.BOTTOM
                        }
                        if (c + 1 < cols && (solved[r][c + 1] and TileBitmask.LEFT) != 0) {
                            forbidden = forbidden or TileBitmask.RIGHT
                        }
                        val allowed = TileBitmask.DIRECTIONS.filter { (it and forbidden) == 0 }
                        if (allowed.isNotEmpty()) {
                            solved[r][c] = allowed.first()
                        }
                    }
                }
            }
        }

        val solvedList = solved.map { it.toList() }
        val scrambled = scrambleBreakGrid(solvedList, scrambleRng)

        return GeneratedLevel(
            levelNumber = levelNumber,
            mode = GameMode.BREAK,
            rows = rows,
            cols = cols,
            initialGrid = scrambled,
            solvedGrid = solvedList,
            silhouette = null
        )
    }

    private fun scrambleConnectGrid(
        solved: List<List<Int>>,
        rng: Random
    ): List<List<Int>> {
        val rows = solved.size
        val cols = solved[0].size
        val grid = Array(rows) { r -> IntArray(cols) { c -> solved[r][c] } }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val mask = grid[r][c]
                if (!TileBitmask.isRotatable(mask)) continue
                val steps = if (TileBitmask.isStraight(mask)) {
                    // Straight pipes only change on odd steps (1 or 3); mix 1, 2, 3 with bias to rotate
                    if (rng.nextDouble() < 0.75) 1 else 2
                } else {
                    rng.nextInt(1, 4)
                }
                grid[r][c] = TileBitmask.rotateSteps(mask, steps)
            }
        }

        // Scramble guard: never return an already-solved board
        if (TileBitmask.evaluateBoard(grid.map { it.toList() }, GameMode.CONNECT).isSolved) {
            forceScrambleOneConnectTile(grid)
        }

        return grid.map { it.toList() }
    }

    private fun forceScrambleOneConnectTile(grid: Array<IntArray>) {
        for (r in grid.indices) {
            for (c in grid[r].indices) {
                val mask = grid[r][c]
                if (TileBitmask.isRotatable(mask)) {
                    grid[r][c] = TileBitmask.rotateCW(mask)
                    if (!TileBitmask.evaluateBoard(grid.map { it.toList() }, GameMode.CONNECT).isSolved) {
                        return
                    }
                }
            }
        }
    }

    private fun scrambleBreakGrid(
        solved: List<List<Int>>,
        rng: Random
    ): List<List<Int>> {
        val rows = solved.size
        val cols = solved[0].size
        val grid = Array(rows) { r -> IntArray(cols) { c -> solved[r][c] } }

        // Initial random rotations
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val mask = grid[r][c]
                if (TileBitmask.isRotatable(mask)) {
                    grid[r][c] = TileBitmask.rotateSteps(mask, rng.nextInt(1, 4))
                }
            }
        }

        // Ensure at least 2 collision pairs exist (never already solved!)
        var attempts = 0
        while (TileBitmask.evaluateBoard(grid.map { it.toList() }, GameMode.BREAK).connectedPairs < 2 && attempts < 24) {
            attempts++
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (TileBitmask.evaluateBoard(grid.map { it.toList() }, GameMode.BREAK).connectedPairs >= 2) {
                        return grid.map { it.toList() }
                    }
                    val mask = grid[r][c]
                    if (!TileBitmask.isRotatable(mask)) continue

                    // Try forcing a collision with right neighbor
                    if (c + 1 < cols && TileBitmask.isRotatable(grid[r][c + 1])) {
                        val rightMask = grid[r][c + 1]
                        val aRotated = rotateToContain(mask, TileBitmask.RIGHT)
                        val bRotated = rotateToContain(rightMask, TileBitmask.LEFT)
                        if (aRotated != null && bRotated != null) {
                            grid[r][c] = aRotated
                            grid[r][c + 1] = bRotated
                            continue
                        }
                    }

                    // Try forcing a collision with bottom neighbor
                    if (r + 1 < rows && TileBitmask.isRotatable(grid[r + 1][c])) {
                        val bottomMask = grid[r + 1][c]
                        val aRotated = rotateToContain(mask, TileBitmask.BOTTOM)
                        val bRotated = rotateToContain(bottomMask, TileBitmask.TOP)
                        if (aRotated != null && bRotated != null) {
                            grid[r][c] = aRotated
                            grid[r + 1][c] = bRotated
                        }
                    }
                }
            }
        }

        return grid.map { it.toList() }
    }

    private fun rotateToContain(mask: Int, requiredDirection: Int): Int? {
        var current = mask
        repeat(4) {
            if ((current and requiredDirection) != 0) return current
            current = TileBitmask.rotateCW(current)
        }
        return null
    }

    private fun addSymmetricEdge(
        grid: Array<IntArray>,
        r1: Int,
        c1: Int,
        r2: Int,
        c2: Int,
        cols: Int
    ) {
        addSingleEdge(grid, r1, c1, r2, c2)
        val mc1 = cols - 1 - c1
        val mc2 = cols - 1 - c2
        addSingleEdge(grid, r1, mc1, r2, mc2)
    }

    private fun addSingleEdge(grid: Array<IntArray>, r1: Int, c1: Int, r2: Int, c2: Int) {
        when {
            r2 == r1 && c2 == c1 + 1 -> {
                grid[r1][c1] = grid[r1][c1] or TileBitmask.RIGHT
                grid[r2][c2] = grid[r2][c2] or TileBitmask.LEFT
            }
            r2 == r1 && c2 == c1 - 1 -> {
                grid[r1][c1] = grid[r1][c1] or TileBitmask.LEFT
                grid[r2][c2] = grid[r2][c2] or TileBitmask.RIGHT
            }
            r2 == r1 + 1 && c2 == c1 -> {
                grid[r1][c1] = grid[r1][c1] or TileBitmask.BOTTOM
                grid[r2][c2] = grid[r2][c2] or TileBitmask.TOP
            }
            r2 == r1 - 1 && c2 == c1 -> {
                grid[r1][c1] = grid[r1][c1] or TileBitmask.TOP
                grid[r2][c2] = grid[r2][c2] or TileBitmask.BOTTOM
            }
        }
    }

    private fun removeSymmetricEdge(
        grid: Array<IntArray>,
        r1: Int,
        c1: Int,
        r2: Int,
        c2: Int,
        cols: Int
    ) {
        removeSingleEdge(grid, r1, c1, r2, c2)
        removeSingleEdge(grid, r1, cols - 1 - c1, r2, cols - 1 - c2)
    }

    private fun removeSingleEdge(grid: Array<IntArray>, r1: Int, c1: Int, r2: Int, c2: Int) {
        when {
            r2 == r1 && c2 == c1 + 1 -> {
                grid[r1][c1] = grid[r1][c1] and TileBitmask.RIGHT.inv()
                grid[r2][c2] = grid[r2][c2] and TileBitmask.LEFT.inv()
            }
            r2 == r1 && c2 == c1 - 1 -> {
                grid[r1][c1] = grid[r1][c1] and TileBitmask.LEFT.inv()
                grid[r2][c2] = grid[r2][c2] and TileBitmask.RIGHT.inv()
            }
            r2 == r1 + 1 && c2 == c1 -> {
                grid[r1][c1] = grid[r1][c1] and TileBitmask.BOTTOM.inv()
                grid[r2][c2] = grid[r2][c2] and TileBitmask.TOP.inv()
            }
            r2 == r1 - 1 && c2 == c1 -> {
                grid[r1][c1] = grid[r1][c1] and TileBitmask.TOP.inv()
                grid[r2][c2] = grid[r2][c2] and TileBitmask.BOTTOM.inv()
            }
        }
    }

    private fun activeNeighbors(
        mask: List<List<Boolean>>,
        r: Int,
        c: Int
    ): List<Pair<Int, Int>> {
        val rows = mask.size
        val cols = mask[0].size
        val result = mutableListOf<Pair<Int, Int>>()
        if (r > 0 && mask[r - 1][c]) result.add(r - 1 to c)
        if (c + 1 < cols && mask[r][c + 1]) result.add(r to c + 1)
        if (r + 1 < rows && mask[r + 1][c]) result.add(r + 1 to c)
        if (c > 0 && mask[r][c - 1]) result.add(r to c - 1)
        return result
    }

    private fun countAdjacentNonEmptyPairs(grid: Array<IntArray>): Int {
        var count = 0
        for (r in grid.indices) {
            for (c in grid[r].indices) {
                if (grid[r][c] == TileBitmask.EMPTY) continue
                if (c + 1 < grid[r].size && grid[r][c + 1] != TileBitmask.EMPTY) count++
                if (r + 1 < grid.size && grid[r + 1][c] != TileBitmask.EMPTY) count++
            }
        }
        return count
    }

    private fun proceduralDimensions(levelNumber: Int): Pair<Int, Int> = when {
        levelNumber <= 1 -> 3 to 3
        levelNumber <= 3 -> 4 to 4
        levelNumber <= 5 -> 5 to 5
        levelNumber <= 7 -> 6 to 5
        levelNumber <= 10 -> 6 to 6
        levelNumber <= 14 -> 6 to 6
        levelNumber % 2 == 0 -> 7 to 6
        else -> 7 to 7
    }

    private fun breakDimensions(levelNumber: Int): Pair<Int, Int> = when {
        levelNumber <= 1 -> 3 to 3
        levelNumber <= 3 -> 4 to 4
        levelNumber <= 6 -> 5 to 5
        levelNumber <= 10 -> 6 to 5
        else -> 6 to 6
    }

    private fun buildSymmetricMandalaMask(
        rows: Int,
        cols: Int,
        levelNumber: Int,
        rng: Random
    ): List<List<Boolean>> {
        val mask = Array(rows) { BooleanArray(cols) { true } }
        // On larger procedural mandalas, trim corners symmetrically for an intentional jewel/diamond feel
        if (rows >= 5 && cols >= 5 && levelNumber >= 5) {
            val style = rng.nextInt(3)
            when (style) {
                0 -> {
                    // Trimmed outer corners
                    mask[0][0] = false
                    mask[0][cols - 1] = false
                    mask[rows - 1][0] = false
                    mask[rows - 1][cols - 1] = false
                }
                1 -> {
                    // Subtle top-corner bevel
                    mask[0][0] = false
                    mask[0][cols - 1] = false
                }
                else -> {
                    // Full mandala canvas
                }
            }
        }
        return mask.map { it.toList() }
    }
}
