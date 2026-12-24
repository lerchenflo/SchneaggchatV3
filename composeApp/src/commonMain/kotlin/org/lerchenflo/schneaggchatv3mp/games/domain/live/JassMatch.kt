package org.lerchenflo.schneaggchatv3mp.games.domain.live

enum class JassSuit { EICHEL, LAUB, HERZ, SCHELLEN }

/** From low to high in a plain suit. */
enum class JassRank { SIX, SEVEN, EIGHT, NINE, TEN, UNTER, OBER, KOENIG, SAU }

data class JassCard(val suit: JassSuit, val rank: JassRank)

/** What is played in a round: a trump suit, or no trump with the high (Bock) or the low (Geiss) cards winning. */
enum class JassCall(val trump: JassSuit? = null) {
    EICHEL(JassSuit.EICHEL),
    LAUB(JassSuit.LAUB),
    HERZ(JassSuit.HERZ),
    SCHELLEN(JassSuit.SCHELLEN),
    BOCK,
    GEISS,

    /** Bock and Geiss in turn from trick to trick. */
    SLALOM_BOCK,
    SLALOM_GEISS;

    /** What counts in the trick [trickIndex] (from 0): a Slalom is Bock or Geiss, everything else stays the same. */
    fun inTrick(trickIndex: Int): JassCall = when (this) {
        SLALOM_BOCK -> if (trickIndex % 2 == 0) BOCK else GEISS
        SLALOM_GEISS -> if (trickIndex % 2 == 0) GEISS else BOCK
        else -> this
    }
}

/**
 * TRICK_DONE, ROUND_DONE and MATCH_DONE are pauses to look at the table, and so is PASSED_OUT: nobody bid,
 * new cards come. Everything before CALLING is only in Steigern, LAYING_AWAY for three, SWAPPING and
 * CALLING_PARTNER for five.
 */
enum class JassPhase { BIDDING, PASSED_OUT, LAYING_AWAY, SWAPPING, CALLING_PARTNER, CALLING, PLAYING, TRICK_DONE, ROUND_DONE, MATCH_DONE }

enum class JassScoreReason { TRICK, STOECK, WEIS, MATSCH, WEIS_LOST, LAID_AWAY }

/** Seats count clockwise from 0. */
data class JassSeat(
    val seat: Int,
    /** Null while a Steigern player may still win the bidding. */
    val team: Int?,
    /** Null for a computer player. */
    val userId: String?,
    val cardCount: Int,
    val isConnected: Boolean,
    /** The computer plays for this person until they are back. */
    val isAway: Boolean,
)

data class JassPlayedCard(val seat: Int, val card: JassCard, val spot: CardSpot? = null)

/** Weis of a player on the table. [cards] stays empty until the first trick is over, and for the team that doesn't write its Weis. */
data class JassSaidWeis(val seat: Int, val points: Int, val cards: List<List<JassCard>>)

data class JassScore(val team: Int, val points: Int, val reason: JassScoreReason)

/** The solo player of Steigern lays as many cards away as they took from the middle. */
const val STEIGERN_MIDDLE_CARDS = 6
const val STEIGERN_BID_STEP = 10
const val STEIGERN_MAX_BID = 3000

/**
 * Steigern: whoever bids the most points has to reach them before the others reach theirs, of three players
 * alone, of five with a partner.
 */
data class JassSteigern(
    /** The lowest bid that is allowed now. */
    val nextBid: Int?,
    val highestBid: Int?,
    /** Plays for their bid once the bidding is over. */
    val highestSeat: Int?,
    val passedSeats: Set<Int>,
    /** Open cards that belong to the solo player, [hiddenCards] more lie face down. */
    val middle: List<JassCard>,
    val hiddenCards: Int,
    /** The highest bidder's trump of the first round. Every round with it counts double. */
    val houseSuit: JassSuit?,
    /** The card the highest bidder got from [giverSeat], only until they have a partner. */
    val wishedCard: JassCard?,
    val giverSeat: Int?,
    /** Made its owner the partner. */
    val calledCard: JassCard?,
    /** Two who changed places, so that partners don't sit side by side. */
    val movedSeats: List<Int>,
)

