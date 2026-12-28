package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockContract
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardPanel
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.live_jass_pass
import schneaggchatv3mp.composeapp.generated.resources.live_jass_passed
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_announce_title
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_announces
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_bid
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_bids
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_call
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_call_king
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_calls
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_done
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_done_nothing
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_double_title
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_everybody_passed
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_everybody_passed_you
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_first_bid
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_forehand_waits
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_give_up
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_lay_away
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_lay_away_title
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_lays_away
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_no_bid
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_only_now
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_pick_game
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_pick_half
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_picks_half
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_take
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_worth
import schneaggchatv3mp.composeapp.generated.resources.Res

private val PANEL_WIDTH = 320.dp
private val PANEL_CARD_WIDTH = 44.dp

/** Between the halves; all six cards just fit into the panel. */
internal val TALON_GAP = 6.dp

/** Everything said so far with the game to beat, and on the own turn every game that beats it. */
@Composable
internal fun TarockBiddingPanel(state: TarockState, table: TarockTable, onAction: (TarockAction) -> Unit) {
    val options = state.options
    CardPanel(
        modifier = Modifier.widthIn(max = PANEL_WIDTH),
        buttons = options?.let { { BidButtons(selected = state.selectedContract, canPass = it.canPass, onAction = onAction) } },
    ) {
        if (options == null) {
            OtherIsBidding(state, table)
            return@CardPanel
        }
        when {
            table.isForehandPicking -> FirstBidNote(stringResource(Res.string.live_tarock_everybody_passed_you))
            table.highestBid == null -> FirstBidNote(stringResource(Res.string.live_tarock_first_bid))
        }
        if (!table.isForehandPicking) BidsSoFar(state, table)
        // In the place of the hint, so it is in sight without scrolling
        PanelNote(state.selectedContract?.let { stringResource(it.explanation) + " (" + stringResource(Res.string.live_tarock_worth, it.value) + ")" } ?: pickGameHint(options))
        Choices { options.bids.forEach { bid -> Choice(text = bid.title, isSelected = bid == state.selectedContract) { onAction(TarockAction.OnContractClick(bid)) } } }
    }
}

@Composable
private fun BidButtons(selected: TarockContract?, canPass: Boolean, onAction: (TarockAction) -> Unit) {
    if (canPass) NormalButton(text = stringResource(Res.string.live_jass_pass), onClick = { onAction(TarockAction.OnPassClick) }, primary = false)
    NormalButton(
        text = stringResource(Res.string.live_tarock_bid, selected?.title.orEmpty()).trim(),
        onClick = { onAction(TarockAction.OnBidClick) },
        disabled = selected == null,
    )
}

/**
 * Which games only the forehand can play, else the usual hint.
 * Keywords: hint, forehand, games, bidding, tarock
 */
@Composable
private fun pickGameHint(options: TarockHand): String {
    val onlyNow = options.bids.filter { it.isForehandOnly }
    return if (onlyNow.isEmpty()) stringResource(Res.string.live_tarock_pick_game) else stringResource(Res.string.live_tarock_only_now, onlyNow.joinToString { it.title })
}

/**
 * What has been said and who is next, while somebody else bids.
 * Keywords: bidding, waiting, other, player, forehand, tarock
 */
@Composable
private fun OtherIsBidding(state: TarockState, table: TarockTable) {
    val bidder = nameOfSeat(state, table, table.currentSeat)
    if (table.isForehandPicking) {
        PanelTitle(stringResource(Res.string.live_tarock_everybody_passed, bidder))
        return
    }
    if (table.highestBid == null) PanelTitle(stringResource(Res.string.live_tarock_no_bid))
    BidsSoFar(state, table)
    PanelNote(stringResource(Res.string.live_tarock_bids, bidder))
    val isOwnForehand = table.forehandSeat != null && table.forehandSeat == state.ownSeat?.seat
    if (isOwnForehand && table.highestBid == null) PanelNote(stringResource(Res.string.live_tarock_forehand_waits))
}

/**
 * Stands out: whoever reads it is the first to name a game.
 * Keywords: note, first, bid, highlight, tarock
 */
@Composable
private fun FirstBidNote(text: String) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

