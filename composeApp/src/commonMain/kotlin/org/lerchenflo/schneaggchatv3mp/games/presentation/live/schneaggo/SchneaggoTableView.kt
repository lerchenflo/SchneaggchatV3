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
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import kotlin.random.Random
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoEventKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.cardTableColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.onCardTableColor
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
        modifier = modifier.clip(MaterialTheme.shapes.extraLarge).background(cardTableColor).padding(8.dp),
    ) {
        val cardWidth = minOf(maxWidth * CARD_SHARE_OF_WIDTH, maxHeight * CARD_SHARE_OF_HEIGHT * SCHNEAGGO_CARD_RATIO, MAX_CARD_WIDTH)
        val flightHeight = maxHeight / 2
        val ownSeat = state.ownSeat?.seat
        Text(
            text = table.lastEvent?.let { eventText(state, table, it) }.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = onCardTableColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(cardWidth * 0.4f), verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DrawPile(table = table, ownSeat = ownSeat, canDraw = state.options?.canDraw == true, cardWidth = cardWidth, flightHeight = flightHeight, onDrawClick = onDrawClick)
                Text(
                    text = drawText(table),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold.takeIf { table.drawSum > 0 },
                    color = onCardTableColor,
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PlayedCards(table = table, isFromOwnHand = table.lastEvent?.seat == ownSeat, cardWidth = cardWidth, flightHeight = flightHeight)
                ColorToPlay(color = table.color)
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
private fun ColorToPlay(color: SchneaggoColor) {
    Surface(color = color.cardColor, contentColor = color.onCardColor, shape = CircleShape) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)) {
            Icon(imageVector = color.sign, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(text = stringResource(color.title), style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** The last cards on top of each other; a new one flies in from who played it. */
@Composable
private fun PlayedCards(table: SchneaggoTable, isFromOwnHand: Boolean, cardWidth: Dp, flightHeight: Dp) {
    val pile = remember(table.round) { mutableStateListOf(table.topCard) }
    val firstCard = remember(table.round) { table.topCard }
    LaunchedEffect(table.topCard) {
        if (pile.lastOrNull() == table.topCard) return@LaunchedEffect
        pile.remove(table.topCard)
        pile.add(table.topCard)
        if (pile.size > PILE_SIZE) pile.removeAt(0)
    }
    Box {
        pile.forEach { card ->
            key(card.id) { PlayedCard(card = card, isLyingThere = card == firstCard, isFromOwnHand = isFromOwnHand, width = cardWidth, flightHeight = flightHeight) }
        }
    }
}

@Composable
private fun PlayedCard(card: SchneaggoCard, isLyingThere: Boolean, isFromOwnHand: Boolean, width: Dp, flightHeight: Dp) {
    val laidDown = remember { Animatable(if (isLyingThere) 1f else 0f) }
    val startHeight = remember { if (isFromOwnHand) flightHeight else -flightHeight }
    val tilt = remember { Random(card.id).nextDouble(-MAX_TILT, MAX_TILT).toFloat() }
    LaunchedEffect(Unit) { laidDown.animateTo(1f, tween(PLAY_MILLIS, easing = FastOutSlowInEasing)) }
    SchneaggoCardFace(
        card = card,
        width = width,
        modifier = Modifier.graphicsLayer {
            translationY = startHeight.toPx() * (1f - laidDown.value)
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
