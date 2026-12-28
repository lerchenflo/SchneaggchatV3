package org.lerchenflo.schneaggchatv3mp.games.domain.live

enum class TarockSuit { HERZ, KARO, PIK, TREFF, TAROCK }

/**
 * The higher [rank] wins. Tarocks have their number, the Sküs is 22. In a suit 8 is the king, then queen, rider and
 * jack, and 4 to 1 are the cards with pips, from the strongest to the weakest.
 */
data class TarockCard(val suit: TarockSuit, val rank: Int)

/** The games to bid for, in the order they beat each other; Piccolo and Zwiccolo rank the same. [value]: what the game costs, with the bird that belongs to it. */
enum class TarockContract(
    val value: Int,
    /** Only for the forehand, when all others have passed. */
    val isForehandOnly: Boolean = false,
) {
    RUFER(10, isForehandOnly = true),
    TRISCHAKEN(10, isForehandOnly = true),
    SECHSERDREIER(50, isForehandOnly = true),
    PICCOLO(20),
    ZWICCOLO(20),
    SOLORUFER(20),
    PAGATRUFER(30),
    BETTLER(40),
    UHURUFER(50),
    FARBENDREIER(50),
    DREIER(50),
    PICCOLO_OUVERT(60),
    ZWICCOLO_OUVERT(60),
    KAKADURUFER(70),
    BETTLER_OUVERT(80),
    QUAPILRUFER(90),
    FARBENSOLO(100),
    SOLODREIER(100),
}

/** What can be announced, doubled and won: the game itself and every bonus. */
enum class TarockTarget {
    GAME, PAGAT, UHU, KAKADU, QUAPIL, KOENIG_ULTIMO, TRULL, VIER_KOENIGE, VALAT;

    /** Who catches every trick has the Trull and the kings anyway, so one side can't announce both. */
    fun excludes(other: TarockTarget): Boolean = (this == VALAT && other in PART_OF_VALAT) || (other == VALAT && this in PART_OF_VALAT)

    private companion object {
        val PART_OF_VALAT = setOf(TRULL, VIER_KOENIGE)
    }
}

/** TRICK_DONE, ROUND_DONE and MATCH_DONE are pauses to look at the table. */
enum class TarockPhase { BIDDING, CALLING_KING, CHOOSING_TALON, LAYING_AWAY, ANNOUNCING, PLAYING, TRICK_DONE, ROUND_DONE, MATCH_DONE }

/** Seats count in the order of play, which goes counter-clockwise. */
data class TarockSeat(
    val seat: Int,
    /** Null for a computer player. */
    val userId: String?,
    val cardCount: Int,
    val tricks: Int,
    val isConnected: Boolean,
    /** The computer plays for this person until they are back. */
    val isAway: Boolean,
)

/** Something said in the bidding of a [TarockTable]; [contract] null: passed. */
data class TarockBid(val seat: Int, val contract: TarockContract?)

data class TarockPlayedCard(val seat: Int, val card: TarockCard, val spot: CardSpot? = null)

data class TarockAnnouncement(val target: TarockTarget, val seat: Int)

/** [factor] 2 for Kontra, 4 for Re, 8 for Subre. [seat]: in the negative games everybody doubles only for themselves. */
data class TarockDouble(val target: TarockTarget, val seat: Int?, val factor: Int)

/** [seat]: the only opponent this counts for, null when it counts for all of them. */
data class TarockScoreLine(val target: TarockTarget, val isAnnounced: Boolean, val factor: Int, val value: Int, val isForDeclarer: Boolean, val seat: Int?)

/**
 * [thirds]: points in the cards, counted in thirds of a point. First the side of the declarer, then the others;
 * in Trischaken one value for every seat. [changes]: what every seat wins or pays.
 */
data class TarockResult(
    val contract: TarockContract,
    val declarerSeats: Set<Int>,
    val thirds: List<Int>,
    val isWon: Boolean,
    val lines: List<TarockScoreLine>,
    val changes: List<Int>,
)

