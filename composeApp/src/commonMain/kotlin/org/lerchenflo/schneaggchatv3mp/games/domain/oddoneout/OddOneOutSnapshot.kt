package org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty

const val ODDONEOUT_SNAPSHOT_VERSION = 1

/** Persisted mid-run state; the run and round clocks are re-anchored from the stored millis on restore. */
@Serializable
data class OddOneOutSnapshot(
    val score: Int,
    val lives: Int,
    val round: Int,
    val gridSize: Int,
    val tiles: List<OddOneOutTile>,
    val oddIndex: Int,
    val variant: OddTileVariant,
    val oddLighten: Boolean,
    val oddDelta: Float,
    val roundTimeMillis: Long,
    val roundTimeRemainingMillis: Long,
    val elapsedMillis: Long,
    /** Saved while a lost life was being shown — the next round starts fresh on restore. */
    val awaitingNextRound: Boolean,
)

/** Null when there is no run worth keeping: already over, or nothing scored yet. */
fun OddOneOutGame.toSnapshot(): OddOneOutSnapshot? {
    if (isOver || score == 0) return null
    return OddOneOutSnapshot(
        score = score,
        lives = lives,
        round = round,
        gridSize = gridSize,
        tiles = tiles,
        oddIndex = oddIndex,
        variant = variant,
        oddLighten = oddLighten,
        oddDelta = oddDelta,
        roundTimeMillis = roundTimeMillis,
        roundTimeRemainingMillis = roundTimeRemainingMillis,
        elapsedMillis = elapsedMillis,
        awaitingNextRound = !isRoundActive,
    )
}

fun OddOneOutSnapshot.toGame(difficulty: GameDifficulty) = OddOneOutGame(
    difficulty = difficulty,
    gridSize = gridSize,
    score = score,
    lives = lives,
    elapsedMillis = elapsedMillis,
    round = round,
    tiles = tiles,
    oddIndex = oddIndex,
    variant = variant,
    oddLighten = oddLighten,
    oddDelta = oddDelta,
    roundStartedAtElapsed = elapsedMillis + roundTimeRemainingMillis - roundTimeMillis,
    roundTimeMillis = roundTimeMillis,
    isRoundActive = !awaitingNextRound,
)
