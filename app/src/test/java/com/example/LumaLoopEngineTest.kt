package com.example

import com.example.engine.GameMode
import com.example.engine.LevelGenerator
import com.example.engine.SilhouetteCatalog
import com.example.engine.TileBitmask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LumaLoopEngineTest {

    @Test
    fun rotateCW_mapsCardinalBitsAndReturnsAfterFourTurns() {
        assertEquals(TileBitmask.RIGHT, TileBitmask.rotateCW(TileBitmask.TOP))
        assertEquals(TileBitmask.BOTTOM, TileBitmask.rotateCW(TileBitmask.RIGHT))
        assertEquals(TileBitmask.LEFT, TileBitmask.rotateCW(TileBitmask.BOTTOM))
        assertEquals(TileBitmask.TOP, TileBitmask.rotateCW(TileBitmask.LEFT))
        assertEquals(TileBitmask.EMPTY, TileBitmask.rotateCW(TileBitmask.EMPTY))
        assertEquals(TileBitmask.ALL, TileBitmask.rotateCW(TileBitmask.ALL))

        for (mask in 0..15) {
            assertEquals(mask, TileBitmask.rotateSteps(mask, 4))
            // Undo (3 CW steps) reverses a single CW step
            assertEquals(mask, TileBitmask.rotateSteps(TileBitmask.rotateCW(mask), 3))
        }
    }

    @Test
    fun connectMode_levels1To40_areDeterministicSymmetricSolvableAndScrambled() {
        for (level in 1..40) {
            val generated = LevelGenerator.generate(level, GameMode.CONNECT)
            val generatedAgain = LevelGenerator.generate(level, GameMode.CONNECT)

            assertEquals("Level $level should be deterministic", generated.initialGrid, generatedAgain.initialGrid)
            assertEquals("Level $level solvedGrid should be deterministic", generated.solvedGrid, generatedAgain.solvedGrid)

            val solvedEval = TileBitmask.evaluateBoard(generated.solvedGrid, GameMode.CONNECT)
            assertTrue("Level $level solvedGrid must satisfy Connect win condition", solvedEval.isSolved)

            val initialEval = TileBitmask.evaluateBoard(generated.initialGrid, GameMode.CONNECT)
            assertFalse("Level $level initialGrid must not start already solved", initialEval.isSolved)

            for (r in 0 until generated.rows) {
                for (c in 0 until generated.cols) {
                    val s = generated.solvedGrid[r][c]
                    val i = generated.initialGrid[r][c]
                    assertTrue(
                        "Level $level tile ($r,$c) initial mask $i must be a rotation of solved mask $s",
                        isRotationOf(i, s)
                    )
                    val mirrored = TileBitmask.mirrorHorizontal(s)
                    assertEquals(
                        "Level $level solvedGrid should be horizontally symmetric at ($r,$c)",
                        mirrored,
                        generated.solvedGrid[r][generated.cols - 1 - c]
                    )
                }
            }
        }
    }

    @Test
    fun silhouetteMilestones_all10Levels_populateEveryActiveCell() {
        val expectedLevels = listOf(2, 4, 6, 8, 10, 12, 14, 16, 18, 20)
        assertEquals(10, SilhouetteCatalog.milestones.size)

        for (level in expectedLevels) {
            val generated = LevelGenerator.generate(level, GameMode.CONNECT)
            val milestone = generated.silhouette
            assertNotNull("Level $level must be a silhouette milestone", milestone)
            milestone!!
            assertEquals(milestone.rows, generated.rows)
            assertEquals(milestone.cols, generated.cols)

            for (r in 0 until milestone.rows) {
                for (c in 0 until milestone.cols) {
                    val mask = generated.solvedGrid[r][c]
                    if (milestone.activeMask[r][c]) {
                        assertTrue(
                            "Silhouette ${milestone.id} active cell ($r,$c) must have at least one edge",
                            mask != TileBitmask.EMPTY
                        )
                    } else {
                        assertEquals(
                            "Silhouette ${milestone.id} inactive cell ($r,$c) must be empty",
                            TileBitmask.EMPTY,
                            mask
                        )
                    }
                }
            }
        }
    }

    @Test
    fun dailyZen_30ConsecutiveDays_areDeterministicSolvableAndScrambled() {
        for (dayOffset in 0 until 30) {
            val dateKey = 20261201 + dayOffset
            val daily = LevelGenerator.generateDaily(dateKey)
            val dailyAgain = LevelGenerator.generateDaily(dateKey)

            assertEquals(daily.initialGrid, dailyAgain.initialGrid)
            assertNotNull(daily.silhouette)
            assertTrue(TileBitmask.evaluateBoard(daily.solvedGrid, GameMode.CONNECT).isSolved)
            assertFalse(TileBitmask.evaluateBoard(daily.initialGrid, GameMode.CONNECT).isSolved)
        }
    }

    @Test
    fun breakMode_levels1To40_areNeverAlreadySolvedAndAlwaysSolvable() {
        for (level in 1..40) {
            val generated = LevelGenerator.generate(level, GameMode.BREAK)

            val solvedEval = TileBitmask.evaluateBoard(generated.solvedGrid, GameMode.BREAK)
            assertTrue("Break Level $level solvedGrid must have zero collisions", solvedEval.isSolved)
            assertEquals(0, solvedEval.matchedEdges)

            val initialEval = TileBitmask.evaluateBoard(generated.initialGrid, GameMode.BREAK)
            assertFalse("Break Level $level initialGrid must not start already solved", initialEval.isSolved)
            assertTrue(
                "Break Level $level must have at least 2 collision pairs, found ${initialEval.connectedPairs}",
                initialEval.connectedPairs >= 2
            )

            for (r in 0 until generated.rows) {
                for (c in 0 until generated.cols) {
                    assertTrue(
                        "Break Level $level tile ($r,$c) must be a valid rotation of solved tile",
                        isRotationOf(generated.initialGrid[r][c], generated.solvedGrid[r][c])
                    )
                }
            }
        }
    }

    private fun isRotationOf(a: Int, b: Int): Boolean {
        for (step in 0..3) {
            if (TileBitmask.rotateSteps(b, step) == a) return true
        }
        return false
    }
}
