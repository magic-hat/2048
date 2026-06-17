package com.jameshunter.twentyfortyeight.data

import com.jameshunter.twentyfortyeight.game.GameState
import com.jameshunter.twentyfortyeight.game.GameStatus
import com.jameshunter.twentyfortyeight.game.Tile
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsTest {

    private fun gs(status: GameStatus, maxTile: Int, score: Int = 0): GameState {
        val tiles = listOf(Tile(0, maxTile, 0, 0), Tile(1, 2, 0, 1))
        return GameState(tiles, score, best = 0, status = status, nextId = 2)
    }

    @Test fun countsMoveAndHighestTile() {
        val s = Stats().afterMove(gs(GameStatus.PLAYING, 4), gs(GameStatus.PLAYING, 16))
        assertEquals(1, s.totalMoves)
        assertEquals(16, s.highestTile)
        assertEquals(0, s.gamesWon)
        assertEquals(0, s.gamesLost)
    }

    @Test fun countsWinOnTransition() {
        val s = Stats().afterMove(gs(GameStatus.PLAYING, 1024), gs(GameStatus.WON, 2048))
        assertEquals(1, s.gamesWon)
    }

    @Test fun countsLossOnTransition() {
        val s = Stats().afterMove(gs(GameStatus.PLAYING, 64), gs(GameStatus.LOST, 128))
        assertEquals(1, s.gamesLost)
    }

    @Test fun doesNotRecountWhenBeforeNotPlaying() {
        // Guard: a non-PLAYING "before" never adds a win (resume/keep-playing safety).
        val s = Stats(gamesWon = 1).afterMove(gs(GameStatus.WON, 2048), gs(GameStatus.WON, 2048))
        assertEquals(1, s.gamesWon)
    }

    @Test fun highestTileIsMonotonic() {
        val s = Stats(highestTile = 512).afterMove(gs(GameStatus.PLAYING, 8), gs(GameStatus.PLAYING, 8))
        assertEquals(512, s.highestTile)
    }

    @Test fun serializeParseRoundTrip() {
        val s = Stats(highestTile = 2048, gamesWon = 3, gamesLost = 7, totalMoves = 1234)
        assertEquals(s, Stats.parse(s.serialize()))
    }

    @Test fun parseGarbageReturnsDefault() {
        assertEquals(Stats(), Stats.parse("not-valid"))
        assertEquals(Stats(), Stats.parse(""))
    }

    @Test fun parseUnknownSchemaReturnsDefault() {
        assertEquals(Stats(), Stats.parse("2|1|2|3|4"))
    }

    @Test fun parseToleratesPartialCorruption() {
        val s = Stats.parse("1|512|x|2|10") // gamesWon field is garbage
        assertEquals(512, s.highestTile)
        assertEquals(0, s.gamesWon)
        assertEquals(2, s.gamesLost)
        assertEquals(10, s.totalMoves)
    }
}
