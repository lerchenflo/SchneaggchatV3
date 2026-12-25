package org.lerchenflo.schneaggchatv3mp.games.presentation.live.drawguess

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails.ConfirmationDialog
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.drawing.DrawingTools
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_CONTENT_MAX_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveRoundCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTextInput
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveWatchingNote
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberIsKeyboardLeavingNoRoom
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberIsKeyboardOpen
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ConfettiBurst
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_draw_choosing
import schneaggchatv3mp.composeapp.generated.resources.live_draw_clear_question
import schneaggchatv3mp.composeapp.generated.resources.live_draw_first
import schneaggchatv3mp.composeapp.generated.resources.live_draw_full
import schneaggchatv3mp.composeapp.generated.resources.live_draw_guess_hint
import schneaggchatv3mp.composeapp.generated.resources.live_draw_guessed_it
import schneaggchatv3mp.composeapp.generated.resources.live_draw_standing
import schneaggchatv3mp.composeapp.generated.resources.live_game_draw_title
import schneaggchatv3mp.composeapp.generated.resources.live_points
import schneaggchatv3mp.composeapp.generated.resources.live_round_of

private val SIDE_COLUMN_MAX_WIDTH = 420.dp
private const val SIDE_COLUMN_SHARE = 0.45f

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun DrawGuessRoot(onBackClick: () -> Unit, viewModel: DrawGuessViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DrawGuessScreen(state = state, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The drawing in the middle, below it the tools of who draws or the guesses of all the others. */
@Composable
internal fun DrawGuessScreen(
    state: DrawGuessState,
    serverNow: () -> Long,
    onAction: (DrawGuessAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val match = state.match
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxSize()) {
        LiveGameTitle(title = drawGuessTitle(match), onBackClick = onBackClick)
        when {
            match == null -> CenteredProgress()
            match.end != null -> DrawGuessEndView(state = state, end = match.end, onAction = onAction)
            match.turn == 0 -> LiveRoundCountdown(startsAt = match.endsAt, serverNow = serverNow) { FirstDrawer(name = state.users[match.drawerId]?.name.text()) }
            else -> Box {
                DrawGuessTurn(state = state, match = match, serverNow = serverNow, onAction = onAction)
                if (state.hasGuessed) ConfettiBurst(key = match.turn)
            }
        }
    }
    if (state.isAskingToClear && state.canDraw) {
        ConfirmationDialog(
            message = stringResource(Res.string.live_draw_clear_question),
            onConfirm = { onAction(DrawGuessAction.OnClearConfirm) },
            onDismiss = { onAction(DrawGuessAction.OnClearDismiss) },
        )
    }
}

@Composable
private fun drawGuessTitle(match: DrawGuessMatch?): String = listOfNotNull(
    stringResource(Res.string.live_game_draw_title),
    match?.takeIf { it.end == null && it.rounds > 1 }?.let { stringResource(Res.string.live_round_of, it.round, it.rounds) },
).joinToString(" · ")

@Composable
private fun FirstDrawer(name: String) {
    Text(text = stringResource(Res.string.live_draw_first, name), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
}

/** Decided by the whole window and not by the room above the keyboard, else the text field would lose the keyboard it has just opened. */
@Composable
private fun isWindowWide(): Boolean = LocalWindowInfo.current.containerSize.let { it.width > it.height }

@Composable
private fun DrawGuessTurn(state: DrawGuessState, match: DrawGuessMatch, serverNow: () -> Long, onAction: (DrawGuessAction) -> Unit) {
    val isKeyboardOpen by rememberIsKeyboardOpen()
    val hasNoRoom by rememberIsKeyboardLeavingNoRoom()
    val focusManager = LocalFocusManager.current
    LaunchedEffect(state.canGuess) { if (!state.canGuess) focusManager.clearFocus() }
    val header = @Composable { if (hasNoRoom) WordLine(match = match, hasLevel = false) else DrawGuessHeader(state = state, match = match, hasPlayers = !isKeyboardOpen, serverNow = serverNow, onAction = onAction) }
    var isPenHeld by remember { mutableStateOf(false) }
    val paper = @Composable { DrawGuessPaper(state = state, match = match, serverNow = serverNow, onAction = onAction, onPenHoldChange = { isPenHeld = it }) }
    val controls = @Composable { DrawGuessControls(state = state, match = match, isPenHeld = { isPenHeld }, onAction = onAction) }
    val news = @Composable { newsModifier: Modifier -> TurnNews(state = state, match = match, modifier = newsModifier) }
    if (isWindowWide()) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = if (hasNoRoom) 0.dp else 8.dp)) {
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f - SIDE_COLUMN_SHARE).fillMaxHeight()) {
                if (hasNoRoom) news(Modifier.weight(1f).padding(end = 8.dp))
                paper()
            }
            SideColumn(isScrollable = state.canDraw, modifier = Modifier.weight(SIDE_COLUMN_SHARE, fill = false)) {
                header()
                if (!state.canDraw && !isKeyboardOpen) news(Modifier.weight(1f))
                controls()
            }
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.widthIn(max = LIVE_CONTENT_MAX_WIDTH).fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        ) {
            header()
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                paper()
                if (!isKeyboardOpen) news(Modifier.weight(1f))
            }
            if (isKeyboardOpen) NewsLine(state = state, match = match)
            controls()
        }
    }
}

