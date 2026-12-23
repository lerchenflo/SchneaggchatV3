package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSteigern
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.STEIGERN_BID_STEP
import org.lerchenflo.schneaggchatv3mp.games.domain.live.STEIGERN_MAX_BID
import org.lerchenflo.schneaggchatv3mp.games.domain.live.STEIGERN_MIDDLE_CARDS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardBack
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.live_jass_bid
import schneaggchatv3mp.composeapp.generated.resources.live_jass_call_partner
import schneaggchatv3mp.composeapp.generated.resources.live_jass_got_card
import schneaggchatv3mp.composeapp.generated.resources.live_jass_lay_away
import schneaggchatv3mp.composeapp.generated.resources.live_jass_lay_away_title
import schneaggchatv3mp.composeapp.generated.resources.live_jass_lays_away
import schneaggchatv3mp.composeapp.generated.resources.live_jass_looks_for_partner
import schneaggchatv3mp.composeapp.generated.resources.live_jass_moved
import schneaggchatv3mp.composeapp.generated.resources.live_jass_no_bid
import schneaggchatv3mp.composeapp.generated.resources.live_jass_partner_title
import schneaggchatv3mp.composeapp.generated.resources.live_jass_partners
import schneaggchatv3mp.composeapp.generated.resources.live_jass_pass
import schneaggchatv3mp.composeapp.generated.resources.live_jass_swap
import schneaggchatv3mp.composeapp.generated.resources.live_jass_wish_title
import schneaggchatv3mp.composeapp.generated.resources.live_jass_wishes
import schneaggchatv3mp.composeapp.generated.resources.Res

private val PANEL_WIDTH = 300.dp
private val MIDDLE_CARD_WIDTH = 42.dp
private val WISH_CARD_WIDTH = 32.dp
private const val NOT_WISHED_SHADE = 0.35f
private const val BIG_BID_STEP = 50

