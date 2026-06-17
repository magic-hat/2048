package com.jameshunter.twentyfortyeight.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jameshunter.twentyfortyeight.game.GameState
import com.jameshunter.twentyfortyeight.game.Tile
import com.jameshunter.twentyfortyeight.ui.theme.BoardColor
import com.jameshunter.twentyfortyeight.ui.theme.EmptyCell

private const val SIZE = GameState.SIZE

@Composable
fun Board(tiles: List<Tile>, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.aspectRatio(1f)) {
        val gap = 8.dp
        val cellSize = (maxWidth - gap * (SIZE + 1)) / SIZE
        Box(Modifier.fillMaxSize().background(BoardColor, RoundedCornerShape(12.dp))) {
            // Static empty cells underneath.
            for (r in 0 until SIZE) {
                for (c in 0 until SIZE) {
                    Box(
                        Modifier
                            .offset(x = gap + (cellSize + gap) * c, y = gap + (cellSize + gap) * r)
                            .size(cellSize)
                            .background(EmptyCell, RoundedCornerShape(8.dp)),
                    )
                }
            }
            // Tiles on top, keyed by stable id so they animate across moves.
            tiles.forEach { tile ->
                key(tile.id) { TileView(tile, cellSize, gap) }
            }
        }
    }
}