data class TarockTable(
    val step: Int,
    val round: Int,
    val rounds: Int,
    val phase: TarockPhase,
    val phaseEndsAt: Long,
    val seats: List<TarockSeat>,
    val currentSeat: Int?,
    /** Bids last, and picks the game when all others pass. */
    val forehandSeat: Int?,
    val highestBid: TarockContract?,
    val highestSeat: Int?,
    val passedSeats: Set<Int>,
    /** Everything said in the bidding of this round, in this order. */
    val bids: List<TarockBid>,
    val contract: TarockContract?,
    val declarerSeat: Int?,
    /** Null as long as not everybody knows. */
    val partnerSeat: Int?,
    /** Everybody knows that the declarer has no partner. */
    val isDeclarerAlone: Boolean,
    /** Null for the fourth king until somebody has seen it. */
    val calledCard: TarockCard?,
    val isFourthKingCalled: Boolean,
    /** Two halves of three cards while they lie open, else empty. Games without the talon show it after the round. */
    val talon: List<List<TarockCard>>,
    val chosenHalf: Int?,
    /** Tarocks have to be laid away openly. */
    val openlyLaidAway: List<TarockCard>,
    val announcements: List<TarockAnnouncement>,
    val doubles: List<TarockDouble>,
    val trick: List<TarockPlayedCard>,
    val lastWinnerSeat: Int?,
    /** Trischaken: whoever wins the trick gets this one too. */
    val talonCard: TarockCard?,
    /** The hands everybody can see in an open game. */
    val openHands: Map<Int, List<TarockCard>>,
    val result: TarockResult?,
    val totals: List<Int>,
) {
    /**
     * All others have passed: the forehand has to pick a game, also one of those only it can play.
     * Keywords: forehand, passed, bidding, pick, contract, tarock
     */
    val isForehandPicking: Boolean get() = phase == TarockPhase.BIDDING && highestBid == null && passedSeats.size == seats.size - 1

    fun seatOf(userId: String): TarockSeat? = seats.find { it.userId == userId }

    /**
     * What [seat] has bid last, also when somebody has bid more since. Null when it only passed or said nothing yet.
     * Keywords: last, bid, seat, contract, bidding, tarock
     */
    fun lastBidOf(seat: Int): TarockContract? = bids.lastOrNull { it.seat == seat && it.contract != null }?.contract

    fun factorOf(target: TarockTarget): Int = doubles.filter { it.target == target }.maxOfOrNull { it.factor } ?: 1
}

/** The own cards and everything the rules allow right now. */
data class TarockHand(
    /** The table's step this belongs to; it is outdated while they differ. */
    val step: Int,
    val cards: List<TarockCard>,
    /** Holds the called card; the others may not know it yet. */
    val isPartner: Boolean,
    val playable: Set<TarockCard>,
    val bids: List<TarockContract>,
    val canPass: Boolean,
    val callable: List<TarockCard>,
    val canChooseHalf: Boolean,
    val canGiveUp: Boolean,
    val layAwayCount: Int,
    val canLayAway: Set<TarockCard>,
    /** Have to be among the cards laid away. */
    val mustLayAway: Set<TarockCard>,
    val canAnnounce: List<TarockTarget>,
    val canDouble: List<TarockTarget>,
)

data class TarockEnd(val winnerIds: Set<String>, val seats: List<TarockSeat>, val totals: List<Int>, val rounds: Int)

/** Tarock: Königrufen for four. The server knows the rules, the app only shows what is allowed. */
data class TarockMatch(
    val table: TarockTable? = null,
    /** Null for who only watches. */
    val hand: TarockHand? = null,
    /** Set when the match is over. */
    val end: TarockEnd? = null,
) : LiveMatch

sealed interface TarockMove : LiveMove {
    data class Bid(val step: Int, val contract: TarockContract) : TarockMove
    data class Pass(val step: Int) : TarockMove
    data class Call(val step: Int, val card: TarockCard) : TarockMove
    data class TakeHalf(val step: Int, val index: Int) : TarockMove

    /** Pays the game without playing it, because the called king lies in the talon. */
    data class GiveUp(val step: Int) : TarockMove
    data class LayAway(val step: Int, val cards: List<TarockCard>) : TarockMove

    /** Both empty: nothing to say. */
    data class Announce(val step: Int, val bonuses: Set<TarockTarget>, val doubles: Set<TarockTarget>) : TarockMove
    data class Play(val step: Int, val card: TarockCard, val spot: CardSpot? = null) : TarockMove

    /** Takes the seat back from the computer. */
    data object ComeBack : TarockMove
}
