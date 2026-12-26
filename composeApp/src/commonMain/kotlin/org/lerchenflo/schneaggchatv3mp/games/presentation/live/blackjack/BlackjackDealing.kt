package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.boundsBeforeClip
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardFlight

/** Between two cards of the same deal. */
private const val DEAL_GAP_MILLIS = 80
private const val FLY_MILLIS = 300
private const val TURN_MILLIS = 280

/** Before the hidden card of the bank turns. The server waits longer before the next one. */
private const val HIDDEN_CARD_PAUSE_MILLIS = 350
private const val HALF_TURN_DEGREES = 180f
private const val START_TILT_DEGREES = -40f

/** Else a turning card would look as if it came out of the screen. */
private const val CAMERA_DISTANCE = 14f

/** Tells the cards on the table apart. The hidden card of the bank has no id, but the bank's cards never change their place. */
internal sealed interface CardKey {
    data class OfPlayer(val cardId: Int) : CardKey
    data class OfBank(val round: Int, val index: Int) : CardKey
}

/** Where the cards and the chips come from, on the screen. */
internal class BlackjackSpots {
    var shoe by mutableStateOf<Rect?>(null)
        private set
    var bank by mutableStateOf<Rect?>(null)
        private set

    val shoeIsHere: Modifier = Modifier.onPlaced { shoe = it.boundsBeforeClip() }
    val bankIsHere: Modifier = Modifier.onPlaced { bank = it.boundsBeforeClip() }
}

/** Which cards have just come out of the shoe. Everything on the [firstTable] already lies there, for who comes later or comes back. */
internal class BlackjackDealing(firstTable: BlackjackTable) {
    private var table = firstTable
    private var lyingCards = firstTable.cardsAsDealt().toSet()
    private var starts = emptyMap<CardKey, Int>()

    /** Whether what shows up now is new on the table. */
    var isUnderWay = false
        private set

    /** Until the cards that came last lie open. */
    val landMillis: Long get() = (starts.values.maxOrNull() ?: 0) + FLY_MILLIS + TURN_MILLIS.toLong()

    /** Not in an effect: a new card asks for its start as soon as it shows up. */
    fun deal(newTable: BlackjackTable) {
        if (newTable === table) return
        table = newTable
        isUnderWay = true
        val cards = table.cardsAsDealt()
        starts = cards.filter { it !in lyingCards }.mapIndexed { index, card -> card to index * DEAL_GAP_MILLIS }.toMap()
        lyingCards = cards.toSet()
    }

    /** In how many milliseconds the card leaves the shoe. Null when it already lies there. */
    fun startOf(card: CardKey): Int? = starts[card]
}

/** The hidden card is the last one of a deal. */
private fun BlackjackTable.cardsAsDealt(): List<CardKey> {
    val playerCards = seats.flatMap { it.hands }.flatMap { it.cards }.map { it.id to CardKey.OfPlayer(it.id) }
    val bankCards = bank.cards.mapIndexed { index, card -> (card?.id ?: Int.MAX_VALUE) to CardKey.OfBank(round, index) }
    return (playerCards + bankCards).sortedBy { (id, _) -> id }.map { (_, key) -> key }
}

/** Slides out of the [shoe] and turns over; the hidden one, null, stays on its face until the bank turns it. [start] as in [BlackjackDealing.startOf]. */
@Composable
internal fun DealtCard(card: BlackjackCard?, start: Int?, width: Dp, shoe: Rect?, modifier: Modifier = Modifier) {
    val flight = remember { CardFlight(droppedAt = shoe) }
    val flown = remember { Animatable(if (start == null) 1f else 0f) }
    val turned = remember { Animatable(if (start == null && card != null) 1f else 0f) }
    val isOpen by remember { derivedStateOf { turned.value >= 0.5f } }
    LaunchedEffect(Unit) {
        flown.animateTo(1f, tween(FLY_MILLIS, delayMillis = start ?: 0, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(card != null) {
        if (card == null) return@LaunchedEffect
        val pause = if (flown.value < 1f) (start ?: 0) + FLY_MILLIS / 2 else HIDDEN_CARD_PAUSE_MILLIS
        turned.animateTo(1f, tween(TURN_MILLIS, delayMillis = pause))
    }
    Box(
        modifier = modifier.then(flight.restsHere).graphicsLayer {
            val position = lerp(flight.start(edge = Offset.Zero), Offset.Zero, flown.value)
            translationX = position.x
            translationY = position.y
            scaleX = lerp(flight.startScale, 1f, flown.value)
            scaleY = scaleX
            rotationZ = START_TILT_DEGREES * (1f - flown.value)
            // The other side goes on where the first one stands on its edge
            rotationY = HALF_TURN_DEGREES * if (turned.value < 0.5f) turned.value else turned.value - 1f
            cameraDistance = CAMERA_DISTANCE * density
            // Still in the shoe
            alpha = if (flown.value == 0f) 0f else 1f
        },
    ) {
        if (card != null && isOpen) BlackjackCardFace(card = card, width = width) else BlackjackCardBack(width = width)
    }
}
