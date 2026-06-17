package com.jameshunter.twentyfortyeight.game

/**
 * A single tile on the board.
 *
 * [id] is stable across a move so the UI can animate a tile sliding from its old cell to its new
 * cell. Surviving tiles (including the survivor of a merge) keep their id; only freshly spawned
 * tiles get a new id. [isNew] drives the spawn pop animation, [isMerged] the merge bump.
 */
data class Tile(
    val id: Int,
    val value: Int,
    val row: Int,
    val col: Int,
    val isNew: Boolean = false,
    val isMerged: Boolean = false,
)
