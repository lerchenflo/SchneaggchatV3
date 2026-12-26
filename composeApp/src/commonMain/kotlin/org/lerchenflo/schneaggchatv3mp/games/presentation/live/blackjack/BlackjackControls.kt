package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMoveKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardHandNote
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_all_in
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_bank_draws
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_bet
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_bet_placed
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_clear_bet
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_double
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_hit
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_insurance
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_insurance_no
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_insurance_yes
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_last_bet
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_next
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_next_count
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_no_chips_watch
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_place
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_sit_out
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_split
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_stand
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_waiting
import schneaggchatv3mp.composeapp.generated.resources.Res
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** Of the bets, the highest of all controls: so the table keeps its size through the round. */
private val CONTROLS_HEIGHT = 168.dp
private val CHIP_BUTTON_SIZE = 48.dp
private val SMALL_BUTTON_HEIGHT = 44.dp
private val BUTTON_HEIGHT = 56.dp
private val MIN_BUTTON_TEXT_SIZE = 10.dp
private val GAP = 8.dp

/** How far a button goes down. */
private val BUTTON_DEPTH = 4.dp
private const val EDGE_SHADE = 0.35f
private const val BLOCKED_ALPHA = 0.45f
private const val MOVES_PER_ROW = 2
private val LATE_TAP_TIME = 600.milliseconds

/** Bets, insurance or moves, whatever is to do now. [hasKeyboard]: the buttons show their keys. */
@Composable
internal fun BlackjackControls(state: BlackjackState, table: BlackjackTable, seat: BlackjackSeat, hasKeyboard: Boolean, onAction: (BlackjackAction) -> Unit, modifier: Modifier = Modifier) {
    val panel = when {
        seat.isAway && !seat.isOut -> ControlsPanel.AWAY
        state.canBet -> ControlsPanel.BET
        state.isAskedForInsurance -> ControlsPanel.INSURANCE
        state.ownTurn != null -> ControlsPanel.MOVE
        state.canGoOn -> ControlsPanel.RESULT
        else -> ControlsPanel.WAIT
    }
    val onTap = rememberWithoutLateTaps(panel, onAction)
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxWidth().heightIn(min = CONTROLS_HEIGHT)) {
        when (panel) {
            ControlsPanel.AWAY -> CardHandNote(isAway = true, hint = "", onComeBackClick = { onAction(BlackjackAction.OnComeBackClick) })
            ControlsPanel.BET -> BettingPanel(state = state, seat = seat, betStep = table.betStep, onAction = onTap)
            ControlsPanel.INSURANCE -> InsurancePanel(price = seat.insurancePrice, onAction = onTap)
            ControlsPanel.MOVE -> MovePanel(state = state, hasKeyboard = hasKeyboard, onAction = onTap)
            ControlsPanel.RESULT -> ResultPanel(state = state, table = table, seat = seat, hasKeyboard = hasKeyboard, onAction = onTap)
            ControlsPanel.WAIT -> CardHandNote(isAway = false, hint = waitingNote(table, seat), onComeBackClick = {})
        }
    }
}

private enum class ControlsPanel { AWAY, BET, INSURANCE, MOVE, RESULT, WAIT }

/** When the buttons change under a finger that is already on its way, "Bet" must not become "Double". */
@Composable
private fun rememberWithoutLateTaps(panel: ControlsPanel, onAction: (BlackjackAction) -> Unit): (BlackjackAction) -> Unit {
    val shownSince = remember(panel) { TimeSource.Monotonic.markNow() }
    return { action -> if (shownSince.elapsedNow() >= LATE_TAP_TIME) onAction(action) }
}

@Composable
private fun waitingNote(table: BlackjackTable, seat: BlackjackSeat): String = when {
    seat.isOut -> stringResource(Res.string.live_blackjack_no_chips_watch)
    table.phase == BlackjackPhase.DEALER -> stringResource(Res.string.live_blackjack_bank_draws)
    else -> stringResource(Res.string.live_blackjack_waiting)
}

