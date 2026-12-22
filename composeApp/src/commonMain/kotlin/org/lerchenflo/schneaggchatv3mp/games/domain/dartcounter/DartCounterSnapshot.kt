package org.lerchenflo.schneaggchatv3mp.games.domain.dartcounter

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer

// 2: the turn counters were dropped, they are derived from the stored darts
// 3: allThrows now records busted darts too, so an undo replays the leg exactly
// doubleIn and hasOpened were added later with defaults, so version 3 saves still load
const val DART_COUNTER_SNAPSHOT_VERSION = 3

@Serializable
data class DartPlayerSnapshot(
    val name: String,
    val score: Int,
    val totalDartsThrown: Int,
    val isFinished: Boolean,
    // Saves from before double in only knew single in, where every player has opened
    val hasOpened: Boolean = true,
    val userId: String? = null,
)

/**
 * Persisted mid-game Dart Counter state. Stored field by field rather than rebuilt from
 * [allThrows] alone, so a restored leg does not have to replay to be usable; [allThrows] is
 * kept because the undo needs the full dart history, busts included.
 */
@Serializable
data class DartCounterSnapshot(
    val doubleIn: Boolean = false,
    val doubleOut: Boolean,
    val countdown: Int,
    val players: List<DartPlayerSnapshot>,
    val currentPlayerIndex: Int,
    val turnStartScore: Int,
    val turnHistory: List<DartTurn>,
    val currentTurnDarts: List<DartThrow>,
    val allThrows: List<DartThrow>,
)

fun DartGame.toSnapshot() = DartCounterSnapshot(
    doubleIn = doubleIn,
    doubleOut = doubleOut,
    countdown = countdown,
    players = players.map {
        DartPlayerSnapshot(
            name = it.player.name,
            score = it.score,
            totalDartsThrown = it.totalDartsThrown,
            isFinished = it.isFinished,
            hasOpened = it.hasOpened,
            userId = it.player.userId,
        )
    },
    currentPlayerIndex = currentPlayerIndex,
    turnStartScore = turnStartScore,
    turnHistory = turnHistory,
    currentTurnDarts = dartsThisTurn,
    allThrows = allThrows,
)

/** Null when the save holds no players. */
fun DartCounterSnapshot.toGame(): DartGame? {
    if (players.isEmpty()) return null
    return DartGame(
        inMode = if (doubleIn) DartInMode.DOUBLE_IN else DartInMode.SINGLE_IN,
        outMode = if (doubleOut) DartOutMode.DOUBLE_OUT else DartOutMode.SINGLE_OUT,
        countdown = countdown,
        players = players.map {
            DartPlayer(
                player = GamePlayer(name = it.name, userId = it.userId),
                score = it.score,
                totalDartsThrown = it.totalDartsThrown,
                isFinished = it.isFinished,
                hasOpened = it.hasOpened,
            )
        },
        currentPlayerIndex = currentPlayerIndex.coerceIn(0, players.lastIndex),
        turnStartScore = turnStartScore,
        turnHistory = turnHistory,
        dartsThisTurn = currentTurnDarts,
        allThrows = allThrows,
    )
}
