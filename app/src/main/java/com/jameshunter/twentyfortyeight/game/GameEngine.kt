package com.jameshunter.twentyfortyeight.game

import kotlin.random.Random

/** Result of attempting a move. */
data class MoveResult(
    /** True if the board actually changed (otherwise nothing is spawned and state is untouched). */
    val changed: Boolean,
    /**
     * Phase A of the animation: every pre-move tile placed at its destination cell, still showing
     * its original value. Both halves of a merge point at the same cell so they slide together.
     */
    val slideTiles: List<Tile>,
    /**
     * Phase B: the collapsed board — merge survivors with doubled values ([Tile.isMerged]) plus the
     * one freshly spawned tile ([Tile.isNew]) — and the updated score/best/status.
     */
    val settledState: GameState,
)

/**
 * Pure, deterministic 2048 logic. No Android imports, so it is fully unit-testable on the JVM.
 * Randomness is injected so tests can seed it.
 */
object GameEngine {

    private val SIZE get() = GameState.SIZE

    fun newGame(best: Int, random: Random = Random.Default): GameState {
        val tiles = ArrayList<Tile>(2)
        var nextId = 0
        repeat(2) {
            spawn(tiles, nextId, random)?.let { tiles.add(it); nextId++ }
        }
        return GameState(
            tiles = tiles,
            score = 0,
            best = best,
            status = GameStatus.PLAYING,
            nextId = nextId,
            keptPlaying = false,
        )
    }

    /** Player dismissed the win overlay and chose to continue past 2048. */
    fun keepPlaying(state: GameState): GameState =
        state.copy(status = GameStatus.PLAYING, keptPlaying = true)

    fun move(state: GameState, dir: Direction, random: Random = Random.Default): MoveResult {
        val grid = state.tiles.associateBy { it.row to it.col }
        val slideTo = HashMap<Int, Pair<Int, Int>>(state.tiles.size * 2)
        val settled = ArrayList<Tile>(state.tiles.size)
        var gained = 0

        for (line in 0 until SIZE) {
            val cells = linePositions(dir, line)
            val lineTiles = cells.mapNotNull { grid[it] } // tiles in travel order, wall first
            var i = 0
            var slot = 0
            while (i < lineTiles.size) {
                val a = lineTiles[i]
                val target = cells[slot]
                if (i + 1 < lineTiles.size && lineTiles[i + 1].value == a.value) {
                    // Merge a + b into one survivor (a keeps its id) with doubled value.
                    val b = lineTiles[i + 1]
                    slideTo[a.id] = target
                    slideTo[b.id] = target
                    val merged = a.value * 2
                    gained += merged
                    settled.add(Tile(a.id, merged, target.first, target.second, isMerged = true))
                    i += 2
                } else {
                    slideTo[a.id] = target
                    settled.add(Tile(a.id, a.value, target.first, target.second))
                    i += 1
                }
                slot++
            }
        }

        val changed = state.tiles.any { slideTo[it.id] != (it.row to it.col) }
        if (!changed) {
            return MoveResult(changed = false, slideTiles = state.tiles, settledState = state)
        }

        val slideTiles = state.tiles.map { t ->
            val (r, c) = slideTo.getValue(t.id)
            t.copy(row = r, col = c, isNew = false, isMerged = false)
        }

        val spawned = spawn(settled, state.nextId, random)
        val finalTiles = if (spawned != null) settled + spawned else settled

        val newScore = state.score + gained
        val newBest = maxOf(state.best, newScore)
        val wonNow = !state.keptPlaying && finalTiles.any { it.value >= GameState.WIN_VALUE }
        val status = when {
            wonNow -> GameStatus.WON
            !hasAvailableMoves(finalTiles) -> GameStatus.LOST
            else -> GameStatus.PLAYING
        }

        val settledState = GameState(
            tiles = finalTiles,
            score = newScore,
            best = newBest,
            status = status,
            nextId = state.nextId + 1,
            keptPlaying = state.keptPlaying,
        )
        return MoveResult(changed = true, slideTiles = slideTiles, settledState = settledState)
    }

    /** Rebuild a state from a flat board (used when resuming). Tiles get fresh ids, no animation. */
    fun fromBoard(values: List<Int>, score: Int, best: Int, keptPlaying: Boolean): GameState {
        val tiles = ArrayList<Tile>()
        var nextId = 0
        for (r in 0 until SIZE) {
            for (c in 0 until SIZE) {
                val v = values[r * SIZE + c]
                if (v > 0) {
                    tiles.add(Tile(nextId, v, r, c))
                    nextId++
                }
            }
        }
        val won = !keptPlaying && tiles.any { it.value >= GameState.WIN_VALUE }
        val status = when {
            won -> GameStatus.WON
            !hasAvailableMoves(tiles) -> GameStatus.LOST
            else -> GameStatus.PLAYING
        }
        return GameState(tiles, score, best, status, nextId, keptPlaying)
    }

    /** True if any move is possible: an empty cell exists or two equal tiles are adjacent. */
    fun hasAvailableMoves(tiles: List<Tile>): Boolean {
        if (tiles.size < SIZE * SIZE) return true
        val grid = tiles.associate { (it.row to it.col) to it.value }
        for (r in 0 until SIZE) {
            for (c in 0 until SIZE) {
                val v = grid[r to c] ?: return true
                if (c + 1 < SIZE && grid[r to (c + 1)] == v) return true
                if (r + 1 < SIZE && grid[(r + 1) to c] == v) return true
            }
        }
        return false
    }

    private fun spawn(occupied: List<Tile>, id: Int, random: Random): Tile? {
        val taken = occupied.mapTo(HashSet()) { it.row to it.col }
        val empties = ArrayList<Pair<Int, Int>>(SIZE * SIZE)
        for (r in 0 until SIZE) for (c in 0 until SIZE) {
            val cell = r to c
            if (cell !in taken) empties.add(cell)
        }
        if (empties.isEmpty()) return null
        val (r, c) = empties[random.nextInt(empties.size)]
        val value = if (random.nextInt(10) == 0) 4 else 2 // 10% chance of a 4
        return Tile(id, value, r, c, isNew = true)
    }

    /** Cells of one row/column in travel order; index 0 is the wall the tiles move toward. */
    private fun linePositions(dir: Direction, line: Int): List<Pair<Int, Int>> = when (dir) {
        Direction.LEFT -> (0 until SIZE).map { line to it }
        Direction.RIGHT -> (SIZE - 1 downTo 0).map { line to it }
        Direction.UP -> (0 until SIZE).map { it to line }
        Direction.DOWN -> (SIZE - 1 downTo 0).map { it to line }
    }
}
