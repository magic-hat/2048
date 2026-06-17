package com.jameshunter.twentyfortyeight.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jameshunter.twentyfortyeight.data.GameStore
import com.jameshunter.twentyfortyeight.data.Stats
import com.jameshunter.twentyfortyeight.game.Direction
import com.jameshunter.twentyfortyeight.game.GameEngine
import com.jameshunter.twentyfortyeight.game.GameState
import com.jameshunter.twentyfortyeight.game.GameStatus
import com.jameshunter.twentyfortyeight.game.Tile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Duration of the slide animation; the settle (phase B) swap waits exactly this long. */
const val MOVE_ANIM_MS = 100

enum class MoveOutcome { IGNORED, NO_CHANGE, MOVED, MERGED }

/** Outcome of a move attempt — drives haptics, the no-op shake, and the score-pop. */
data class MoveFeedback(
    val outcome: MoveOutcome,
    val gain: Int = 0,
    val direction: Direction? = null,
)

class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val store = GameStore(app)
    private val random = Random.Default

    /** Authoritative settled state — drives score, best, status and overlays. */
    var gameState by mutableStateOf(loadInitial()); private set

    /** Tiles currently on the board. During a move this is briefly the pre-collapse slide set. */
    var boardTiles by mutableStateOf(gameState.tiles); private set

    var canUndo by mutableStateOf(false); private set

    /** Lifetime stats, shown in the Stats sheet. Monotonic — never lowered by undo. */
    var stats by mutableStateOf(store.loadStats()); private set

    private var previous: GameState? = null
    private var animating = false

    private fun loadInitial(): GameState {
        val saved = store.loadState()
        val best = store.loadBest()
        return saved?.let { if (it.best < best) it.copy(best = best) else it }
            ?: GameEngine.newGame(best, random)
    }

    fun move(dir: Direction): MoveFeedback {
        if (animating || gameState.status != GameStatus.PLAYING) return MoveFeedback(MoveOutcome.IGNORED)
        val before = gameState
        val result = GameEngine.move(before, dir, random)
        if (!result.changed) return MoveFeedback(MoveOutcome.NO_CHANGE, direction = dir)

        val gain = result.settledState.score - before.score
        previous = before
        canUndo = true
        animating = true
        boardTiles = result.slideTiles // phase A: slide (mergers overlap)

        viewModelScope.launch {
            delay(MOVE_ANIM_MS.toLong())
            gameState = result.settledState // phase B: collapse + spawn
            boardTiles = result.settledState.tiles
            animating = false
            stats = stats.afterMove(before, result.settledState) // counts win/loss once; monotonic
            persist(result.settledState, stats)
        }
        return MoveFeedback(
            outcome = if (gain > 0) MoveOutcome.MERGED else MoveOutcome.MOVED,
            gain = gain,
            direction = dir,
        )
    }

    fun undo() {
        if (animating) return
        val prev = previous ?: return
        // Undoing the deciding move reverses its win/loss attribution so an undone loss/win is not
        // counted (and cannot be double-counted). Effort stats (moves, highest tile) stay monotonic.
        if (gameState.status == GameStatus.WON && prev.status == GameStatus.PLAYING) {
            stats = stats.copy(gamesWon = (stats.gamesWon - 1).coerceAtLeast(0))
        } else if (gameState.status == GameStatus.LOST && prev.status == GameStatus.PLAYING) {
            stats = stats.copy(gamesLost = (stats.gamesLost - 1).coerceAtLeast(0))
        }
        // Restore the pre-move position, but never lower the best score.
        val restored = prev.copy(best = maxOf(prev.best, gameState.best))
        gameState = restored
        boardTiles = restored.tiles.map { it.copy(isNew = false, isMerged = false) }
        previous = null
        canUndo = false
        persist(restored, stats)
    }

    fun newGame() {
        if (animating) return
        previous = null
        canUndo = false
        gameState = GameEngine.newGame(gameState.best, random)
        boardTiles = gameState.tiles
        persist(gameState, stats)
    }

    /** Dismiss the win overlay and continue past 2048. */
    fun keepPlaying() {
        gameState = GameEngine.keepPlaying(gameState)
        persist(gameState, stats)
    }

    /** Belt-and-suspenders save from Activity.onStop (moves already autosave). */
    fun persistNow() = persist(gameState, stats)

    private fun persist(state: GameState, stats: Stats) {
        viewModelScope.launch(Dispatchers.IO) { store.save(state, stats) }
    }
}
