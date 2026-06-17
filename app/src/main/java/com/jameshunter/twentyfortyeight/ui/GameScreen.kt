package com.jameshunter.twentyfortyeight.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jameshunter.twentyfortyeight.data.Stats
import com.jameshunter.twentyfortyeight.game.Direction
import com.jameshunter.twentyfortyeight.game.GameState
import com.jameshunter.twentyfortyeight.game.GameStatus
import com.jameshunter.twentyfortyeight.ui.theme.Background
import com.jameshunter.twentyfortyeight.ui.theme.BoardColor
import com.jameshunter.twentyfortyeight.ui.theme.TextLight
import com.jameshunter.twentyfortyeight.ui.theme.TextMuted
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val view = LocalView.current
    val focusRequester = remember { FocusRequester() }
    val state = viewModel.gameState

    var showNewGameDialog by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }

    // Score "+N" pop.
    var scorePopGain by remember { mutableIntStateOf(0) }
    var scorePopNonce by remember { mutableIntStateOf(0) }

    // No-op move shake.
    val shake = remember { Animatable(0f) }
    var shakeHorizontal by remember { mutableStateOf(true) }
    var shakeNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(shakeNonce) {
        if (shakeNonce == 0) return@LaunchedEffect
        val d = 18f
        shake.snapTo(0f)
        shake.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = 220
                d at 40
                -d at 100
                d * 0.5f at 150
            },
        )
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    LaunchedEffect(state.status) {
        if (state.status == GameStatus.WON || state.status == GameStatus.LOST) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    // Back dismisses the win overlay (= keep going) — but not while the stats sheet or new-game
    // dialog is open, so Back can dismiss those first as users expect.
    if (state.status == GameStatus.WON && !showStats && !showNewGameDialog) {
        BackHandler { viewModel.keepPlaying() }
    }

    val onMove: (Direction) -> Unit = { dir ->
        val fb = viewModel.move(dir)
        when (fb.outcome) {
            MoveOutcome.MERGED -> {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                scorePopGain = fb.gain
                scorePopNonce++
            }
            MoveOutcome.MOVED -> view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            MoveOutcome.NO_CHANGE -> {
                shakeHorizontal = fb.direction == Direction.LEFT || fb.direction == Direction.RIGHT
                shakeNonce++
                if (Build.VERSION.SDK_INT >= 30) {
                    view.performHapticFeedback(HapticFeedbackConstants.REJECT)
                }
            }
            MoveOutcome.IGNORED -> {}
        }
    }

    val requestNewGame: () -> Unit = {
        if (viewModel.gameState.score > 0 || viewModel.canUndo) showNewGameDialog = true
        else viewModel.newGame()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val dir = when (event.key) {
                    Key.DirectionUp, Key.W -> Direction.UP
                    Key.DirectionDown, Key.S -> Direction.DOWN
                    Key.DirectionLeft, Key.A -> Direction.LEFT
                    Key.DirectionRight, Key.D -> Direction.RIGHT
                    else -> null
                }
                if (dir != null) { onMove(dir); true } else false
            },
    ) {
        Header(
            state = state,
            canUndo = viewModel.canUndo,
            onUndo = viewModel::undo,
            onNew = requestNewGame,
            onStats = { showStats = true },
            scorePopGain = scorePopGain,
            scorePopNonce = scorePopNonce,
        )

        Spacer(Modifier.weight(1f))

        Box(
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    if (shakeHorizontal) translationX = shake.value else translationY = shake.value
                }
                .pointerInput(Unit) {
                    val threshold = 24.dp.toPx()
                    var total = Offset.Zero
                    detectDragGestures(
                        onDragStart = { total = Offset.Zero },
                        onDrag = { change, amount -> total += amount; change.consume() },
                        onDragEnd = {
                            val dx = total.x
                            val dy = total.y
                            val dir = when {
                                abs(dx) > abs(dy) && abs(dx) > threshold ->
                                    if (dx > 0) Direction.RIGHT else Direction.LEFT
                                abs(dy) > threshold ->
                                    if (dy > 0) Direction.DOWN else Direction.UP
                                else -> null
                            }
                            if (dir != null) onMove(dir)
                        },
                    )
                },
        ) {
            Board(viewModel.boardTiles, Modifier.fillMaxWidth())

            when (state.status) {
                GameStatus.WON -> Overlay(
                    title = "You hit 2048!",
                    primaryLabel = "Keep going",
                    onPrimary = viewModel::keepPlaying,
                    secondaryLabel = "New game",
                    onSecondary = viewModel::newGame,
                )
                GameStatus.LOST -> Overlay(
                    title = "Game over",
                    subtitle = "Score ${state.score}",
                    primaryLabel = "New game",
                    onPrimary = viewModel::newGame,
                )
                GameStatus.PLAYING -> {}
            }
        }

        Spacer(Modifier.weight(1f))
    }

    if (showNewGameDialog) {
        AlertDialog(
            onDismissRequest = { showNewGameDialog = false },
            title = { Text("New game?") },
            text = { Text("Your current game will be lost.") },
            confirmButton = {
                TextButton(onClick = { showNewGameDialog = false; viewModel.newGame() }) {
                    Text("New game")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewGameDialog = false }) { Text("Cancel") }
            },
            containerColor = BoardColor,
            titleContentColor = TextLight,
            textContentColor = TextMuted,
        )
    }

    if (showStats) {
        StatsSheet(stats = viewModel.stats, best = state.best, onDismiss = { showStats = false })
    }
}

