package org.lerchenflo.schneaggchatv3mp.games.domain.live

const val JASS_SEATS = 4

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
    SLALOM_GEISS,
}

/** TRICK_DONE, ROUND_DONE and MATCH_DONE are pauses to look at the table. */
enum class JassPhase { CALLING, PLAYING, TRICK_DONE, ROUND_DONE, MATCH_DONE }

enum class JassScoreReason { TRICK, STOECK, WEIS, MATSCH, WEIS_LOST }

/** Seats count clockwise from 0; partners sit opposite each other. */
data class JassSeat(
    val seat: Int,
    val team: Int,
    /** Null for a computer player. */
    val userId: String?,
    val cardCount: Int,
    val isConnected: Boolean,
    /** The computer plays for this person until they are back. */
    val isAway: Boolean,
)

data class JassPlayedCard(val seat: Int, val card: JassCard)

/** Weis of a player on the table. [cards] stays empty until the first trick is over, and for the team that doesn't write its Weis. */
data class JassSaidWeis(val seat: Int, val points: Int, val cards: List<List<JassCard>>)

data class JassScore(val team: Int, val points: Int, val reason: JassScoreReason)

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
    val starterSeat: Int,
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
    val totals: List<Int>,
    val target: Int,
) {
    /** Who chooses or has chosen what is played. */
    val callerSeat: Int get() = if (isPushed) (starterSeat + 2) % JASS_SEATS else starterSeat

    val finishedTricks: Int get() = tricksOfTeams.sum()

    fun seatOf(userId: String): JassSeat? = seats.find { it.userId == userId }

    fun roundPoints(team: Int, reason: JassScoreReason): Int = roundScores.filter { it.team == team && it.reason == reason }.sumOf { it.points }

    fun roundPoints(team: Int): Int = roundScores.filter { it.team == team }.sumOf { it.points }
}

/** The own cards; [playable] and [weisPoints] are only filled when it is the own turn. */
data class JassHand(val step: Int, val cards: List<JassCard>, val playable: Set<JassCard>, val weisPoints: Int)

data class JassEnd(val winnerTeam: Int, val totals: List<Int>, val rounds: Int, val seats: List<JassSeat>)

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
    data class Play(val step: Int, val card: JassCard, val saysWeis: Boolean) : JassMove

    /** Takes the seat back from the computer. */
    data object ComeBack : JassMove
}
