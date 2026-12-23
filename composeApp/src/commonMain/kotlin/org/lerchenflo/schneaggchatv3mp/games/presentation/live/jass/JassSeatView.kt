package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSaidWeis
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.moveMillis
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberShareOfTimeLeft
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_jass_computer
import schneaggchatv3mp.composeapp.generated.resources.live_jass_passed
import schneaggchatv3mp.composeapp.generated.resources.live_jass_weis_points
import schneaggchatv3mp.composeapp.generated.resources.live_member_offline

private val AVATAR_SIZE = 44.dp
private val RING_SIZE = 54.dp
private val SEAT_MAX_WIDTH = 104.dp
private val BACK_WIDTH = 16.dp
private const val FADED_ALPHA = 0.5f

/** The whole table is dealt again, so what was said about the last round is over after its second trick. */
private const val WEIS_SHOWN_TRICKS = 1

/** A player at the table, and what they said: below them, for the own seat beside it, because the own card lies above. */
@Composable
internal fun JassSeatView(state: JassLiveState, table: JassTable, seat: JassSeat, serverNow: () -> Long, modifier: Modifier = Modifier) {
    if (state.placeOf(seat.seat) == JassPlace.BOTTOM) {
        Row(verticalAlignment = Alignment.Bottom, modifier = modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.weight(1f))
            SeatedPlayer(state = state, table = table, seat = seat, serverNow = serverNow)
            SeatBubbles(table = table, seat = seat, modifier = Modifier.weight(1f).padding(start = 8.dp))
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp), modifier = modifier) {
            SeatedPlayer(state = state, table = table, seat = seat, serverNow = serverNow)
            SeatBubbles(table = table, seat = seat)
        }
    }
}

/** Weis and bid of a player. */
@Composable
private fun SeatBubbles(table: JassTable, seat: JassSeat, modifier: Modifier = Modifier) {
    val weis = table.weis.find { it.seat == seat.seat }?.takeIf { table.finishedTricks <= WEIS_SHOWN_TRICKS }
    Column(modifier = modifier) {
        WeisBubble(weis)
        BidBubble(table = table, seat = seat.seat)
    }
}

/** Picture with the time left around it, trump they chose, name and cards left. */
@Composable
private fun SeatedPlayer(state: JassLiveState, table: JassTable, seat: JassSeat, serverNow: () -> Long) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.widthIn(max = SEAT_MAX_WIDTH),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (table.currentSeat == seat.seat) {
                val timeLeft = rememberShareOfTimeLeft(table.phaseEndsAt, state.lobby.moveMillis, serverNow)
                CircularProgressIndicator(progress = { timeLeft.value }, modifier = Modifier.size(RING_SIZE))
            }
            SeatPicture(state = state, seat = seat, modifier = Modifier.padding((RING_SIZE - AVATAR_SIZE) / 2))
            val call = table.callOf(seat.seat)
            if (call != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp),
                ) {
                    JassCallSign(call = call, size = 22.dp, modifier = Modifier.padding(3.dp))
                }
            }
        }
        Text(
            text = seat.name(state),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold.takeIf { table.currentSeat == seat.seat },
            color = onJassTableColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        // The own cards lie open below the table
        if (seat.userId != state.ownUserId) CardBacks(count = seat.cardCount)
    }
}

/** Name of a person or of the computer player. */
@Composable
internal fun JassSeat.name(state: JassLiveState): String =
    if (userId == null) stringResource(Res.string.live_jass_computer) else state.users[userId]?.name.text()

@Composable
private fun SeatPicture(state: JassLiveState, seat: JassSeat, modifier: Modifier = Modifier) {
    if (seat.userId == null) {
        LiveAvatar(user = null, isBot = true, size = AVATAR_SIZE, modifier = modifier)
        return
    }
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        val isThere = seat.isConnected && !seat.isAway
        LiveAvatar(user = state.users[seat.userId], size = AVATAR_SIZE, modifier = Modifier.alpha(if (isThere) 1f else FADED_ALPHA))
        if (!isThere) {
            Icon(
                imageVector = if (seat.isConnected) Icons.Default.SmartToy else Icons.Default.WifiOff,
                contentDescription = stringResource(if (seat.isConnected) Res.string.live_jass_computer else Res.string.live_member_offline),
                tint = onJassTableColor,
            )
        }
    }
}

@Composable
private fun CardBacks(count: Int) {
    // As high without cards, so the player doesn't move after the last trick
    Row(horizontalArrangement = Arrangement.spacedBy(-BACK_WIDTH * 0.6f), modifier = Modifier.height(BACK_WIDTH / JASS_CARD_RATIO)) {
        repeat(count) { JassCardBack(width = BACK_WIDTH) }
    }
}

/** What the player has said in the bidding. */
@Composable
private fun BidBubble(table: JassTable, seat: Int) {
    val steigern = table.steigern?.takeIf { table.phase == JassPhase.BIDDING || table.phase == JassPhase.PASSED_OUT } ?: return
    val isHighest = steigern.highestSeat == seat
    val text = when {
        isHighest -> steigern.highestBid?.toString()
        seat in steigern.passedSeats -> stringResource(Res.string.live_jass_passed)
        else -> null
    }
    if (text == null) return
    Text(
        text = text,
        style = if (isHighest) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold.takeIf { isHighest },
        color = if (isHighest) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .background(if (isHighest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** First only the points, after the first trick also the cards. */
@Composable
private fun WeisBubble(weis: JassSaidWeis?) {
    AnimatedVisibility(visible = weis != null, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
        if (weis == null) return@AnimatedVisibility
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium).padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = stringResource(Res.string.live_jass_weis_points, weis.points),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            weis.cards.forEach { WeisCards(cards = it, cardWidth = 24.dp) }
        }
    }
}

@Composable
private fun WeisCards(cards: List<JassCard>, cardWidth: Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(-cardWidth * 0.4f)) {
        cards.forEach { JassCardImage(card = it, width = cardWidth) }
    }
}

@Preview
@Composable
private fun JassSeatViewPreview() {
    val state = previewJassState(phase = JassPhase.PLAYING)
    SchneaggchatTheme {
        Row(modifier = Modifier.background(jassTableColor).padding(16.dp)) {
            state.table?.let { table -> table.seats.forEach { JassSeatView(state, table, it, serverNow = { 0L }) } }
        }
    }
}