/** The tools of the drawer are higher than a phone held sideways. */
@Composable
private fun SideColumn(isScrollable: Boolean, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.widthIn(max = SIDE_COLUMN_MAX_WIDTH).fillMaxSize().then(if (isScrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier),
        content = content,
    )
}

/** What the own player can do right now. */
@Composable
private fun DrawGuessControls(state: DrawGuessState, match: DrawGuessMatch, isPenHeld: () -> Boolean, onAction: (DrawGuessAction) -> Unit) {
    when {
        match.phase == DrawGuessPhase.REVEAL -> Unit
        state.canDraw -> {
            if (state.drawing.isFull) ControlsNote(stringResource(Res.string.live_draw_full))
            DrawingTools(
                tool = state.tool,
                onToolChange = { onAction(DrawGuessAction.OnToolChange(it)) },
                onPaperClick = { if (!isPenHeld()) onAction(DrawGuessAction.OnPaperClick) },
                onUndoClick = { if (!isPenHeld()) onAction(DrawGuessAction.OnUndoClick) },
                onClearClick = { if (!isPenHeld()) onAction(DrawGuessAction.OnClearClick) },
                isPenOnly = state.isOneLine,
                isPaperEmpty = state.drawing.isEmpty,
                onlyColor = state.onlyColor,
            )
        }
        state.canGuess -> LiveTextInput(
            typed = state.typed,
            onChange = { onAction(DrawGuessAction.OnTextChange(it)) },
            onSend = { onAction(DrawGuessAction.OnGuessClick) },
            placeholder = stringResource(Res.string.live_draw_guess_hint),
        )
        !state.isPlayer -> LiveWatchingNote()
        match.phase == DrawGuessPhase.DRAW -> ControlsNote(stringResource(Res.string.live_draw_guessed_it))
        !state.isDrawer -> ControlsNote(stringResource(Res.string.live_draw_choosing, state.users[match.drawerId]?.name.text()))
    }
}

@Composable
private fun ControlsNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
    )
}

@Composable
private fun DrawGuessEndView(state: DrawGuessState, end: DrawGuessEnd, onAction: (DrawGuessAction) -> Unit) {
    LiveMatchEnd(
        gameId = LiveGameId.DRAW_GUESS_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = pluralStringResource(Res.plurals.live_points, standing.points, standing.points),
                detail = stringResource(Res.string.live_draw_standing, standing.guessed, standing.likes),
            )
        },
        winnerNames = end.winnerIds.map { state.users[it]?.name.text() },
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(DrawGuessAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(DrawGuessAction.OnBackToLobbyClick) },
        extra = end.mostLiked?.let { liked -> { MostLikedDrawing(liked = liked, drawerName = state.users[liked.drawerId]?.name.text()) } },
    )
}

@Preview
@Composable
private fun DrawGuessChoosePreview() = DrawGuessPreview(previewDrawGuessState(DrawGuessPhase.CHOOSE, isDrawer = true))

@Preview
@Composable
private fun DrawGuessDrawerPreview() = DrawGuessPreview(previewDrawGuessState(DrawGuessPhase.DRAW, isDrawer = true))

@Preview
@Composable
private fun DrawGuessGuesserPreview() = DrawGuessPreview(previewDrawGuessState(DrawGuessPhase.DRAW))

@Preview(widthDp = 880, heightDp = 400)
@Composable
private fun DrawGuessSidewaysPreview() = DrawGuessPreview(previewDrawGuessState(DrawGuessPhase.DRAW, isDrawer = true))

@Preview
@Composable
private fun DrawGuessRevealPreview() = DrawGuessPreview(previewDrawGuessState(DrawGuessPhase.REVEAL))

@Preview
@Composable
private fun DrawGuessEndPreview() {
    val state = previewDrawGuessState(DrawGuessPhase.REVEAL)
    DrawGuessPreview(state.copy(match = state.match?.copy(end = previewDrawGuessEnd)))
}

@Composable
private fun DrawGuessPreview(state: DrawGuessState) {
    SchneaggchatTheme { DrawGuessScreen(state = state, serverNow = { 30_000L }, onAction = {}, onBackClick = {}) }
}
