package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import kotlin.random.Random
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CardSpot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.hasMessyPile
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoEventKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.boundsBeforeClip
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.cardTableColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.LocalCardDrop
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.onCardTableColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.rememberCardFlight
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LivePlayerStrip
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_backwards
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_draw
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_draw_sum
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_event_all_draw
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_event_caught
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_event_drew
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_event_jump
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_event_pass_on
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_event_thrown_in
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_forwards
import schneaggchatv3mp.composeapp.generated.resources.Res

private const val CARD_SHARE_OF_WIDTH = 0.24f
private const val CARD_SHARE_OF_HEIGHT = 0.5f
private val MAX_CARD_WIDTH = 110.dp

/** Cards of the pile that still peek out below the top one. */
private const val PILE_SIZE = 3
private const val MAX_TILT = 9.0

/** Cards lying around, more would only hide each other. */
private const val MESSY_PILE_SIZE = 15
private const val MESSY_TILT = 25.0

private const val PLAY_MILLIS = 260
private const val DRAW_MILLIS = 420
private const val DRAW_GAP_MILLIS = 70

/** More cards than this don't fly one by one. */
private const val MAX_FLYING_CARDS = 6

/** Everybody in turn order, with their number of cards, and where the game goes. */
@Composable
internal fun SchneaggoPlayerRow(state: SchneaggoState, table: SchneaggoTable, modifier: Modifier = Modifier) {
    val seats = table.seats.associateBy { it.userId }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        Icon(
            imageVector = if (table.isClockwise) Icons.AutoMirrored.Filled.ArrowForward else Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(if (table.isClockwise) Res.string.live_schneaggo_forwards else Res.string.live_schneaggo_backwards),
            tint = MaterialTheme.colorScheme.primary,
        )
        LivePlayerStrip(
            userIds = table.seats.map { it.userId },
            users = state.users,
            isOut = { userId -> seats[userId]?.let { it.isAway || !it.isConnected } == true },
            activeUserId = table.seats.find { it.seat == table.currentSeat }?.userId,
            modifier = Modifier.weight(1f),
        ) { userId -> seats[userId]?.let { CardCountBadge(count = it.cardCount) } }
    }
}

/** Red at the last card. */
@Composable
private fun BoxScope.CardCountBadge(count: Int) {
    val isLast = count == 1
    Surface(
        shape = CircleShape,
        color = if (isLast) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primaryContainer,
        contentColor = if (isLast) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.align(Alignment.BottomEnd),
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 18.dp).padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}

/** Draw pile and played cards, with what just happened above and the color to play below. [overlay] lies on top. */
@Composable
internal fun SchneaggoTableView(
    state: SchneaggoState,
    table: SchneaggoTable,
    onDrawClick: () -> Unit,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier.clip(MaterialTheme.shapes.extraLarge).background(cardTableColor).padding(8.dp).then(LocalCardDrop.current.tableIsHere),
    ) {
        val cardWidth = minOf(maxWidth * CARD_SHARE_OF_WIDTH, maxHeight * CARD_SHARE_OF_HEIGHT * SCHNEAGGO_CARD_RATIO, MAX_CARD_WIDTH)
        val flightHeight = maxHeight / 2
        var drawPile by remember { mutableStateOf<Rect?>(null) }
        val ownSeat = state.ownSeat?.seat
        Text(
            text = table.lastEvent?.let { eventText(state, table, it) }.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = onCardTableColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.4f), verticalAlignment = Alignment.CenterVertically) {
            // Above cards that lie anywhere
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.zIndex(1f).onPlaced { drawPile = it.boundsBeforeClip() },
            ) {
                DrawPile(table = table, ownSeat = ownSeat, canDraw = state.options?.canDraw == true, cardWidth = cardWidth, flightHeight = flightHeight, onDrawClick = onDrawClick)
                Text(
                    text = drawText(table),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold.takeIf { table.drawSum > 0 },
                    color = onCardTableColor,
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PlayedCards(
                    table = table,
                    isFromOwnHand = table.lastEvent?.seat == ownSeat,
                    isMessy = state.lobby.hasMessyPile,
                    drawPile = drawPile,
                    cardWidth = cardWidth,
                    flightHeight = flightHeight,
                )
                ColorToPlay(color = table.color, modifier = Modifier.zIndex(1f))
            }
        }
        overlay()
    }
}

@Composable
internal fun drawText(table: SchneaggoTable): String =
    if (table.drawSum > 0) stringResource(Res.string.live_schneaggo_draw_sum, table.drawSum) else stringResource(Res.string.live_schneaggo_draw)

/** On a black card nobody could see the color otherwise. */
@Composable
private fun ColorToPlay(color: SchneaggoColor, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = color.cardColor, contentColor = color.onCardColor, shape = CircleShape) {
        Text(text = stringResource(color.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp))
    }
}

private class PlayedPile {
    private var cards = emptyList<LyingCard>()

    fun withOnTop(card: LyingCard, maxSize: Int): List<LyingCard> {
        cards = (cards.filter { it.card != card.card } + card).takeLast(maxSize)
        return cards
    }
}

/** [spot]: where it was dropped, null on the pile. */
private data class LyingCard(val card: SchneaggoCard, val spot: CardSpot?)

