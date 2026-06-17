package com.jameshunter.twentyfortyeight.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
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
import com.jameshunter.twentyfortyeight.game.Direction
import com.jameshunter.twentyfortyeight.game.GameState
import com.jameshunter.twentyfortyeight.game.GameStatus
import com.jameshunter.twentyfortyeight.ui.theme.Background
import com.jameshunter.twentyfortyeight.ui.theme.BoardColor
import com.jameshunter.twentyfortyeight.ui.theme.TextLight
import com.jameshunter.twentyfortyeight.ui.theme.TextMuted
import kotlin.math.abs

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val view = LocalView.current
    val focusRequester = remember { FocusRequester() }
    val state = viewModel.gameState

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    LaunchedEffect(state.status) {
        if (state.status == GameStatus.WON || state.status == GameStatus.LOST) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    // Back dismisses the win overlay (= keep going); otherwise normal back/exit applies.
    if (state.status == GameStatus.WON) {
        BackHandler { viewModel.keepPlaying() }
    }

    val onMove: (Direction) -> Unit = { dir ->
        if (viewModel.move(dir) == MoveOutcome.MERGED) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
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
        Header(state, viewModel.canUndo, onUndo = viewModel::undo, onNew = viewModel::newGame)

        Spacer(Modifier.height(0.dp).weight(1f))

        Box(
            Modifier
                .fillMaxWidth()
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

        Spacer(Modifier.height(0.dp).weight(1f))
    }
}

@Composable
private fun Header(state: GameState, canUndo: Boolean, onUndo: () -> Unit, onNew: () -> Unit) {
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
                ScoreBox("SCORE", state.score)
                ScoreBox("BEST", state.best)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.weight(1f)) {
                Text("Undo")
            }
            OutlinedButton(onClick = onNew, modifier = Modifier.weight(1f)) {
                Text("New game")
            }
        }
    }
}

@Composable
private fun ScoreBox(label: String, value: Int) {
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
