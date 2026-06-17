package com.jameshunter.twentyfortyeight.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    private val seed get() = Random(42)

    /** Build a state from up to 4 rows of 4 values (0 = empty). */
    private fun stateOf(vararg rows: IntArray): GameState {
        val tiles = ArrayList<Tile>()
        var id = 0
        for (r in rows.indices) for (c in rows[r].indices) {
            val v = rows[r][c]
            if (v > 0) { tiles.add(Tile(id, v, r, c)); id++ }
        }
        return GameState(tiles, score = 0, best = 0, status = GameStatus.PLAYING, nextId = id)
    }

    private fun List<Tile>.asGrid(): List<List<Int>> {
        val g = MutableList(GameState.SIZE) { MutableList(GameState.SIZE) { 0 } }
        forEach { g[it.row][it.col] = it.value }
        return g
    }

    /** The settled board excluding the freshly spawned tile (deterministic to assert on). */
    private fun MoveResult.mergedGrid() = settledState.tiles.filter { !it.isNew }.asGrid()

    @Test fun mergeLeftCombinesPair() {
        val r = GameEngine.move(stateOf(intArrayOf(2, 2, 0, 0)), Direction.LEFT, seed)
        assertTrue(r.changed)
        assertEquals(listOf(4, 0, 0, 0), r.mergedGrid()[0])
        assertEquals(4, r.settledState.score)
    }

    @Test fun mergeLeftMakesTwoPairsNotOne() {
        val r = GameEngine.move(stateOf(intArrayOf(2, 2, 2, 2)), Direction.LEFT, seed)
        assertEquals(listOf(4, 4, 0, 0), r.mergedGrid()[0])
        assertEquals(8, r.settledState.score)
    }

    @Test fun mergeLeftOnlyLeftmostPairOfThree() {
        val r = GameEngine.move(stateOf(intArrayOf(2, 2, 2, 0)), Direction.LEFT, seed)
        assertEquals(listOf(4, 2, 0, 0), r.mergedGrid()[0])
        assertEquals(4, r.settledState.score)
    }

    @Test fun slideWithoutMerge() {
        val r = GameEngine.move(stateOf(intArrayOf(0, 0, 0, 2)), Direction.LEFT, seed)
        assertTrue(r.changed)
        assertEquals(listOf(2, 0, 0, 0), r.mergedGrid()[0])
        assertEquals(0, r.settledState.score)
    }

    @Test fun noOpMoveDoesNotChangeOrSpawn() {
        val state = stateOf(intArrayOf(2, 4, 8, 16))
        val r = GameEngine.move(state, Direction.LEFT, seed)
        assertFalse(r.changed)
        assertEquals(state, r.settledState)
        assertEquals(state.tiles.size, r.settledState.tiles.size)
    }

    @Test fun mergeRightPacksToWall() {
        val r = GameEngine.move(stateOf(intArrayOf(2, 2, 0, 0)), Direction.RIGHT, seed)
        assertEquals(listOf(0, 0, 0, 4), r.mergedGrid()[0])
    }

    @Test fun mergeUpCombinesColumn() {
        val r = GameEngine.move(
            stateOf(
                intArrayOf(2, 0, 0, 0),
                intArrayOf(2, 0, 0, 0),
            ),
            Direction.UP, seed,
        )
        val col0 = r.mergedGrid().map { it[0] }
        assertEquals(listOf(4, 0, 0, 0), col0)
    }

    @Test fun changedMoveSpawnsExactlyOneNewTile() {
        val r = GameEngine.move(stateOf(intArrayOf(2, 2, 0, 0)), Direction.LEFT, seed)
        assertEquals(2, r.settledState.tiles.size) // 1 survivor + 1 spawn
        assertEquals(1, r.settledState.tiles.count { it.isNew })
    }

    @Test fun reachingTargetSetsWon() {
        val r = GameEngine.move(stateOf(intArrayOf(1024, 1024, 0, 0)), Direction.LEFT, seed)
        assertEquals(GameStatus.WON, r.settledState.status)
    }

    @Test fun keptPlayingSuppressesWin() {
        val base = stateOf(intArrayOf(1024, 1024, 0, 0)).copy(keptPlaying = true)
        val r = GameEngine.move(base, Direction.LEFT, seed)
        assertEquals(GameStatus.PLAYING, r.settledState.status)
    }

    @Test fun lockedBoardHasNoMoves() {
        val locked = stateOf(
            intArrayOf(2, 4, 2, 4),
            intArrayOf(4, 2, 4, 2),
            intArrayOf(2, 4, 2, 4),
            intArrayOf(4, 2, 4, 2),
        )
        assertFalse(GameEngine.hasAvailableMoves(locked.tiles))
        assertFalse(GameEngine.move(locked, Direction.LEFT, seed).changed)
    }

    @Test fun adjacentEqualMeansMovesAvailable() {
        val tiles = stateOf(
            intArrayOf(2, 2, 2, 4),
            intArrayOf(4, 2, 4, 2),
            intArrayOf(2, 4, 2, 4),
            intArrayOf(4, 2, 4, 2),
        ).tiles
        assertTrue(GameEngine.hasAvailableMoves(tiles))
    }

    @Test fun fromBoardLockedIsLost() {
        val values = listOf(
            2, 4, 2, 4,
            4, 2, 4, 2,
            2, 4, 2, 4,
            4, 2, 4, 2,
        )
        val s = GameEngine.fromBoard(values, score = 120, best = 200, keptPlaying = false)
        assertEquals(GameStatus.LOST, s.status)
        assertEquals(120, s.score)
        assertEquals(200, s.best)
        assertEquals(16, s.tiles.size)
    }

    @Test fun bestScoreIsMonotonic() {
        val highBest = stateOf(intArrayOf(2, 2, 0, 0)).copy(best = 1000)
        val r = GameEngine.move(highBest, Direction.LEFT, seed)
        assertEquals(4, r.settledState.score)
        assertEquals(1000, r.settledState.best) // not lowered
    }

    @Test fun newGameStartsWithTwoTiles() {
        val s = GameEngine.newGame(best = 0, random = seed)
        assertEquals(2, s.tiles.size)
        assertEquals(GameStatus.PLAYING, s.status)
        assertTrue(s.tiles.all { it.value == 2 || it.value == 4 })
    }
}
