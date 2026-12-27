package org.lerchenflo.schneaggchatv3mp.games.domain.towerstack

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty

const val TOWERSTACK_SNAPSHOT_VERSION = 2

/** Persisted mid-run tower state; the timer is re-anchored from [elapsedMillis] on restore. */
@Serializable
data class TowerstackSnapshot(
    val blocks: List<BlockArea>,
    val moving: SlidingBlock?,
    val score: Int,
    val gameSpeed: Float,
    val elapsedMillis: Long,
    val perfectStreak: Int,
)

fun TowerstackGame.toSnapshot() = TowerstackSnapshot(
    blocks = blocks,
    moving = moving,
    score = score,
    gameSpeed = gameSpeed,
    elapsedMillis = elapsedMillis,
    perfectStreak = perfectStreak,
)

fun TowerstackSnapshot.toGame(difficulty: GameDifficulty) = TowerstackGame(
    blocks = blocks,
    moving = moving,
    score = score,
    gameSpeed = gameSpeed,
    perfectStreak = perfectStreak,
    elapsedMillis = elapsedMillis,
    difficulty = difficulty,
)
