package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp

private const val SEAT_SHARE_OF_WIDTH = 0.27f
private val MIN_SEAT_WIDTH = 84.dp
private val MAX_SEAT_WIDTH = 150.dp

/** With the cards beside the name. */
private const val FLAT_SEAT_SHARE_OF_WIDTH = 0.33f
private val MIN_FLAT_SEAT_WIDTH = 132.dp
private val MAX_FLAT_SEAT_WIDTH = 180.dp
private val MAX_FLAT_SEAT_HEIGHT = 60.dp
private const val FLAT_CARD_SHARE = 0.27f

/** Of the width of a seat. */
private const val SMALL_CARD_SHARE = 0.3f
private val MIN_SMALL_CARD_WIDTH = 20.dp

/** Name, picture and bet of a seat, above and below its cards. */
private val SEAT_LINES_HEIGHT = 64.dp
private val SEAT_GAP = 6.dp

private const val OWN_CARD_SHARE_OF_HEIGHT = 0.2f
private val MIN_OWN_CARD_WIDTH = 52.dp
private val MAX_OWN_CARD_WIDTH = 92.dp

/** The own chips below the own cards. */
private val OWN_LINE_HEIGHT = 36.dp

/** The cards of the bank are a little smaller than the own ones. */
private const val BANK_CARD_SHARE = 0.75f

/** From here on there is room to let the lower seats come closer to the middle, like around a half circle. */
private val WIDE_TABLE = 480.dp
private const val BOW_DEPTH = 0.3f

/** Two at one side sit closer together than the edges of the table, as long as they have the room. */
private const val PAIR_SPREAD = 0.6f

/** The other players sit left and right, the bank between them at the top and the own seat between or below them. */
internal class BlackjackSizes(private val width: Dp, height: Dp, private val otherCount: Int, hasOwnSeat: Boolean) {
    val ownCardWidth: Dp = (height * OWN_CARD_SHARE_OF_HEIGHT).coerceIn(MIN_OWN_CARD_WIDTH, MAX_OWN_CARD_WIDTH)
    val bankCardWidth: Dp = ownCardWidth * BANK_CARD_SHARE
    val ownCardsHeight: Dp = ownCardWidth / BLACKJACK_CARD_RATIO

    private val seatsPerSide = (otherCount + 1) / 2
    private val heightPerSeat = height / seatsPerSide.coerceAtLeast(1)

    /** On a low table the cards of the others lie beside their name instead of below it. */
    val hasFlatSeats: Boolean = heightPerSeat < SEAT_LINES_HEIGHT + MIN_SMALL_CARD_WIDTH / BLACKJACK_CARD_RATIO + SEAT_GAP
    val seatWidth: Dp = if (hasFlatSeats) {
        (width * FLAT_SEAT_SHARE_OF_WIDTH).coerceIn(MIN_FLAT_SEAT_WIDTH, MAX_FLAT_SEAT_WIDTH)
    } else {
        (width * SEAT_SHARE_OF_WIDTH).coerceIn(MIN_SEAT_WIDTH, MAX_SEAT_WIDTH)
    }

    /** Smaller when else the seats of one side would cover each other. */
    val smallCardWidth: Dp = if (hasFlatSeats) {
        seatWidth * FLAT_CARD_SHARE
    } else {
        minOf(seatWidth * SMALL_CARD_SHARE, (heightPerSeat - SEAT_LINES_HEIGHT - SEAT_GAP) * BLACKJACK_CARD_RATIO)
    }
    val seatHeight: Dp = if (hasFlatSeats) (heightPerSeat - SEAT_GAP).coerceAtMost(MAX_FLAT_SEAT_HEIGHT) else smallCardWidth / BLACKJACK_CARD_RATIO + SEAT_LINES_HEIGHT
    private val ownHeight = if (hasOwnSeat) ownCardsHeight + OWN_LINE_HEIGHT else 0.dp

    /** On a low table the own seat has to share its height with the others, and there is little room between them. */
    val isOwnBetweenOthers: Boolean = seatHeight * seatsPerSide + ownHeight > height
    private val middleWidth = if (otherCount == 0) width else width - seatWidth * 2

    val othersHeight: Dp = if (isOwnBetweenOthers) height else height - ownHeight
    val ownWidth: Dp = if (isOwnBetweenOthers) middleWidth else width
    val bankWidth: Dp = middleWidth

    private val pairSpread: Float = if (othersHeight > seatHeight) ((seatHeight + SEAT_GAP) / (othersHeight - seatHeight)).coerceIn(PAIR_SPREAD, 1f) else 1f

    /** [index]: how many seats clockwise from the own one, without it. First up the left side, then down the right one. */
    fun isLeft(index: Int): Boolean = index < seatsPerSide

    fun alignmentOf(index: Int): Alignment {
        val isLeft = isLeft(index)
        val seatsOnSide = if (isLeft) seatsPerSide else otherCount - seatsPerSide
        val rowFromTop = if (isLeft) seatsPerSide - 1 - index else index - seatsPerSide
        val depth = if (seatsOnSide == 1) 0.5f else rowFromTop / (seatsOnSide - 1f)
        val spread = if (seatsOnSide == 2) pairSpread else 1f
        val inwards = if (isOwnBetweenOthers || width < WIDE_TABLE) 0f else BOW_DEPTH * depth * depth
        return BiasAlignment(horizontalBias = (1f - inwards) * if (isLeft) -1f else 1f, verticalBias = (depth * 2 - 1f) * spread)
    }
}
