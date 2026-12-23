package org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment

/** Where a seat is on the screen, clockwise from the own one. */
enum class CardPlace { BOTTOM, LOW_LEFT, LEFT, TOP_LEFT, TOP, TOP_RIGHT, RIGHT, LOW_RIGHT }

private val PLACES_OF_THREE = listOf(CardPlace.BOTTOM, CardPlace.TOP_LEFT, CardPlace.TOP_RIGHT)
private val PLACES_OF_FOUR = listOf(CardPlace.BOTTOM, CardPlace.LEFT, CardPlace.TOP, CardPlace.RIGHT)
private val PLACES_OF_FIVE = listOf(CardPlace.BOTTOM, CardPlace.LOW_LEFT, CardPlace.TOP_LEFT, CardPlace.TOP_RIGHT, CardPlace.LOW_RIGHT)

/** With five players the lower two sit below the middle, where the bids and choices show. */
private const val LOW_SEAT_BIAS = 0.65f

/** [clockwiseFromOwn]: how many seats further than the one at the bottom. */
fun cardPlaceOf(clockwiseFromOwn: Int, seatCount: Int): CardPlace {
    val places = when (seatCount) {
        3 -> PLACES_OF_THREE
        5 -> PLACES_OF_FIVE
        else -> PLACES_OF_FOUR
    }
    return places[clockwiseFromOwn.mod(places.size)]
}

internal val CardPlace.alignment: Alignment
    get() = when (this) {
        CardPlace.BOTTOM -> Alignment.BottomCenter
        CardPlace.LOW_LEFT -> BiasAlignment(-1f, LOW_SEAT_BIAS)
        CardPlace.LEFT -> Alignment.CenterStart
        CardPlace.TOP_LEFT -> Alignment.TopStart
        CardPlace.TOP -> Alignment.TopCenter
        CardPlace.TOP_RIGHT -> Alignment.TopEnd
        CardPlace.RIGHT -> Alignment.CenterEnd
        CardPlace.LOW_RIGHT -> BiasAlignment(1f, LOW_SEAT_BIAS)
    }

/** From the middle of the table towards the player, to the right and down. */
internal val CardPlace.direction: Pair<Float, Float>
    get() = when (this) {
        CardPlace.BOTTOM -> 0f to 1f
        CardPlace.LOW_LEFT -> -1f to 0.3f
        CardPlace.LEFT -> -1f to 0f
        CardPlace.TOP_LEFT -> -0.8f to -0.8f
        CardPlace.TOP -> 0f to -1f
        CardPlace.TOP_RIGHT -> 0.8f to -0.8f
        CardPlace.RIGHT -> 1f to 0f
        CardPlace.LOW_RIGHT -> 1f to 0.3f
    }