@Composable
private fun BettingPanel(state: BlackjackState, seat: BlackjackSeat, betStep: Int, onAction: (BlackjackAction) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(GAP)) {
        Row(horizontalArrangement = Arrangement.spacedBy(GAP), verticalAlignment = Alignment.CenterVertically) {
            BlackjackChipKind.entries.forEach { kind ->
                val value = kind.value(betStep)
                ChipButton(kind = kind, value = value, isEnabled = state.canAddChip(value), onClick = { onAction(BlackjackAction.OnChipClick(value)) })
            }
            IconButton(onClick = { onAction(BlackjackAction.OnClearBetClick) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = stringResource(Res.string.live_blackjack_clear_bet),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
            TableButton(
                text = if (state.hasLastBet) stringResource(Res.string.live_blackjack_last_bet, state.usualBet) else state.usualBet.toString(),
                onClick = { onAction(BlackjackAction.OnUsualBetClick) },
                height = SMALL_BUTTON_HEIGHT,
                isMain = false,
                modifier = Modifier.weight(1f),
            )
            TableButton(
                text = stringResource(Res.string.live_blackjack_all_in),
                onClick = { onAction(BlackjackAction.OnAllInClick) },
                height = SMALL_BUTTON_HEIGHT,
                isMain = false,
                modifier = Modifier.weight(1f),
            )
            TableButton(
                text = stringResource(Res.string.live_blackjack_sit_out),
                onClick = { onAction(BlackjackAction.OnSitOutClick) },
                height = SMALL_BUTTON_HEIGHT,
                isMain = false,
                isBlocked = !state.canSitOut,
                isDown = state.pendingBet == 0 || state.pendingBet == null && seat.placedBet == 0,
                modifier = Modifier.weight(1f),
            )
        }
        BetButton(state = state, seat = seat, onClick = { onAction(BlackjackAction.OnBetClick) })
    }
}

@Composable
private fun BetButton(state: BlackjackState, seat: BlackjackSeat, onClick: () -> Unit) {
    val amount = state.shownBet
    val isPlaced = amount > 0 && seat.placedBet == amount
    TableButton(
        text = stringResource(if (isPlaced) Res.string.live_blackjack_bet_placed else Res.string.live_blackjack_bet, amount),
        onClick = onClick,
        isBlocked = amount == 0,
        isDown = isPlaced || state.pendingBet == amount,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ChipButton(kind: BlackjackChipKind, value: Int, isEnabled: Boolean, onClick: () -> Unit) {
    BlackjackChip(
        kind = kind,
        size = CHIP_BUTTON_SIZE,
        value = value,
        modifier = Modifier.clip(CircleShape).clickable(enabled = isEnabled, role = Role.Button, onClick = onClick).alpha(if (isEnabled) 1f else BLOCKED_ALPHA),
    )
}

@Composable
private fun InsurancePanel(price: Int, onAction: (BlackjackAction) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(GAP)) {
        Text(
            text = stringResource(Res.string.live_blackjack_insurance, price, price * 2),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
            TableButton(
                text = stringResource(Res.string.live_blackjack_insurance_no),
                onClick = { onAction(BlackjackAction.OnInsuranceClick(isWanted = false)) },
                isMain = false,
                modifier = Modifier.weight(1f),
            )
            TableButton(
                text = stringResource(Res.string.live_blackjack_insurance_yes),
                onClick = { onAction(BlackjackAction.OnInsuranceClick(isWanted = true)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Only the moves the rules allow. The tapped one stays down until the server has answered, and nothing else can be tapped. */
@Composable
private fun MovePanel(state: BlackjackState, hasKeyboard: Boolean, onAction: (BlackjackAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(GAP)) {
        BlackjackMoveKind.entries.filter { it in state.possibleMoves }.chunked(MOVES_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
                row.forEach { kind ->
                    val title = stringResource(kind.title)
                    TableButton(
                        text = if (hasKeyboard) "$title (${kind.letter})" else title,
                        onClick = { if (state.pendingMove == null) onAction(BlackjackAction.OnMoveClick(kind)) },
                        isDown = state.pendingMove == kind,
                        isMain = kind == BlackjackMoveKind.HIT || kind == BlackjackMoveKind.STAND,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** The own place, and the way on: the next round begins once everybody has tapped, or by itself. */
@Composable
private fun ResultPanel(state: BlackjackState, table: BlackjackTable, seat: BlackjackSeat, hasKeyboard: Boolean, onAction: (BlackjackAction) -> Unit) {
    val awaited = table.awaitedSeats
    val title = if (awaited.size > 1) {
        stringResource(Res.string.live_blackjack_next_count, awaited.count { it.hasSeenResult }, awaited.size)
    } else {
        stringResource(Res.string.live_blackjack_next)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(GAP)) {
        CardHandNote(isAway = false, hint = stringResource(Res.string.live_blackjack_place, seat.place, table.seats.size), onComeBackClick = {})
        TableButton(
            text = if (hasKeyboard) "$title ($GO_ON_LETTER)" else title,
            onClick = { onAction(BlackjackAction.OnGoOnClick) },
            isDown = state.hasGoneOn,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private val BlackjackMoveKind.title: StringResource
    get() = when (this) {
        BlackjackMoveKind.HIT -> Res.string.live_blackjack_hit
        BlackjackMoveKind.STAND -> Res.string.live_blackjack_stand
        BlackjackMoveKind.DOUBLE -> Res.string.live_blackjack_double
        BlackjackMoveKind.SPLIT -> Res.string.live_blackjack_split
    }

/** Goes down under the finger; [isDown] keeps it there, and then a tap does nothing. */
@Composable
private fun TableButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = BUTTON_HEIGHT,
    isMain: Boolean = true,
    isDown: Boolean = false,
    isBlocked: Boolean = false,
) {
    val color = if (isMain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val contentColor = if (isMain) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    val shape = RoundedCornerShape(12.dp)
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    Box(modifier = modifier.height(height).alpha(if (isBlocked) BLOCKED_ALPHA else 1f)) {
        Box(modifier = Modifier.matchParentSize().padding(top = BUTTON_DEPTH).background(lerp(color, MaterialTheme.colorScheme.scrim, EDGE_SHADE), shape))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .matchParentSize()
                .padding(bottom = BUTTON_DEPTH)
                .offset(y = if (isDown || isPressed) BUTTON_DEPTH else 0.dp)
                .clip(shape)
                .background(color)
                .clickable(interactionSource = interactions, indication = LocalIndication.current, enabled = !isDown && !isBlocked, role = Role.Button, onClick = onClick)
                .padding(horizontal = 8.dp),
        ) {
            Text(
                text = text,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                autoSize = shrinkToFit(maxFontSize = if (height == BUTTON_HEIGHT) 20.sp else 15.sp, minSize = MIN_BUTTON_TEXT_SIZE),
            )
        }
    }
}