@Composable
private fun Header(
    state: GameState,
    canUndo: Boolean,
    onUndo: () -> Unit,
    onNew: () -> Unit,
    onStats: () -> Unit,
    scorePopGain: Int,
    scorePopNonce: Int,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "2048",
                color = TextLight,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 40.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScoreBox("SCORE", state.score, scorePopGain, scorePopNonce)
                ScoreBox("BEST", state.best)
            }
        }
        Spacer(Modifier.height(12.dp))
        val compact = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onUndo, enabled = canUndo, contentPadding = compact, modifier = Modifier.weight(1f)) {
                Text("Undo", maxLines = 1)
            }
            OutlinedButton(onNew, contentPadding = compact, modifier = Modifier.weight(1f)) {
                Text("New game", maxLines = 1)
            }
            OutlinedButton(onStats, contentPadding = compact, modifier = Modifier.weight(1f)) {
                Text("Stats", maxLines = 1)
            }
        }
    }
}

@Composable
private fun ScoreBox(label: String, value: Int, popGain: Int = 0, popNonce: Int = 0) {
    Box(contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .background(BoardColor, RoundedCornerShape(8.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, color = TextMuted, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            Text(
                "$value",
                color = TextLight,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        }
        if (popNonce > 0) {
            ScorePop(gain = popGain, nonce = popNonce, modifier = Modifier.align(Alignment.TopCenter))
        }
    }
}

@Composable
private fun ScorePop(gain: Int, nonce: Int, modifier: Modifier) {
    val offsetY = remember { Animatable(6f) }
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(nonce) {
        offsetY.snapTo(6f)
        alpha.snapTo(1f)
        launch { offsetY.animateTo(-26f, tween(600)) } // animate offset + fade in parallel
        alpha.animateTo(0f, tween(600))
    }
    Text(
        text = "+$gain",
        modifier = modifier
            .offset(y = offsetY.value.dp)
            .alpha(alpha.value),
        color = TextLight,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatsSheet(stats: Stats, best: Int, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BoardColor,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(
                "Stats",
                color = TextLight,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
            )
            Spacer(Modifier.height(16.dp))
            StatRow("Highest tile", if (stats.highestTile > 0) stats.highestTile.toString() else "—")
            StatRow("Best score", best.toString())
            StatRow("Games won", stats.gamesWon.toString())
            StatRow("Games lost", stats.gamesLost.toString())
            StatRow("Total moves", stats.totalMoves.toString())
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = TextMuted, fontFamily = FontFamily.Monospace, fontSize = 15.sp)
        Text(value, color = TextLight, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
private fun BoxScope.Overlay(
    title: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    subtitle: String? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    Box(
        Modifier
            .matchParentSize()
            .background(Background.copy(alpha = 0.9f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                title,
                color = TextLight,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(6.dp))
                Text(subtitle, color = TextMuted, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (secondaryLabel != null && onSecondary != null) {
                    OutlinedButton(onClick = onSecondary) { Text(secondaryLabel) }
                }
                Button(onClick = onPrimary) { Text(primaryLabel) }
            }
        }
    }
}
