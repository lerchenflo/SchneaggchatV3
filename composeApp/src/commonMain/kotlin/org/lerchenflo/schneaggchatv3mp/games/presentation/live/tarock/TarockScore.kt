package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockContract
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockScoreLine
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTarget
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardPanel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardResultLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.LocalIsCardTableWide
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_alone
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_called
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_credits
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_fourth_king
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_lost
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_points_of
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_silent
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_won
import schneaggchatv3mp.composeapp.generated.resources.Res

private val RESULT_WIDTH = 320.dp

/** The points of all four, and below them what is played. */
@Composable
internal fun TarockScoreBar(state: TarockState, table: TarockTable, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp), modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            table.seats.forEach { seat -> SeatTotal(name = seat.name(state), total = table.totals.getOrElse(seat.seat) { 0 }, modifier = Modifier.weight(1f)) }
        }
        // Keeps its height, so the table below doesn't move when the game is chosen
        Text(
            text = table.contract?.let { gameText(table, it) }.orEmpty(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            maxLines = if (LocalIsCardTableWide.current) Int.MAX_VALUE else 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SeatTotal(name: String, total: Int, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(text = name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(text = total.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Game, called king and everything announced, each with how often it was doubled. */
@Composable
private fun gameText(table: TarockTable, contract: TarockContract): String {
    fun factor(target: TarockTarget) = table.factorOf(target).let { if (it > 1) " ×$it" else "" }
    val called = when {
        table.calledCard != null -> table.calledCard.title
        table.isFourthKingCalled -> stringResource(Res.string.live_tarock_fourth_king)
        else -> null
    }
    val alone = if (called != null && table.isDeclarerAlone) stringResource(Res.string.live_tarock_alone) else null
    val parts = listOf(contract.title + factor(TarockTarget.GAME)) +
        listOfNotNull(called?.let { stringResource(Res.string.live_tarock_called, it) }, alone) +
        table.announcements.map { it.target }.distinct().map { it.title + factor(it) }
    return parts.joinToString(" · ")
}

/** What the round was about, line by line, and what everybody won or paid. */
@Composable
internal fun TarockRoundResult(state: TarockState, table: TarockTable, result: TarockResult) {
    CardPanel(modifier = Modifier.widthIn(max = RESULT_WIDTH)) {
        Text(text = resultTitle(result), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        if (result.contract == TarockContract.TRISCHAKEN) {
            table.seats.forEach { CardResultLine(title = it.name(state), values = listOf(thirdsText(result.thirds.getOrElse(it.seat) { 0 }))) }
        } else {
            if (result.thirds.size == 2) {
                Text(
                    text = stringResource(Res.string.live_tarock_points_of, thirdsText(result.thirds[0]), thirdsText(result.thirds[1])),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            result.lines.forEach { CardResultLine(title = lineTitle(state, table, it), values = listOf(signed(if (it.isForDeclarer) it.value else -it.value))) }
        }
        if (table.talon.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(TALON_GAP)) { table.talon.forEach { TalonHalf(it) } }
        HorizontalDivider()
        table.seats.forEach { seat ->
            CardResultLine(
                title = seat.name(state),
                values = listOf(signed(result.changes.getOrElse(seat.seat) { 0 }), table.totals.getOrElse(seat.seat) { 0 }.toString()),
                isStrong = seat.seat in result.declarerSeats,
            )
        }
    }
}

@Composable
private fun resultTitle(result: TarockResult): String = when {
    result.contract == TarockContract.TRISCHAKEN -> result.contract.title
    result.isWon -> stringResource(Res.string.live_tarock_won, result.contract.title)
    else -> stringResource(Res.string.live_tarock_lost, result.contract.title)
}

@Composable
private fun lineTitle(state: TarockState, table: TarockTable, line: TarockScoreLine): String {
    val isSilent = !line.isAnnounced && line.target != TarockTarget.GAME
    val title = if (isSilent) stringResource(Res.string.live_tarock_silent, line.target.title) else line.target.title
    val titleWithFactor = if (line.factor > 1) "$title ×${line.factor}" else title
    return line.seat?.let { "$titleWithFactor · ${nameOfSeat(state, table, it)}" } ?: titleWithFactor
}

/** Everybody plays for themselves, the most points win. */
@Composable
internal fun TarockLiveEnd(state: TarockState, end: TarockEnd, onAction: (TarockAction) -> Unit) {
    val totals = end.seats.associate { it.seat to end.totals.getOrElse(it.seat) { 0 } }
    val winners = end.seats.filter { totals[it.seat] == totals.values.maxOrNull() }
    LiveMatchEnd(
        gameId = LiveGameId.TAROCK_LIVE,
        lines = end.seats.sortedByDescending { totals[it.seat] }.map { seat ->
            LiveEndLine(
                place = 1 + totals.values.count { it > (totals[seat.seat] ?: 0) },
                user = state.users[seat.userId],
                name = seat.name(state),
                isOwn = seat.userId != null && seat.userId == state.ownUserId,
                score = totals[seat.seat].toString(),
            )
        },
        winnerNames = winners.map { it.name(state) },
        isOwnWin = winners.any { it.userId != null && it.userId == state.ownUserId },
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(TarockAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(TarockAction.OnBackToLobbyClick) },
        credits = stringResource(Res.string.live_tarock_credits),
    )
}

@Preview
@Composable
private fun TarockScorePreview() {
    val state = previewTarockState(TarockPhase.ROUND_DONE)
    val table = state.table ?: return
    SchneaggchatTheme {
        Column {
            TarockScoreBar(state = state, table = table)
            table.result?.let { TarockRoundResult(state = state, table = table, result = it) }
        }
    }
}

@Preview
@Composable
private fun TarockLiveEndPreview() {
    SchneaggchatTheme { TarockLiveEnd(state = previewTarockState(), end = previewTarockEnd(), onAction = {}) }
}
