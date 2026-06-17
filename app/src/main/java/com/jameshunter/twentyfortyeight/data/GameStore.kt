package com.jameshunter.twentyfortyeight.data

import android.content.Context
import com.jameshunter.twentyfortyeight.game.GameEngine
import com.jameshunter.twentyfortyeight.game.GameState

/**
 * Tiny local persistence over SharedPreferences. Manual string serialization — no reflection or
 * serialization libraries — so R8 has nothing to strip. Keeps best score and the current board so
 * the game resumes exactly after the app is killed.
 */
class GameStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadBest(): Int = prefs.getInt(KEY_BEST, 0)

    fun loadStats(): Stats {
        val raw = prefs.getString(KEY_STATS, null) ?: return Stats()
        return Stats.parse(raw)
    }

    fun loadState(): GameState? {
        val raw = prefs.getString(KEY_BOARD, null) ?: return null
        return runCatching {
            val parts = raw.split('|')
            val score = parts[0].toInt()
            val best = parts[1].toInt()
            val keptPlaying = parts[2] == "1"
            val values = parts[3].split(',').map { it.toInt() }
            if (values.size != GameState.SIZE * GameState.SIZE) return null
            GameEngine.fromBoard(values, score, best, keptPlaying)
        }.getOrNull()
    }

    /** Async write (apply); callers offload to a background dispatcher. Board + stats in one write. */
    fun save(state: GameState, stats: Stats) {
        prefs.edit()
            .putString(KEY_BOARD, serialize(state))
            .putInt(KEY_BEST, state.best)
            .putString(KEY_STATS, stats.serialize())
            .apply()
    }

    private fun serialize(state: GameState): String {
        val n = GameState.SIZE
        val values = IntArray(n * n)
        state.tiles.forEach { values[it.row * n + it.col] = it.value }
        val flag = if (state.keptPlaying) 1 else 0
        return "${state.score}|${state.best}|$flag|${values.joinToString(",")}"
    }

    private companion object {
        const val PREFS = "game"
        const val KEY_BEST = "best"
        const val KEY_BOARD = "board"
        const val KEY_STATS = "stats"
    }
}
