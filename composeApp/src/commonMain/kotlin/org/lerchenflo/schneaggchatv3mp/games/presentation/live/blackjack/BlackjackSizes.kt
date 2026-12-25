package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp

private const val SEAT_SHARE_OF_WIDTH = 0.27f
private val MIN_SEAT_WIDTH = 84.dp
private val MAX_SEAT_WIDTH = 150.dp

/** Of the width of a seat. */
private const val SMALL_CARD_SHARE = 0.3f
private val MIN_SMALL_CARD_WIDTH = 20.dp

/** Name, picture and bet of a seat, above and below its cards. */
private val SEAT_LINES_HEIGHT = 62.dp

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

/** Two at one side sit closer together than the edges of the table. */
private const val PAIR_SPREAD = 0.6f

/** The other players sit left and right, the bank between them at the top and the own seat between or below them. */
internal class BlackjackSizes(private val width: Dp, height: Dp, private val otherCount: Int, hasOwnSeat: Boolean) {
    val seatWidth: Dp = (width * SEAT_SHARE_OF_WIDTH).coerceIn(MIN_SEAT_WIDTH, MAX_SEAT_WIDTH)
    val ownCardWidth: Dp = (height * OWN_CARD_SHARE_OF_HEIGHT).coerceIn(MIN_OWN_CARD_WIDTH, MAX_OWN_CARD_WIDTH)
    val bankCardWidth: Dp = ownCardWidth * BANK_CARD_SHARE
    val ownCardsHeight: Dp = ownCardWidth / BLACKJACK_CARD_RATIO

    private val seatsPerSide = (otherCount + 1) / 2

    /** Smaller when else the seats of one side would cover each other. */
    val smallCardWidth: Dp =
        minOf(seatWidth * SMALL_CARD_SHARE, (height / seatsPerSide.coerceAtLeast(1) - SEAT_LINES_HEIGHT) * BLACKJACK_CARD_RATIO).coerceAtLeast(MIN_SMALL_CARD_WIDTH)
    private val seatHeight = smallCardWidth / BLACKJACK_CARD_RATIO + SEAT_LINES_HEIGHT
    private val ownHeight = if (hasOwnSeat) ownCardsHeight + OWN_LINE_HEIGHT else 0.dp

    /** On a low table the own seat has to share its height with the others. */
    private val isOwnBetweenOthers = seatHeight * seatsPerSide + ownHeight > height
    private val middleWidth = if (otherCount == 0) width else width - seatWidth * 2

    val othersHeight: Dp = if (isOwnBetweenOthers) height else height - ownHeight
    val ownWidth: Dp = if (isOwnBetweenOthers) middleWidth else width
    val bankWidth: Dp = middleWidth

    /** [index]: how many seats clockwise from the own one, without it. First up the left side, then down the right one. */
    fun alignmentOf(index: Int): Alignment {
        val isLeft = index < seatsPerSide
        val seatsOnSide = if (isLeft) seatsPerSide else otherCount - seatsPerSide
        val rowFromTop = if (isLeft) seatsPerSide - 1 - index else index - seatsPerSide
        val depth = if (seatsOnSide == 1) 0.5f else rowFromTop / (seatsOnSide - 1f)
        val spread = if (seatsOnSide == 2) PAIR_SPREAD else 1f
        val inwards = if (isOwnBetweenOthers || width < WIDE_TABLE) 0f else BOW_DEPTH * depth * depth
        return BiasAlignment(horizontalBias = (1f - inwards) * if (isLeft) -1f else 1f, verticalBias = (depth * 2 - 1f) * spread)
    }
}
