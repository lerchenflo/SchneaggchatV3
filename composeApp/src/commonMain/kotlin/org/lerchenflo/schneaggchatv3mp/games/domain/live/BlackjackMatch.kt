package org.lerchenflo.schneaggchatv3mp.games.domain.live

private const val FIRST_BET_STEPS = 5
private const val HIGHEST_POINTS = 21
private const val MORE_FOR_AN_ACE = 10

enum class BlackjackSuit { HEARTS, DIAMONDS, CLUBS, SPADES }

/** [sign] is the same in every language. An ace can also count [MORE_FOR_AN_ACE] more. */
enum class BlackjackRank(val sign: String, val points: Int) {
    TWO("2", 2),
    THREE("3", 3),
    FOUR("4", 4),
    FIVE("5", 5),
    SIX("6", 6),
    SEVEN("7", 7),
    EIGHT("8", 8),
    NINE("9", 9),
    TEN("10", 10),
    JACK("J", 10),
    QUEEN("Q", 10),
    KING("K", 10),
    ACE("A", 1),
}

/** Six decks are in the shoe, only the [id] tells the same cards apart. It counts up in the order they are dealt. */
data class BlackjackCard(val id: Int, val suit: BlackjackSuit, val rank: BlackjackRank)

/** [low] is lower than [points] while an ace can still count 1 or 11. */
data class BlackjackValue(val points: Int, val low: Int)

val List<BlackjackCard>.blackjackValue: BlackjackValue
    get() {
        val low = sumOf { it.rank.points }
        val high = low + MORE_FOR_AN_ACE
        val isSoft = any { it.rank == BlackjackRank.ACE } && high <= HIGHEST_POINTS
        // Nobody wants less than 21
        return BlackjackValue(points = if (isSoft) high else low, low = if (isSoft && high == HIGHEST_POINTS) high else low)
    }

/** During DEALER the bank turns its hidden card and draws, ROUND_DONE is a pause to look at the result. */
enum class BlackjackPhase { BETTING, INSURANCE, PLAYING, DEALER, ROUND_DONE }

data class BlackjackBank(
    /** Null is the hidden card. */
    val cards: List<BlackjackCard?> = emptyList(),
    val isBlackjack: Boolean = false,
    val isBust: Boolean = false,
) {
    val openCards: List<BlackjackCard> get() = cards.filterNotNull()
}

/** WON, LOST and PUSH only once the round is over. */
enum class BlackjackHandState { PLAYING, STANDING, BUST, BLACKJACK, WON, LOST, PUSH }

enum class BlackjackMoveKind { HIT, STAND, DOUBLE, SPLIT }

data class BlackjackHand(
    val cards: List<BlackjackCard>,
    val bet: Int,
    val state: BlackjackHandState,
    /** Chips more or less than the bet, null until the round is over. */
    val gained: Int?,
    /** What the rules and the chips allow. */
    val possibleMoves: Set<BlackjackMoveKind>,
)

data class BlackjackSeat(
    val seat: Int,
    val userId: String,
    /** Without what lies on the table. While everybody bets the bet is still in them. */
    val chips: Int,
    /** Also when the choice was to sit this round out. */
    val hasBet: Boolean,
    /** Null for the others until everybody has bet. */
    val bet: Int?,
    val isSittingOut: Boolean,
    /** What it cost, 0 for a no, null without an answer. */
    val insurance: Int?,
    val hands: List<BlackjackHand>,
    val moveEndsAt: Long?,
    /** Index of the hand to play, null when there is nothing to do. */
    val currentHand: Int?,
    /** By all hands and the insurance together, null until the round is over. */
    val gained: Int?,
    /** After the last finished round, equal chips share it. */
    val place: Int,
    /** No chips left. */
    val isOut: Boolean,
    val isConnected: Boolean,
    /** The computer plays for this person until they are back. */
    val isAway: Boolean,
    /** Has looked at the result and wants to go on. */
    val hasSeenResult: Boolean,
) {
    val handToPlay: BlackjackHand? get() = currentHand?.let(hands::getOrNull)

    /** 0 for sitting out, null while nothing is decided. */
    val placedBet: Int? get() = if (hasBet) bet.takeUnless { isSittingOut } ?: 0 else null

    val chipsOnTable: Int get() = hands.sumOf { it.bet }

    val insurancePrice: Int get() = (hands.firstOrNull()?.bet ?: 0) / 2
}

