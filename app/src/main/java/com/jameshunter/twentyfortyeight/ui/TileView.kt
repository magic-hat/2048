package com.jameshunter.twentyfortyeight.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jameshunter.twentyfortyeight.game.Tile
import com.jameshunter.twentyfortyeight.ui.theme.tileColor
import com.jameshunter.twentyfortyeight.ui.theme.tileTextColor

@Composable
fun TileView(tile: Tile, cellSize: Dp, gap: Dp) {
    val targetX = gap + (cellSize + gap) * tile.col
    val targetY = gap + (cellSize + gap) * tile.row
    val x by animateDpAsState(targetX, tween(MOVE_ANIM_MS), label = "x")
    val y by animateDpAsState(targetY, tween(MOVE_ANIM_MS), label = "y")

    // Spawn pops in from 0; merge survivors give a brief bump.
    val scale = remember { Animatable(if (tile.isNew) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (tile.isNew) scale.animateTo(1f, tween(MOVE_ANIM_MS))
    }
    LaunchedEffect(tile.value) {
        if (tile.isMerged) {
            scale.snapTo(1f)
            scale.animateTo(1.12f, tween(MOVE_ANIM_MS / 2))
            scale.animateTo(1f, tween(MOVE_ANIM_MS / 2))
        }
    }

    Box(
        modifier = Modifier
            .offset(x = x, y = y)
            .size(cellSize)
            .scale(scale.value)
            .background(tileColor(tile.value), RoundedCornerShape(8.dp))
            .semantics { contentDescription = "Tile ${tile.value}" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = tile.value.toString(),
            color = tileTextColor(tile.value),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeFor(tile.value),
            maxLines = 1,
        )
    }
}

private fun fontSizeFor(value: Int): TextUnit = when (value.toString().length) {
    1, 2 -> 30.sp
    3 -> 26.sp
    4 -> 22.sp
    else -> 18.sp
}
