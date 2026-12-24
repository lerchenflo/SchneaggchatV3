package org.lerchenflo.schneaggchatv3mp.games.domain.live

enum class SchneaggoColor { RED, GREEN, BLUE, PINK }

enum class SchneaggoKind {
    NUMBER,
    SKIP,
    REVERSE,
    DRAW_TWO,
    WISH,
    DRAW_FOUR,

    /** Everybody else draws a card. */
    ALL_DRAW,

    /** Everybody gives the whole hand to the left. */
    PASS_ON,

    /** The player picks who is next. */
    JUMP,

    /** The next player draws until the picked color comes. */
    HUNT;

    /** The extra cards that only Schneaggo has. */
    val isSchneaggCard: Boolean get() = this in setOf(ALL_DRAW, PASS_ON, JUMP, HUNT)
}

/** The same card is in the deck several times, only the [id] tells them apart. */
data class SchneaggoCard(
    val id: Int,
    /** Null for a black card. */
    val color: SchneaggoColor?,
    val kind: SchneaggoKind,
    /** Only for [SchneaggoKind.NUMBER]. */
    val number: Int?,
) {
    val needsColor: Boolean get() = color == null
    val needsTarget: Boolean get() = kind == SchneaggoKind.JUMP
}

/** ROUND_DONE and MATCH_DONE are pauses to look at the points. */
enum class SchneaggoPhase { PLAYING, ROUND_DONE, MATCH_DONE }

/** Seats count clockwise from 0. */
data class SchneaggoSeat(
    val seat: Int,
    val userId: String,
    val cardCount: Int,
    /** Of all rounds so far. */
    val points: Int,
    val isConnected: Boolean,
    /** The computer plays for this person until they are back. */
    val isAway: Boolean,
    /** Has called out the last card. */
    val hasCalled: Boolean,
    /** Forgot to call out, and nobody has noticed yet. */
    val isCatchable: Boolean,
)

enum class SchneaggoEventKind { PLAYED, THROWN_IN, DREW, PASSED, CAUGHT }

/** What has just happened, for the movement on the table. */
data class SchneaggoEvent(
    val seat: Int,
    val kind: SchneaggoEventKind,
    val card: SchneaggoCard?,
    val drawnCount: Int,
    /** Who had to draw, was caught or is next after a jump. Null in a [SchneaggoEventKind.DREW]: that is [seat]. */
    val targetSeat: Int?,
    /** Where the card was dropped, null for a tapped one. */
    val spot: CardSpot? = null,
)

/** What everybody sees. [step] grows with every move and phase, but not when somebody calls out or is caught: the running move goes on. */
data class SchneaggoTable(
    val step: Int,
    val round: Int,
    val rounds: Int,
    val phase: SchneaggoPhase,
    val phaseEndsAt: Long,
    val seats: List<SchneaggoSeat>,
    /** Null during a pause. */
    val currentSeat: Int?,
    val isClockwise: Boolean,
    val topCard: SchneaggoCard,
    /** To play on: the one of [topCard], or the picked one on a black card. */
    val color: SchneaggoColor,
    /** What whoever adds no card has to draw. 0 when no sum is running. */
    val drawSum: Int,
    val lastEvent: SchneaggoEvent?,
    val roundWinnerSeat: Int?,
    /** What the winner got for the cards of the others. */
    val roundPoints: Int,
) {
    fun seatOf(userId: String): SchneaggoSeat? = seats.find { it.userId == userId }
}

/** The own cards and everything the rules allow right now. */
data class SchneaggoHand(
    /** The table's step this belongs to; it is outdated while they differ. */
    val step: Int,
    val cards: List<SchneaggoCard>,
    val playable: Set<SchneaggoCard>,
    /** Can be thrown in although it is not the own turn. */
    val throwable: Set<SchneaggoCard>,
    val canDraw: Boolean,
    /** Has drawn a card and may keep it. */
    val canPass: Boolean,
    val canCall: Boolean,
) {
    /** By color, the black cards last. */
    val sortedCards: List<SchneaggoCard> = cards.sortedWith(
        compareBy<SchneaggoCard, Int?>(nullsLast()) { it.color?.ordinal }.thenBy { it.kind }.thenBy { it.number }.thenBy { it.id },
    )
}

data class SchneaggoStanding(val userId: String, val place: Int, val points: Int)

data class SchneaggoEnd(val standings: List<SchneaggoStanding>) {
    val winnerIds: Set<String> get() = standings.filter { it.place == 1 }.map { it.userId }.toSet()
}

/** Get rid of all cards by matching color or sign. The server knows the rules, the app only shows what is allowed. */
data class SchneaggoMatch(
    val table: SchneaggoTable? = null,
    /** Null for who only watches. */
    val hand: SchneaggoHand? = null,
    /** Set when the match is over. */
    val end: SchneaggoEnd? = null,
) : LiveMatch

/** [step] is the one of the table the player looked at, so a double tap counts once. */
sealed interface SchneaggoMove : LiveMove {
    /** [color] and [targetSeat] only for a card that [SchneaggoCard.needsColor] or [SchneaggoCard.needsTarget]. */
    data class Play(val step: Int, val card: SchneaggoCard, val color: SchneaggoColor? = null, val targetSeat: Int? = null, val spot: CardSpot? = null) : SchneaggoMove
    data class ThrowIn(val step: Int, val card: SchneaggoCard, val spot: CardSpot? = null) : SchneaggoMove
    data class Draw(val step: Int) : SchneaggoMove
    data class Pass(val step: Int) : SchneaggoMove

    /** "Schneaggo!", at the last card. */
    data object Call : SchneaggoMove

    /** Has noticed that [seat] forgot to call out. */
    data class Catch(val seat: Int) : SchneaggoMove

    /** Takes the seat back from the computer. */
    data object ComeBack : SchneaggoMove
}