/** What everybody sees. [step] grows with every move and phase. */
data class JassTable(
    val step: Int,
    val round: Int,
    val phase: JassPhase,
    val phaseEndsAt: Long,
    val seats: List<JassSeat>,
    /** Whose turn it is, null during a pause. */
    val currentSeat: Int?,
    /** Had to call first. */
    val starterSeat: Int?,
    /** Left the call to the partner. */
    val isPushed: Boolean,
    val canPush: Boolean,
    val possibleCalls: List<JassCall>,
    val call: JassCall?,
    /** The running trick, during a pause the finished one. */
    val trick: List<JassPlayedCard>,
    val lastWinnerSeat: Int?,
    val tricksOfTeams: List<Int>,
    val weis: List<JassSaidWeis>,
    val roundScores: List<JassScore>,
    /** What the points of this round count: once or twice, already in [roundScores]. */
    val multiplier: Int,
    val totals: List<Int>,
    /** What each team has to reach. Empty while a bid can still change it. */
    val goals: List<Int>,
    /** Null in Kreuzjass, two against two. */
    val steigern: JassSteigern?,
) {
    /** Who chooses or has chosen what is played. Null when a turned card did. */
    val callerSeat: Int? get() = when {
        steigern != null -> steigern.highestSeat.takeIf { round == 1 }
        isPushed -> starterSeat?.let { (it + 2) % seats.size }
        else -> starterSeat
    }

    /** The trump a player is known for: the one just called, or in Steigern the double one of the bidder's team. */
    fun callOf(seat: Int): JassCall? = when {
        steigern?.houseSuit != null -> JassCall.entries.find { it.trump == steigern.houseSuit }.takeIf { seats.find { it.seat == seat }?.team == 0 }
        else -> call.takeIf { seat == callerSeat }
    }

    fun membersOf(team: Int): List<JassSeat> = seats.filter { it.team == team }

    val finishedTricks: Int get() = tricksOfTeams.sum()

    /** What counts for the next card. After a finished trick already for the next one, because its winner may go on. */
    val callOfTrick: JassCall? get() = if (phase == JassPhase.ROUND_DONE || phase == JassPhase.MATCH_DONE) call else call?.inTrick(finishedTricks)

    fun seatOf(userId: String): JassSeat? = seats.find { it.userId == userId }

    fun roundPoints(team: Int, reason: JassScoreReason): Int = roundScores.filter { it.team == team && it.reason == reason }.sumOf { it.points }

    fun roundPoints(team: Int): Int = roundScores.filter { it.team == team }.sumOf { it.points }
}

/**
 * The own cards; [playable] and [weisPoints] are only filled when it is the own turn. During TRICK_DONE the winner
 * of the trick already gets [playable] for the next one.
 */
data class JassHand(val step: Int, val cards: List<JassCard>, val playable: Set<JassCard>, val weisPoints: Int)

/** [goals] is empty when both teams had the same one. */
data class JassEnd(val winnerTeam: Int, val totals: List<Int>, val goals: List<Int>, val rounds: Int, val seats: List<JassSeat>)

data class JassMatch(
    /** Null only when the user came back into a lobby whose match is already over. */
    val table: JassTable? = null,
    /** Null for who only watches. */
    val hand: JassHand? = null,
    val end: JassEnd? = null,
) : LiveMatch

/** [step] is the one of the table the player looked at, so a double tap counts once. */
sealed interface JassMove : LiveMove {
    data class Call(val step: Int, val call: JassCall) : JassMove

    /** Leaves the call to the partner. */
    data class Push(val step: Int) : JassMove
    data class Play(val step: Int, val card: JassCard, val saysWeis: Boolean, val spot: CardSpot? = null) : JassMove

    data class Bid(val step: Int, val points: Int) : JassMove

    /** No more bids until the next match. */
    data class Pass(val step: Int) : JassMove
    data class Swap(val step: Int, val wish: JassCard, val give: JassCard) : JassMove
    data class CallPartner(val step: Int, val card: JassCard) : JassMove
    data class LayAway(val step: Int, val cards: List<JassCard>) : JassMove

    /** Takes the seat back from the computer. */
    data object ComeBack : JassMove
}
