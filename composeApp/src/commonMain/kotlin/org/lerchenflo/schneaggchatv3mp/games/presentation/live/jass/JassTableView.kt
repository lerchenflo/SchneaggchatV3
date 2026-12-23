package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassRank
import kotlin.random.Random
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.app.theme.readableOn
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPlayedCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable

private const val CARD_SHARE_OF_WIDTH = 0.21f
private const val CARD_SHARE_OF_HEIGHT = 0.25f
private val MAX_TRICK_CARD_WIDTH = 104.dp

private const val TABLE_TINT = 0.35f

/** With five players the lower two sit below the middle, where the bids and choices show. */
private const val LOW_SEAT_BIAS = 0.65f

/** How far from the middle a card lies: on the side of its player, covering its neighbours only at the corners. */
private const val SPOT_SHARE_OF_WIDTH = 0.9f
private const val SPOT_SHARE_OF_HEIGHT = 0.5f

/** In degrees, so little that every card stays easy to read. */
private const val MAX_TILT = 6.0

private const val PLAY_MILLIS = 280
/** The server waits a little longer before the next trick. */
private const val LOOK_AT_TRICK_MILLIS = 3_000L
private const val COLLECT_MILLIS = 420

private val JassPlace.alignment: Alignment
    get() = when (this) {
        JassPlace.BOTTOM -> Alignment.BottomCenter
        JassPlace.LOW_LEFT -> BiasAlignment(-1f, LOW_SEAT_BIAS)
        JassPlace.LEFT -> Alignment.CenterStart
        JassPlace.TOP_LEFT -> Alignment.TopStart
        JassPlace.TOP -> Alignment.TopCenter
        JassPlace.TOP_RIGHT -> Alignment.TopEnd
        JassPlace.RIGHT -> Alignment.CenterEnd
        JassPlace.LOW_RIGHT -> BiasAlignment(1f, LOW_SEAT_BIAS)
    }

/** From the middle of the table towards the player, to the right and down. */
private val JassPlace.direction: Pair<Float, Float>
    get() = when (this) {
        JassPlace.BOTTOM -> 0f to 1f
        JassPlace.LOW_LEFT -> -1f to 0.3f
        JassPlace.LEFT -> -1f to 0f
        JassPlace.TOP_LEFT -> -0.8f to -0.8f
        JassPlace.TOP -> 0f to -1f
        JassPlace.TOP_RIGHT -> 0.8f to -0.8f
        JassPlace.RIGHT -> 1f to 0f
        JassPlace.LOW_RIGHT -> 1f to 0.3f
    }

/** A calm tone of the theme's main color, like the felt of a card table. */
internal val jassTableColor: Color
    @Composable get() = lerp(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.primary, TABLE_TINT)

internal val onJassTableColor: Color
    @Composable get() = MaterialTheme.colorScheme.onSurface.readableOn(jassTableColor, textColor = MaterialTheme.colorScheme.onPrimary)

/** The players around the running trick. [overlay] lies on top, for example the choice of the trump. */
@Composable
internal fun JassTableView(
    state: JassLiveState,
    table: JassTable,
    serverNow: () -> Long,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(jassTableColor)
            .padding(8.dp),
    ) {
        val cardWidth = minOf(maxWidth * CARD_SHARE_OF_WIDTH, maxHeight * CARD_SHARE_OF_HEIGHT * JASS_CARD_RATIO, MAX_TRICK_CARD_WIDTH)
        val edge = DpOffset(maxWidth / 2, maxHeight / 2)
        table.seats.forEach { seat ->
            val place = state.placeOf(seat.seat)
            JassSeatView(
                state = state,
                table = table,
                seat = seat,
                serverNow = serverNow,
                modifier = Modifier.align(place.alignment),
            )
        }
        val collectedBy = table.lastWinnerSeat?.takeIf { table.phase == JassPhase.TRICK_DONE || table.phase == JassPhase.ROUND_DONE || table.phase == JassPhase.MATCH_DONE }
        table.trick.forEach { played ->
            key(table.round, played.card) {
                TrickCard(
                    played = played,
                    place = state.placeOf(played.seat),
                    winnerPlace = collectedBy?.let(state::placeOf),
                    isWinner = played.seat == collectedBy,
                    width = cardWidth,
                    edge = edge,
                )
            }
        }
        overlay()
    }
}

/** Flies from its player to the middle, and with the finished trick on to the [winnerPlace]. */
@Composable
private fun TrickCard(played: JassPlayedCard, place: JassPlace, winnerPlace: JassPlace?, isWinner: Boolean, width: Dp, edge: DpOffset) {
    val laidDown = remember { Animatable(0f) }
    val collected = remember { Animatable(0f) }
    LaunchedEffect(Unit) { laidDown.animateTo(1f, tween(PLAY_MILLIS, easing = FastOutSlowInEasing)) }
    LaunchedEffect(winnerPlace) {
        if (winnerPlace == null) return@LaunchedEffect
        delay(LOOK_AT_TRICK_MILLIS)
        collected.animateTo(1f, tween(COLLECT_MILLIS))
    }
    val spot = place.towards(DpOffset(width * SPOT_SHARE_OF_WIDTH, width / JASS_CARD_RATIO * SPOT_SHARE_OF_HEIGHT))
    val start = place.towards(edge)
    val end = winnerPlace?.towards(edge) ?: spot
    val density = LocalDensity.current
    val shape = RoundedCornerShape(width * 0.08f)
    JassCardImage(
        card = played.card,
        width = width,
        modifier = Modifier
            .graphicsLayer {
                with(density) {
                    translationX = between(start.x, spot.x, end.x, laidDown.value, collected.value).toPx()
                    translationY = between(start.y, spot.y, end.y, laidDown.value, collected.value).toPx()
                }
                alpha = 1f - collected.value
                rotationZ = played.card.tilt * laidDown.value
            }
            .then(if (isWinner) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape) else Modifier),
    )
}

/** Like laid down by hand: a little different for every card, but the same each time it is drawn. */
private val JassCard.tilt: Float
    get() = Random(suit.ordinal * JassRank.entries.size + rank.ordinal).nextDouble(-MAX_TILT, MAX_TILT).toFloat()

private fun JassPlace.towards(distance: DpOffset) = DpOffset(distance.x * direction.first, distance.y * direction.second)

private fun between(start: Dp, spot: Dp, end: Dp, laidDown: Float, collected: Float): Dp =
    start + (spot - start) * laidDown + (end - spot) * collected

@Preview
@Composable
private fun JassTableViewPreview() {
    val state = previewJassState()
    SchneaggchatTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            state.table?.let {
                JassTableView(state = state, table = it, serverNow = { 0L }, modifier = Modifier.fillMaxWidth().height(420.dp))
            }
        }
    }
}
