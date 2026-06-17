package com.jameshunter.twentyfortyeight.game

enum class GameStatus { PLAYING, WON, LOST }

/**
 * Immutable snapshot of a game. [nextId] is the monotonic tile-id source carried *inside* the
 * state so that undo and resume can never reissue an id that collides with a live tile (which
 * would break Compose `key()` identity and the animations).
 *
 * [keptPlaying] becomes true once the player chooses "Keep going" after first reaching 2048, so
 * the win overlay does not reappear.
 */
data class GameState(
    val tiles: List<Tile>,
    val score: Int,
    val best: Int,
    val status: GameStatus,
    val nextId: Int,
    val keptPlaying: Boolean = false,
) {
    companion object {
        const val SIZE = 4
        const val WIN_VALUE = 2048
    }
}