/**
 * What everybody has said, the one with the highest bid stands out. All in one text, so the games below stay in sight.
 * Keywords: bids, passed, highest, players, bidding, tarock
 */
@Composable
private fun BidsSoFar(state: TarockState, table: TarockTable) {
    if (table.bids.isEmpty()) return
    val saidBySeat = table.bids.groupBy { it.seat }.map { (seat, bids) ->
        val said = bids.map { it.contract?.title ?: stringResource(Res.string.live_jass_passed) }.joinToString()
        seat to "${nameOfSeat(state, table, seat)}: $said"
    }
    Text(
        text = buildAnnotatedString {
            saidBySeat.forEachIndexed { index, (seat, said) ->
                if (index > 0) append(" · ")
                if (seat == table.highestSeat) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(said) } else append(said)
            }
        },
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
    )
}

/** The card whose owner becomes the partner. */
@Composable
internal fun TarockCallingPanel(state: TarockState, table: TarockTable, onAction: (TarockAction) -> Unit) {
    val options = state.options ?: return OtherDoes(stringResource(Res.string.live_tarock_calls, nameOfSeat(state, table, table.currentSeat)))
    CardPanel(modifier = Modifier.widthIn(max = PANEL_WIDTH)) {
        PanelTitle(stringResource(Res.string.live_tarock_call_king))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.callable.forEach { card ->
                TarockCardImage(card = card, width = PANEL_CARD_WIDTH, modifier = Modifier.selectable(card == state.selectedKing) { onAction(TarockAction.OnKingClick(card)) })
            }
        }
        NormalButton(text = stringResource(Res.string.live_tarock_call), onClick = { onAction(TarockAction.OnCallClick) }, disabled = state.selectedKing == null)
    }
}

/** Both halves lie open for everybody, the declarer takes one. The others see them until the declarer has laid cards away. */
@Composable
internal fun TarockTalonPanel(state: TarockState, table: TarockTable, onAction: (TarockAction) -> Unit) {
    val canChoose = state.options?.canChooseHalf == true
    CardPanel(modifier = Modifier.widthIn(max = PANEL_WIDTH)) {
        PanelTitle(
            when {
                canChoose -> stringResource(Res.string.live_tarock_pick_half)
                table.phase == TarockPhase.LAYING_AWAY -> stringResource(Res.string.live_tarock_lays_away, nameOfSeat(state, table, table.declarerSeat))
                else -> stringResource(Res.string.live_tarock_picks_half, nameOfSeat(state, table, table.declarerSeat))
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(TALON_GAP)) {
            table.talon.forEachIndexed { index, half ->
                TalonHalf(half, modifier = if (canChoose) Modifier.selectable(index == state.selectedHalf) { onAction(TarockAction.OnHalfClick(index)) } else Modifier.marked(index == table.chosenHalf))
            }
        }
        if (canChoose) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.options?.canGiveUp == true) {
                    NormalButton(text = stringResource(Res.string.live_tarock_give_up), onClick = { onAction(TarockAction.OnGiveUpClick) }, primary = false)
                }
                NormalButton(text = stringResource(Res.string.live_tarock_take), onClick = { onAction(TarockAction.OnTakeHalfClick) }, disabled = state.selectedHalf == null)
            }
        }
    }
}

@Composable
internal fun TalonHalf(cards: List<TarockCard>, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = modifier.padding(4.dp)) {
        cards.forEach { TarockCardImage(card = it, width = PANEL_CARD_WIDTH) }
    }
}

/** The declarer puts cards out of the hand on the table, for the others only the tarocks among them are open. */
@Composable
internal fun TarockLayAwayPanel(state: TarockState, table: TarockTable, onAction: (TarockAction) -> Unit) {
    val options = state.options ?: return when {
        table.talon.isNotEmpty() -> TarockTalonPanel(state = state, table = table, onAction = onAction)
        else -> OtherDoes(stringResource(Res.string.live_tarock_lays_away, nameOfSeat(state, table, table.declarerSeat)))
    }
    CardPanel(modifier = Modifier.widthIn(max = PANEL_WIDTH)) {
        PanelTitle(stringResource(Res.string.live_tarock_lay_away_title))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(options.layAwayCount) { index -> LaidAwaySpot(card = state.laidAway.getOrNull(index), onClick = { onAction(TarockAction.OnLaidAwayCardClick(it)) }) }
        }
        NormalButton(
            text = stringResource(Res.string.live_tarock_lay_away, state.laidAway.size, options.layAwayCount),
            onClick = { onAction(TarockAction.OnLayAwayClick) },
            disabled = state.laidAway.size != options.layAwayCount,
        )
    }
}