/** The last cards on top of each other; a new one flies in from who played it. */
@Composable
private fun PlayedCards(table: SchneaggoTable, isFromOwnHand: Boolean, isMessy: Boolean, drawPile: Rect?, cardWidth: Dp, flightHeight: Dp) {
    val pile = remember(table.round) { PlayedPile() }
    val firstCard = remember(table.round) { table.topCard }
    // Not in an effect: the card has already left the hand and would be nowhere for a moment
    val cards = remember(pile, table.topCard) {
        val spot = table.lastEvent?.takeIf { it.card == table.topCard }?.spot
        pile.withOnTop(LyingCard(table.topCard, spot), maxSize = if (isMessy) MESSY_PILE_SIZE else PILE_SIZE)
    }
    Box {
        cards.forEach { lying ->
            key(lying.card.id) {
                PlayedCard(
                    lying = lying,
                    isLyingThere = lying.card == firstCard,
                    isFromOwnHand = isFromOwnHand,
                    drawPile = drawPile,
                    width = cardWidth,
                    flightHeight = flightHeight,
                )
            }
        }
    }
}

@Composable
private fun PlayedCard(lying: LyingCard, isLyingThere: Boolean, isFromOwnHand: Boolean, drawPile: Rect?, width: Dp, flightHeight: Dp) {
    val flight = rememberCardFlight(lying.card)
    val table = LocalCardDrop.current.table
    val laidDown = remember { Animatable(if (isLyingThere) 1f else 0f) }
    val startHeight = remember { if (isFromOwnHand) flightHeight else -flightHeight }
    val maxTilt = if (lying.spot != null) MESSY_TILT else MAX_TILT
    val tilt = remember { Random(lying.card.id).nextDouble(-maxTilt, maxTilt).toFloat() }
    LaunchedEffect(Unit) { laidDown.animateTo(1f, tween(PLAY_MILLIS, easing = FastOutSlowInEasing)) }
    SchneaggoCardFace(
        card = lying.card,
        width = width,
        modifier = flight.restsHere.graphicsLayer {
            val lyingAt = lying.spot?.let { flight.to(spot = it, table = table, keepFree = drawPile) } ?: Offset.Zero
            val position = lerp(flight.start(edge = Offset(x = 0f, y = startHeight.toPx())), lyingAt, laidDown.value)
            translationX = position.x
            translationY = position.y
            scaleX = lerp(flight.startScale, 1f, laidDown.value)
            scaleY = scaleX
            rotationZ = tilt * laidDown.value
        },
    )
}

@Composable
private fun DrawPile(table: SchneaggoTable, ownSeat: Int?, canDraw: Boolean, cardWidth: Dp, flightHeight: Dp, onDrawClick: () -> Unit) {
    val drawing = table.drawing
    val move = table.step to table.lastEvent
    val firstMove = remember { move }
    Box {
        SchneaggoCardBack(width = cardWidth, modifier = Modifier.clickable(enabled = canDraw, onClickLabel = stringResource(Res.string.live_schneaggo_draw), onClick = onDrawClick))
        // Who comes back later doesn't see the last move again
        if (drawing != null && move != firstMove) {
            key(move) {
                repeat(drawing.count) { index ->
                    DrawnCard(delayMillis = index * DRAW_GAP_MILLIS, width = cardWidth, distance = if (ownSeat in drawing.seats) flightHeight else -flightHeight)
                }
            }
        }
    }
}

@Composable
private fun DrawnCard(delayMillis: Int, width: Dp, distance: Dp) {
    val flown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { flown.animateTo(1f, tween(DRAW_MILLIS, delayMillis, FastOutSlowInEasing)) }
    SchneaggoCardBack(
        width = width,
        modifier = Modifier.graphicsLayer {
            translationY = distance.toPx() * flown.value
            alpha = 1f - flown.value
        },
    )
}

private class Drawing(val seats: Set<Int>, val count: Int)

/** Null when nobody had to draw in the last move. */
private val SchneaggoTable.drawing: Drawing?
    get() {
        val event = lastEvent ?: return null
        if (event.card?.kind == SchneaggoKind.ALL_DRAW) return Drawing(seats = seats.map { it.seat }.toSet() - event.seat, count = 1)
        if (event.drawnCount == 0) return null
        return Drawing(seats = setOf(event.targetSeat ?: event.seat), count = event.drawnCount.coerceAtMost(MAX_FLYING_CARDS))
    }

/** Only what can't be seen on the cards. */
@Composable
private fun eventText(state: SchneaggoState, table: SchneaggoTable, event: SchneaggoEvent): String {
    val name = state.nameOf(table, event.seat)
    val targetName = event.targetSeat?.let { state.nameOf(table, it) }
    return when {
        event.kind == SchneaggoEventKind.CAUGHT ->
            pluralStringResource(Res.plurals.live_schneaggo_event_caught, event.drawnCount, targetName ?: name, event.drawnCount)
        event.card?.kind == SchneaggoKind.ALL_DRAW -> stringResource(Res.string.live_schneaggo_event_all_draw, name)
        event.card?.kind == SchneaggoKind.PASS_ON -> stringResource(Res.string.live_schneaggo_event_pass_on, name)
        event.card?.kind == SchneaggoKind.JUMP && targetName != null -> stringResource(Res.string.live_schneaggo_event_jump, name, targetName)
        event.drawnCount > 0 -> pluralStringResource(Res.plurals.live_schneaggo_event_drew, event.drawnCount, targetName ?: name, event.drawnCount)
        event.kind == SchneaggoEventKind.THROWN_IN -> stringResource(Res.string.live_schneaggo_event_thrown_in, name)
        else -> ""
    }
}

@Composable
internal fun SchneaggoState.nameOf(table: SchneaggoTable, seat: Int): String = users[table.seats.find { it.seat == seat }?.userId]?.name.text()
