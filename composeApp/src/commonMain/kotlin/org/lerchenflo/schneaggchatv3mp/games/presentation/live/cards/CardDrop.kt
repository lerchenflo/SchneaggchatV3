package org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.toSize
import kotlin.math.abs
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CardSpot

/** Of a card, how close another one may come to what has to stay free. */
private const val MAX_COVERING = 0.75f

/** Hands a card over from the hand to the table: where it was let go, until it shows up there. */
internal class CardDrop {
    private var card: Any? = null
    private var place = Rect.Zero

    /** Null until the table is drawn. */
    var table by mutableStateOf<Rect?>(null)
        private set

    /** For the area the cards may lie on. */
    val tableIsHere: Modifier = Modifier.onPlaced { table = it.boundsBeforeClip() }

    fun letGo(card: Any, place: Rect) {
        this.card = card
        this.place = place
    }

    fun take(card: Any): Rect? {
        if (card != this.card) return null
        this.card = null
        return place
    }

    /** Of the card let go last. Null when it was thrown from below the table. */
    fun spotOnTable(): CardSpot? {
        val bounds = table?.takeIf { place.center in it } ?: return null
        val fromMiddle = place.center - bounds.center
        return CardSpot(x = fromMiddle.x / (bounds.width / 2), y = fromMiddle.y / (bounds.height / 2))
    }
}

/** From the middle of the [table] in pixels, so far inside that the whole [card] lies on it: tables differ from screen to screen. */
internal fun CardSpot.fromMiddle(table: Size, card: Size): Offset {
    val reachX = ((table.width - card.width) / 2).coerceAtLeast(0f)
    val reachY = ((table.height - card.height) / 2).coerceAtLeast(0f)
    return Offset(x = (x * table.width / 2).coerceIn(-reachX, reachX), y = (y * table.height / 2).coerceIn(-reachY, reachY))
}

internal fun LayoutCoordinates.boundsBeforeClip() = Rect(positionInRoot(), size.toSize())

internal val LocalCardDrop = staticCompositionLocalOf { CardDrop() }

/** The way of a card to its place on the table, from where the finger let it go. */
internal class CardFlight(private val droppedAt: Rect?) {
    private var restingPlace by mutableStateOf<Rect?>(null)

    /** Seen from the resting place, in pixels. A card nobody dropped comes from [edge]. */
    fun start(edge: Offset): Offset {
        val from = droppedAt ?: return edge
        return from.center - (restingPlace ?: return edge).center
    }

    /** Way from the resting place to where the card lies with [spot]; [keepFree] stays uncovered. */
    fun to(spot: CardSpot, table: Rect?, keepFree: Rect?): Offset {
        val card = restingPlace ?: return Offset.Zero
        val middle = (table ?: return Offset.Zero).center + spot.fromMiddle(table = table.size, card = card.size)
        val isCovering = keepFree != null &&
            abs(middle.x - keepFree.center.x) < card.width * MAX_COVERING && abs(middle.y - keepFree.center.y) < card.height * MAX_COVERING
        return if (isCovering) Offset.Zero else middle - card.center
    }

    /** The cards in the hand are smaller. */
    val startScale: Float
        get() {
            val from = droppedAt ?: return 1f
            return from.width / (restingPlace ?: return 1f).width
        }

    /** Has to stand before the layer that moves the card. */
    val restsHere: Modifier = Modifier.onPlaced { restingPlace = it.boundsBeforeClip() }
}

@Composable
internal fun rememberCardFlight(card: Any): CardFlight {
    val drop = LocalCardDrop.current
    return remember { CardFlight(droppedAt = drop.take(card)) }
}
