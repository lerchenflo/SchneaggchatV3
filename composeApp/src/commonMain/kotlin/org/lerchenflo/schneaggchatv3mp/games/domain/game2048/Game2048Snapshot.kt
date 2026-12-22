package org.lerchenflo.schneaggchatv3mp.games.domain.game2048

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty

const val GAME_2048_SNAPSHOT_VERSION = 1

/** Persisted mid-run 2048 state; the timer is re-anchored from [elapsedMillis] on restore. */
@Serializable
data class Game2048Snapshot(
    val grid: List<Int>,
    val gridSize: Int,
    val score: Int,
    val bestTile: Int,
    val hasReached2048: Boolean,
    val elapsedMillis: Long,
)

fun Game2048Game.toSnapshot(elapsedMillis: Long) = Game2048Snapshot(
    grid = grid,
    gridSize = gridSize,
    score = score,
    bestTile = bestTile,
    hasReached2048 = hasReached2048,
    elapsedMillis = elapsedMillis,
)

fun Game2048Snapshot.toGame(difficulty: GameDifficulty) = Game2048Game(
    grid = grid,
    gridSize = gridSize,
    score = score,
    bestTile = bestTile,
    hasReached2048 = hasReached2048,
    difficulty = difficulty,
)