@Composable
private fun LaidAwaySpot(card: TarockCard?, onClick: (TarockCard) -> Unit) {
    if (card == null) {
        Box(modifier = Modifier.width(PANEL_CARD_WIDTH).aspectRatio(TAROCK_CARD_RATIO).border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall))
    } else {
        TarockCardImage(card = card, width = PANEL_CARD_WIDTH, modifier = Modifier.clickable { onClick(card) })
    }
}

/** Bonuses to announce, and what the others have said to double. */
@Composable
internal fun TarockAnnouncePanel(state: TarockState, table: TarockTable, onAction: (TarockAction) -> Unit) {
    val options = state.options
    CardPanel(modifier = Modifier.widthIn(max = PANEL_WIDTH)) {
        if (table.openlyLaidAway.isNotEmpty()) TalonHalf(table.openlyLaidAway)
        if (options == null) {
            PanelNote(stringResource(Res.string.live_tarock_announces, nameOfSeat(state, table, table.currentSeat)))
            return@CardPanel
        }
        if (options.canAnnounce.isNotEmpty()) {
            PanelTitle(stringResource(Res.string.live_tarock_announce_title))
            Choices { options.canAnnounce.forEach { bonus -> Choice(text = bonus.title, isSelected = bonus in state.selectedBonuses) { onAction(TarockAction.OnBonusClick(bonus)) } } }
        }
        if (options.canDouble.isNotEmpty()) {
            PanelTitle(stringResource(Res.string.live_tarock_double_title))
            Choices {
                options.canDouble.forEach { target ->
                    Choice(text = "${target.title} ×${table.factorOf(target) * 2}", isSelected = target in state.selectedDoubles) { onAction(TarockAction.OnDoubleClick(target)) }
                }
            }
        }
        val hasPicked = state.selectedBonuses.isNotEmpty() || state.selectedDoubles.isNotEmpty()
        NormalButton(text = stringResource(if (hasPicked) Res.string.live_tarock_done else Res.string.live_tarock_done_nothing), onClick = { onAction(TarockAction.OnAnnounceClick) })
    }
}

@Composable
private fun OtherDoes(text: String) = CardPanel(modifier = Modifier.widthIn(max = PANEL_WIDTH)) { PanelNote(text) }

@Composable
private fun PanelTitle(text: String) = Text(text = text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)

@Composable
private fun PanelNote(text: String) = Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choices(content: @Composable () -> Unit) = FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) { content() }

@Composable
private fun Choice(text: String, isSelected: Boolean, onClick: () -> Unit) = FilterChip(selected = isSelected, onClick = onClick, label = { Text(text) })

@Composable
private fun Modifier.selectable(isSelected: Boolean, onClick: () -> Unit): Modifier = clip(MaterialTheme.shapes.small).clickable(onClick = onClick).marked(isSelected)

@Composable
private fun Modifier.marked(isMarked: Boolean): Modifier = if (isMarked) border(3.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small) else this

@Preview
@Composable
private fun TarockPanelsPreview() {
    SchneaggchatTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            previewForehandPicks().let { TarockBiddingPanel(state = it, table = it.table ?: return@let, onAction = {}) }
            previewTarockState(TarockPhase.CALLING_KING).let { TarockCallingPanel(state = it, table = it.table ?: return@let, onAction = {}) }
            previewTarockState(TarockPhase.CHOOSING_TALON).let { TarockTalonPanel(state = it, table = it.table ?: return@let, onAction = {}) }
            previewTarockState(TarockPhase.LAYING_AWAY).let { TarockLayAwayPanel(state = it, table = it.table ?: return@let, onAction = {}) }
            previewTarockState(TarockPhase.ANNOUNCING).let { TarockAnnouncePanel(state = it, table = it.table ?: return@let, onAction = {}) }
        }
    }
}
