package org.lerchenflo.schneaggchatv3mp.games.domain.towerstack

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty

const val TOWERSTACK_SNAPSHOT_VERSION = 1

/** Persisted mid-run tower state; the timer is re-anchored from [elapsedMillis] on restore. */
@Serializable
data class TowerstackSnapshot(
    val platforms: List<Platform>,
    val currentPlatform: Platform?,
    val score: Int,
    val gameSpeed: Float,
    val elapsedMillis: Long,
    val perfectStreak: Int,
)

fun TowerstackGame.toSnapshot() = TowerstackSnapshot(
    platforms = platforms,
    currentPlatform = currentPlatform,
    score = score,
    gameSpeed = gameSpeed,
    elapsedMillis = elapsedMillis,
    perfectStreak = perfectStreak,
)

fun TowerstackSnapshot.toGame(difficulty: GameDifficulty) = TowerstackGame(
    platforms = platforms,
    currentPlatform = currentPlatform,
    score = score,
    gameSpeed = gameSpeed,
    perfectStreak = perfectStreak,
    elapsedMillis = elapsedMillis,
    difficulty = difficulty,
)
