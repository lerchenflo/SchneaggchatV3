package org.lerchenflo.schneaggchatv3mp.games.domain.dartcounter

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer

const val DARTS_PER_TURN = 3

/** Whether a player's scoring has to start with a double (the bullseye counts as one). */
enum class DartInMode {
    SINGLE_IN,
    DOUBLE_IN
}

/** Whether the last dart of a leg has to be a double. */
enum class DartOutMode {
    SINGLE_OUT,
    DOUBLE_OUT
}

/**
 * One dart as it was scored: [score] is the segment base, [actualScore] the value after the
 * multiplier. Part of [DartCounterSnapshot], so its layout belongs to the snapshot version.
 */
@Serializable
data class DartThrow(
    val score: Int,
    val isDouble: Boolean,
    val isTriple: Boolean,
    val actualScore: Int,
)

/** The board segment this dart hit; the multiplier follows from the double/triple flags. */
fun DartThrow.toSegment(): DartSegment {
    val multiplier = if (isTriple) 3 else if (isDouble) 2 else 1
    return DartSegment(base = score, multiplier = multiplier, isDouble = isDouble, isTriple = isTriple)
}

/** One completed turn, kept so a leg can be reconstructed. Part of [DartCounterSnapshot] like [DartThrow]. */
@Serializable
data class DartTurn(
    val playerIndex: Int,
    val playerName: String,
    val scoreAtStart: Int,
    val dartsThrown: List<DartThrow>,
)

data class DartPlayer(
    val player: GamePlayer,
    val score: Int,
    val totalDartsThrown: Int = 0,
    val isFinished: Boolean = false,
    /** False under double in until the player hits the first double; until then no dart scores. */
    val hasOpened: Boolean,
) {
    /** Three-dart average over the whole leg, 0.0 before the first dart. */
    fun threeDartAverage(countdown: Int): Double =
        if (totalDartsThrown > 0) (countdown - score).toDouble() / totalDartsThrown * 3 else 0.0
}

/** A running 301/501 leg: scores, turn history and whose turn it is. [DartEngine] advances it. */
data class DartGame(
    val inMode: DartInMode,
    val outMode: DartOutMode,
    val countdown: Int,
    /** Never empty. */
    val players: List<DartPlayer>,
    val currentPlayerIndex: Int = 0,
    val turnStartScore: Int = countdown,
    val turnHistory: List<DartTurn> = emptyList(),
    val dartsThisTurn: List<DartThrow> = emptyList(),
    /** Every dart that was thrown, in order and including busts, so an undo can replay it. */
    val allThrows: List<DartThrow> = emptyList(),
) {
    val doubleIn: Boolean get() = inMode == DartInMode.DOUBLE_IN

    val doubleOut: Boolean get() = outMode == DartOutMode.DOUBLE_OUT

    val gameOver: Boolean get() = players.all { it.isFinished }

    val currentPlayer: DartPlayer get() = players[currentPlayerIndex]

    /** Who closed their leg, the first one won. Nobody throws again after that, so their last turn tells when. */
    val finishers: List<DartPlayer>
        get() = players.indices
            .filter { players[it].isFinished }
            .sortedBy { index -> if (index == currentPlayerIndex) turnHistory.size else turnHistory.indexOfLast { it.playerIndex == index } }
            .map { players[it] }

    /** Points scored this turn; darts thrown before a double in opened the leg add nothing. */
    val turnTotal: Int get() = turnStartScore - currentPlayer.score

    val dartsLeft: Int get() = DARTS_PER_TURN - dartsThisTurn.size

    val canUndo: Boolean get() = allThrows.isNotEmpty()
}