/** What everybody sees. [step] grows with every change of the game. */
data class BlackjackTable(
    val step: Int,
    val round: Int,
    val rounds: Int,
    val phase: BlackjackPhase,
    val phaseEndsAt: Long?,
    /** The whole length of the phase, while everybody plays that of one move. Null when the server doesn't tell. */
    val phaseMillis: Long?,
    /** What everybody began the match with. */
    val startChips: Int,
    /** The smallest bet and the smallest chip. */
    val betStep: Int,
    val bank: BlackjackBank,
    /** In the order of the table. */
    val seats: List<BlackjackSeat>,
    /** How full the shoe is, from 0 to 1. */
    val shoeShare: Float,
    /** Before this round. */
    val isShuffled: Boolean,
) {
    /** The next round begins as soon as all of them have seen the result. */
    val awaitedSeats: List<BlackjackSeat> get() = seats.filter { !it.isOut && it.isConnected && !it.isAway && computerNumberOf(it.userId) == null }

    fun seatOf(userId: String): BlackjackSeat? = seats.find { it.userId == userId }

    /** The bet closest to [wanted] that is allowed: whole steps, or all chips whatever is left. */
    fun allowedBet(seat: BlackjackSeat, wanted: Int): Int =
        if (wanted >= seat.chips) seat.chips else (wanted / betStep * betStep).coerceAtLeast(betStep).coerceAtMost(seat.chips)

    /** Nobody when rounds are missing in between: who sat out then is not known. */
    fun satOutIds(nextRound: Int): Set<String> = if (nextRound == round + 1) seats.filter { it.isSittingOut }.map { it.userId }.toSet() else emptySet()
}

/** [balance]: chips more or less than at the start, null when the server doesn't tell. [best]: the most chips in the match. */
data class BlackjackStanding(val userId: String, val place: Int, val chips: Int, val balance: Int?, val best: Int, val blackjacks: Int)

data class BlackjackEnd(val winnerIds: Set<String>, val standings: List<BlackjackStanding>)

/** Closer to 21 than the bank, without going over. The server deals and knows the rules, the app only shows what is allowed. */
data class BlackjackMatch(
    val table: BlackjackTable? = null,
    /** Everybody's chips by user id after every finished round this device has seen; 0 is the start. */
    val chipsByRound: Map<Int, Map<String, Int>> = emptyMap(),
    /** The bets this device knows, by user id. Who sits out keeps the one before. */
    val lastBets: Map<String, Int> = emptyMap(),
    /** Of the round before. */
    val satOutIds: Set<String> = emptySet(),
    /** Set when the match is over. */
    val end: BlackjackEnd? = null,
) : LiveMatch {

    /** Also those who gave their seat to somebody else. */
    val playerIds: List<String>
        get() = (table?.seats.orEmpty().map { it.userId } + end?.standings.orEmpty().map { it.userId } + chipsByRound.values.flatMap { it.keys }).distinct()

    fun usualBet(seat: BlackjackSeat): Int = table?.run { allowedBet(seat, wanted = lastBets[seat.userId] ?: (FIRST_BET_STEPS * betStep)) } ?: 0

    fun withTable(newTable: BlackjackTable): BlackjackMatch {
        val isAfterEnd = end != null && newTable.phase == BlackjackPhase.BETTING
        val isNextMatch = isAfterEnd || newTable.round < (table?.round ?: 0)
        if (isNextMatch) return BlackjackMatch().withTable(newTable)
        val roundBefore = table?.takeIf { it.round < newTable.round }
        val finishedRound = when (newTable.phase) {
            BlackjackPhase.BETTING -> newTable.round - 1
            BlackjackPhase.ROUND_DONE -> newTable.round
            else -> null
        }
        return copy(
            table = newTable,
            chipsByRound = if (finishedRound == null) chipsByRound else chipsByRound + (finishedRound to newTable.seats.associate { it.userId to it.chips }),
            lastBets = lastBets + roundBefore?.seats.orEmpty().filter { (it.bet ?: 0) > 0 }.associate { it.userId to (it.bet ?: 0) },
            satOutIds = if (roundBefore == null) satOutIds else roundBefore.satOutIds(nextRound = newTable.round),
            end = null,
        )
    }
}

/** Everything names its round, so what comes too late counts for nothing. */
sealed interface BlackjackMove : LiveMove {
    /** [amount] 0: sits this round out. */
    data class Bet(val round: Int, val amount: Int) : BlackjackMove
    data class Insure(val round: Int, val isWanted: Boolean) : BlackjackMove

    /** [cardCount]: how many cards the hand had, so a double tap counts once. */
    data class Play(val round: Int, val hand: Int, val cardCount: Int, val kind: BlackjackMoveKind) : BlackjackMove

    /** Has seen the result of the [round]. */
    data class GoOn(val round: Int) : BlackjackMove

    /** Takes the seat back from the computer. */
    data object ComeBack : BlackjackMove
}
