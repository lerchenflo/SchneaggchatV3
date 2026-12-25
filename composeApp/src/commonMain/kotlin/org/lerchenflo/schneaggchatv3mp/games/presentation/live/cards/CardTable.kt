package org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.util.lerp
import kotlin.random.Random
import kotlinx.coroutines.delay
import org.lerchenflo.schneaggchatv3mp.app.theme.readableOn
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CardSpot
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text

private const val CARD_SHARE_OF_WIDTH = 0.21f
private const val CARD_SHARE_OF_HEIGHT = 0.25f
private val MAX_TRICK_CARD_WIDTH = 104.dp

private const val TABLE_TINT = 0.35f

/** How far from the middle a card lies: on the side of its player, covering its neighbours only at the corners. */
private const val SPOT_SHARE_OF_WIDTH = 0.9f
private const val SPOT_SHARE_OF_HEIGHT = 0.5f

/** Closer together, so the name of the player at the top stays free. */
private const val LOW_TABLE_SPOT_SHARE_OF_HEIGHT = 0.4f

/** In degrees, so little that every card stays easy to read. */
private const val MAX_TILT = 6.0

/** So many times more for a card that was dropped anywhere. */
private const val MESSY_TILT = 3f

private const val PLAY_MILLIS = 280
/** The server waits a little longer before the next trick. */
private const val LOOK_AT_TRICK_MILLIS = 1_500L
private const val COLLECT_MILLIS = 420

/** On a lower table two players at one side, or the running trick, would cover the cards below a player. */
private val LOW_TABLE_HEIGHT = 300.dp

/** True on a small phone and on one held sideways. */
internal val LocalIsCardTableLow = compositionLocalOf { false }

/** A card of the running trick and the place of who played it. */
internal data class CardOnTable<T>(val card: T, val place: CardPlace, val spot: CardSpot? = null)

/** A calm tone of the theme's main color, like the felt of a card table. */
internal val cardTableColor: Color
    @Composable get() = lerp(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.primary, TABLE_TINT)

internal val onCardTableColor: Color
    @Composable get() = MaterialTheme.colorScheme.onSurface.readableOn(cardTableColor, textColor = MaterialTheme.colorScheme.onPrimary)

/**
 * The players around the running [trick]. With a [winnerPlace] the trick is over and the cards fly there.
 * [round] tells apart the same card in two rounds; [overlay] lies on top, for example the choice of the trump.
 */
@Composable
internal fun <T : Any> CardTable(
    trick: List<CardOnTable<T>>,
    round: Int,
    winnerPlace: CardPlace?,
    cardRatio: Float,
    cardPicture: @Composable (card: T, width: Dp, modifier: Modifier) -> Unit,
    seats: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(cardTableColor)
            .padding(8.dp)
            .then(LocalCardDrop.current.tableIsHere),
    ) {
        val cardWidth = minOf(maxWidth * CARD_SHARE_OF_WIDTH, maxHeight * CARD_SHARE_OF_HEIGHT * cardRatio, MAX_TRICK_CARD_WIDTH)
        val edge = DpOffset(maxWidth / 2, maxHeight / 2)
        val isLow = maxHeight < LOW_TABLE_HEIGHT
        CompositionLocalProvider(LocalIsCardTableLow provides isLow) { seats() }
        trick.forEach { played ->
            key(round, played.card) {
                FlyingCard(
                    card = played.card,
                    place = played.place,
                    droppedAt = played.spot,
                    winnerPlace = winnerPlace,
                    width = cardWidth,
                    spotHeight = cardWidth / cardRatio * if (isLow) LOW_TABLE_SPOT_SHARE_OF_HEIGHT else SPOT_SHARE_OF_HEIGHT,
                    edge = edge,
                ) { width, cardModifier -> cardPicture(played.card, width, cardModifier) }
            }
        }
        overlay()
    }
}

/** Flies from its player to the middle, and with the finished trick on to the [winnerPlace]. */
@Composable
private fun FlyingCard(
    card: Any,
    place: CardPlace,
    droppedAt: CardSpot?,
    winnerPlace: CardPlace?,
    width: Dp,
    spotHeight: Dp,
    edge: DpOffset,
    picture: @Composable (width: Dp, modifier: Modifier) -> Unit,
) {
    val flight = rememberCardFlight(card)
    val laidDown = remember { Animatable(0f) }
    val collected = remember { Animatable(0f) }
    LaunchedEffect(Unit) { laidDown.animateTo(1f, tween(PLAY_MILLIS, easing = FastOutSlowInEasing)) }
    LaunchedEffect(winnerPlace) {
        if (winnerPlace == null) return@LaunchedEffect
        delay(LOOK_AT_TRICK_MILLIS)
        collected.animateTo(1f, tween(COLLECT_MILLIS))
    }
    val spot = place.towards(DpOffset(width * SPOT_SHARE_OF_WIDTH, spotHeight))
    val end = winnerPlace?.towards(edge)
    val tilt = tiltOf(card) * if (droppedAt != null) MESSY_TILT else 1f
    val shape = RoundedCornerShape(width * 0.08f)
    picture(
        width,
        flight.restsHere
            .graphicsLayer {
                val halfTable = toOffset(edge)
                val lyingAt = droppedAt?.fromMiddle(table = Size(halfTable.x * 2, halfTable.y * 2), card = size) ?: toOffset(spot)
                val laidAt = lerp(flight.start(edge = toOffset(place.towards(edge))), lyingAt, laidDown.value)
                val position = lerp(laidAt, end?.let { toOffset(it) } ?: lyingAt, collected.value)
                translationX = position.x
                translationY = position.y
                scaleX = lerp(flight.startScale, 1f, laidDown.value)
                scaleY = scaleX
                alpha = 1f - collected.value
                rotationZ = tilt * laidDown.value
            }
            .then(if (winnerPlace == place) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape) else Modifier),
    )
}

/** Like laid down by hand: a little different for every card, but the same each time it is drawn. */
private fun tiltOf(card: Any): Float = Random(card.hashCode()).nextDouble(-MAX_TILT, MAX_TILT).toFloat()

private fun CardPlace.towards(distance: DpOffset) = DpOffset(distance.x * direction.first, distance.y * direction.second)

private fun Density.toOffset(distance: DpOffset) = Offset(distance.x.toPx(), distance.y.toPx())

/** A short text in the middle of the table. */
@Composable
internal fun CardTableNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = onCardTableColor,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 180.dp),
    )
}
