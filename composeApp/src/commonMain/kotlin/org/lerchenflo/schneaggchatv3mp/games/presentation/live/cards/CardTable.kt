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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import kotlin.random.Random
import kotlinx.coroutines.delay
import org.lerchenflo.schneaggchatv3mp.app.theme.readableOn
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text

private const val CARD_SHARE_OF_WIDTH = 0.21f
private const val CARD_SHARE_OF_HEIGHT = 0.25f
private val MAX_TRICK_CARD_WIDTH = 104.dp

private const val TABLE_TINT = 0.35f

/** How far from the middle a card lies: on the side of its player, covering its neighbours only at the corners. */
private const val SPOT_SHARE_OF_WIDTH = 0.9f
private const val SPOT_SHARE_OF_HEIGHT = 0.5f

/** In degrees, so little that every card stays easy to read. */
private const val MAX_TILT = 6.0

private const val PLAY_MILLIS = 280
/** The server waits a little longer before the next trick. */
private const val LOOK_AT_TRICK_MILLIS = 1_500L
private const val COLLECT_MILLIS = 420

/** A card of the running trick and the place of who played it. */
internal data class CardOnTable<T>(val card: T, val place: CardPlace)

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
            .padding(8.dp),
    ) {
        val cardWidth = minOf(maxWidth * CARD_SHARE_OF_WIDTH, maxHeight * CARD_SHARE_OF_HEIGHT * cardRatio, MAX_TRICK_CARD_WIDTH)
        val edge = DpOffset(maxWidth / 2, maxHeight / 2)
        seats()
        trick.forEach { played ->
            key(round, played.card) {
                FlyingCard(
                    place = played.place,
                    winnerPlace = winnerPlace,
                    width = cardWidth,
                    cardRatio = cardRatio,
                    tilt = tiltOf(played.card),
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
    place: CardPlace,
    winnerPlace: CardPlace?,
    width: Dp,
    cardRatio: Float,
    tilt: Float,
    edge: DpOffset,
    picture: @Composable (width: Dp, modifier: Modifier) -> Unit,
) {
    val laidDown = remember { Animatable(0f) }
    val collected = remember { Animatable(0f) }
    LaunchedEffect(Unit) { laidDown.animateTo(1f, tween(PLAY_MILLIS, easing = FastOutSlowInEasing)) }
    LaunchedEffect(winnerPlace) {
        if (winnerPlace == null) return@LaunchedEffect
        delay(LOOK_AT_TRICK_MILLIS)
        collected.animateTo(1f, tween(COLLECT_MILLIS))
    }
    val spot = place.towards(DpOffset(width * SPOT_SHARE_OF_WIDTH, width / cardRatio * SPOT_SHARE_OF_HEIGHT))
    val start = place.towards(edge)
    val end = winnerPlace?.towards(edge) ?: spot
    val density = LocalDensity.current
    val shape = RoundedCornerShape(width * 0.08f)
    picture(
        width,
        Modifier
            .graphicsLayer {
                with(density) {
                    translationX = between(start.x, spot.x, end.x, laidDown.value, collected.value).toPx()
                    translationY = between(start.y, spot.y, end.y, laidDown.value, collected.value).toPx()
                }
                alpha = 1f - collected.value
                rotationZ = tilt * laidDown.value
            }
            .then(if (winnerPlace == place) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape) else Modifier),
    )
}

/** Like laid down by hand: a little different for every card, but the same each time it is drawn. */
private fun tiltOf(card: Any): Float = Random(card.hashCode()).nextDouble(-MAX_TILT, MAX_TILT).toFloat()

private fun CardPlace.towards(distance: DpOffset) = DpOffset(distance.x * direction.first, distance.y * direction.second)

private fun between(start: Dp, spot: Dp, end: Dp, laidDown: Float, collected: Float): Dp =
    start + (spot - start) * laidDown + (end - spot) * collected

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