/** The cards to win, the bid to beat, and on the own turn how to beat it. */
@Composable
internal fun JassBiddingPanel(state: JassLiveState, table: JassTable, onAction: (JassLiveAction) -> Unit, modifier: Modifier = Modifier) {
    val steigern = table.steigern ?: return
    SteigernPanel(modifier) {
        // Five players have no cards in the middle
        if (steigern.middle.isNotEmpty()) MiddleCards(steigern)
        val bidder = table.seats.find { it.seat == steigern.highestSeat }
        Text(
            text = if (bidder == null) stringResource(Res.string.live_jass_no_bid) else "${bidder.name(state)}: ${steigern.highestBid}",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        val nextBid = steigern.nextBid
        if (state.canBid && nextBid != null) BidControls(nextBid = nextBid, onAction = onAction)
    }
}

@Composable
private fun BidControls(nextBid: Int, onAction: (JassLiveAction) -> Unit) {
    var points by remember(nextBid) { mutableIntStateOf(nextBid) }
    fun change(by: Int) {
        points = (points + by).coerceIn(nextBid, STEIGERN_MAX_BID)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        BidStepButton(by = -BIG_BID_STEP, isEnabled = points > nextBid, onClick = ::change)
        BidStepButton(by = -STEIGERN_BID_STEP, isEnabled = points > nextBid, onClick = ::change)
        Text(
            text = points.toString(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        BidStepButton(by = STEIGERN_BID_STEP, isEnabled = points < STEIGERN_MAX_BID, onClick = ::change)
        BidStepButton(by = BIG_BID_STEP, isEnabled = points < STEIGERN_MAX_BID, onClick = ::change)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NormalButton(text = stringResource(Res.string.live_jass_pass), onClick = { onAction(JassLiveAction.OnPassClick) }, primary = false)
        NormalButton(text = stringResource(Res.string.live_jass_bid, points), onClick = { onAction(JassLiveAction.OnBidClick(points)) })
    }
}

@Composable
private fun BidStepButton(by: Int, isEnabled: Boolean, onClick: (Int) -> Unit) {
    TextButton(onClick = { onClick(by) }, enabled = isEnabled, contentPadding = PaddingValues(0.dp), modifier = Modifier.width(48.dp)) {
        Text(text = if (by > 0) "+$by" else "−${-by}", style = MaterialTheme.typography.titleMedium)
    }
}

/** The open cards and the backs of the hidden ones. */
@Composable
private fun MiddleCards(steigern: JassSteigern) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        steigern.middle.forEach { JassCardImage(card = it, width = MIDDLE_CARD_WIDTH) }
        repeat(steigern.hiddenCards) { CardBack(width = MIDDLE_CARD_WIDTH) }
    }
}

/** The solo player changes cards between the table and the hand, everybody else sees what they won. */
@Composable
internal fun JassLayAwayPanel(state: JassLiveState, table: JassTable, onAction: (JassLiveAction) -> Unit, modifier: Modifier = Modifier) {
    val steigern = table.steigern ?: return
    SteigernPanel(modifier) {
        if (!state.canLayAway) {
            val soloPlayer = table.seats.find { it.seat == steigern.highestSeat }
            Text(
                text = stringResource(Res.string.live_jass_lays_away, soloPlayer?.name(state).orEmpty()),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            MiddleCards(steigern)
            return@SteigernPanel
        }
        Text(text = stringResource(Res.string.live_jass_lay_away_title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(STEIGERN_MIDDLE_CARDS) { index ->
                LaidAwayCard(card = state.laidAway.getOrNull(index), onClick = { onAction(JassLiveAction.OnLaidAwayCardClick(it)) })
            }
        }
        NormalButton(
            text = stringResource(Res.string.live_jass_lay_away, state.laidAway.size),
            onClick = { onAction(JassLiveAction.OnLayAwayClick) },
            disabled = state.laidAway.size != STEIGERN_MIDDLE_CARDS,
        )
    }
}

/** The highest of five bidders takes a card from somebody, then finds out who the partner is with another one. */
@Composable
internal fun JassWishPanel(state: JassLiveState, table: JassTable, onAction: (JassLiveAction) -> Unit, modifier: Modifier = Modifier) {
    SteigernPanel(modifier) {
        when {
            state.canSwap -> WishPicker(
                title = stringResource(Res.string.live_jass_wish_title),
                buttonText = stringResource(Res.string.live_jass_swap),
                isReady = state.wishedCard != null && state.selectedCard != null,
                state = state,
                onAction = onAction,
                onDoneClick = { onAction(JassLiveAction.OnSwapClick) },
            )
            state.canCallPartner -> WishPicker(
                title = stringResource(Res.string.live_jass_partner_title),
                buttonText = stringResource(Res.string.live_jass_call_partner),
                isReady = state.wishedCard != null,
                state = state,
                onAction = onAction,
                onDoneClick = { onAction(JassLiveAction.OnCallPartnerClick) },
            )
            else -> WishOfOther(state = state, table = table)
        }
    }
}

@Composable
private fun ColumnScope.WishPicker(
    title: String,
    buttonText: String,
    isReady: Boolean,
    state: JassLiveState,
    onAction: (JassLiveAction) -> Unit,
    onDoneClick: () -> Unit,
) {
    Text(text = title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    state.wishableCards.forEach { cards ->
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            cards.forEach { card ->
                val isWished = card == state.wishedCard
                JassCardImage(
                    card = card,
                    width = WISH_CARD_WIDTH,
                    modifier = Modifier
                        .clickable { onAction(JassLiveAction.OnWishClick(card)) }
                        .then(if (isWished) Modifier.border(3.dp, MaterialTheme.colorScheme.primary) else Modifier),
                    shade = if (isWished || state.wishedCard == null) 0f else NOT_WISHED_SHADE,
                )
            }
        }
    }
    NormalButton(text = buttonText, onClick = onDoneClick, disabled = !isReady)
}

@Composable
private fun WishOfOther(state: JassLiveState, table: JassTable) {
    val steigern = table.steigern ?: return
    val bidder = table.seats.find { it.seat == steigern.highestSeat }?.name(state).orEmpty()
    val giver = table.seats.find { it.seat == steigern.giverSeat }
    val wishedCard = steigern.wishedCard
    if (giver != null && wishedCard != null) {
        Text(
            text = stringResource(Res.string.live_jass_got_card, bidder, giver.name(state)),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        JassCardImage(card = wishedCard, width = MIDDLE_CARD_WIDTH)
        Text(text = stringResource(Res.string.live_jass_looks_for_partner, bidder), textAlign = TextAlign.Center)
    } else {
        Text(text = stringResource(Res.string.live_jass_wishes, bidder), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

/** Who plays together after a partner was called, and who had to change places for it. */
@Composable
internal fun JassPartnerNote(state: JassLiveState, table: JassTable, modifier: Modifier = Modifier) {
    val steigern = table.steigern ?: return
    val calledCard = steigern.calledCard ?: return
    val partners = table.membersOf(0).map { it.name(state) }
    if (partners.size != 2) return
    SteigernPanel(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            JassCardImage(card = calledCard, width = MIDDLE_CARD_WIDTH)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(Res.string.live_jass_partners, partners.first(), partners.last()),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (steigern.movedSeats.isNotEmpty()) Text(stringResource(Res.string.live_jass_moved), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** An empty outline waits for a card from the hand. */
@Composable
private fun LaidAwayCard(card: JassCard?, onClick: (JassCard) -> Unit) {
    if (card == null) {
        Box(modifier = Modifier.width(MIDDLE_CARD_WIDTH).aspectRatio(JASS_CARD_RATIO).border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall))
    } else {
        JassCardImage(card = card, width = MIDDLE_CARD_WIDTH, modifier = Modifier.clickable { onClick(card) })
    }
}

@Composable
private fun SteigernPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 6.dp,
        modifier = modifier.widthIn(max = PANEL_WIDTH),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp),
            content = content,
        )
    }
}

@Preview
@Composable
private fun JassBiddingPanelPreview() {
    val state = previewSteigernState(JassPhase.BIDDING)
    SchneaggchatTheme { state.table?.let { JassBiddingPanel(state = state, table = it, onAction = {}) } }
}

@Preview
@Composable
private fun JassLayAwayPanelPreview() {
    val state = previewSteigernState(JassPhase.LAYING_AWAY)
    SchneaggchatTheme { state.table?.let { JassLayAwayPanel(state = state, table = it, onAction = {}) } }
}

@Preview
@Composable
private fun JassWishPanelPreview() {
    val state = previewSteigernOfFiveState(JassPhase.SWAPPING)
    SchneaggchatTheme { state.table?.let { JassWishPanel(state = state, table = it, onAction = {}) } }
}

@Preview
@Composable
private fun JassPartnerNotePreview() {
    val state = previewSteigernOfFiveState(JassPhase.CALLING)
    SchneaggchatTheme { state.table?.let { JassPartnerNote(state = state, table = it) } }
}
