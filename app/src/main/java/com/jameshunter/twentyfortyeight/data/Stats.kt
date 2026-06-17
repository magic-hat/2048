package com.jameshunter.twentyfortyeight.data

import com.jameshunter.twentyfortyeight.game.GameState
import com.jameshunter.twentyfortyeight.game.GameStatus

/**
 * Lifetime, monotonic statistics across all games. Never decremented (undo does not affect them).
 */
data class Stats(
    val highestTile: Int = 0,
    val gamesWon: Int = 0,
    val gamesLost: Int = 0,
    val totalMoves: Int = 0,
) {
    /**
     * Effect of one successful move on lifetime stats. Win/loss are counted on the
     * PLAYING -> WON / PLAYING -> LOST transition, so each counts exactly once per game.
     */
    fun afterMove(before: GameState, after: GameState): Stats = copy(
        highestTile = maxOf(highestTile, after.tiles.maxOfOrNull { it.value } ?: 0),
        totalMoves = totalMoves + 1,
        gamesWon = gamesWon + if (before.status == GameStatus.PLAYING && after.status == GameStatus.WON) 1 else 0,
        gamesLost = gamesLost + if (before.status == GameStatus.PLAYING && after.status == GameStatus.LOST) 1 else 0,
    )

    fun serialize(): String = "$SCHEMA|$highestTile|$gamesWon|$gamesLost|$totalMoves"

    companion object {
        private const val SCHEMA = "1"

        /** Tolerant parse: unknown schema or malformed fields fall back to defaults per-field. */
        fun parse(raw: String): Stats {
            val p = raw.split('|')
            if (p.size < 5 || p[0] != SCHEMA) return Stats()
            return Stats(
                highestTile = p[1].toIntOrNull() ?: 0,
                gamesWon = p[2].toIntOrNull() ?: 0,
                gamesLost = p[3].toIntOrNull() ?: 0,
                totalMoves = p[4].toIntOrNull() ?: 0,
            )
        }
    }
}
