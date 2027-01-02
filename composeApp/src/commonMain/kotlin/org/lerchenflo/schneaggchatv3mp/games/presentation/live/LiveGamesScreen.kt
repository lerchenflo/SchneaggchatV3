package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.MOST_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.NORMAL_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.FEWEST_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.MOST_LANES as MOST_TRACK_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.music.track
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayGameMusic
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.blockfall.BlockfallLiveRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.board.BoardLiveRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.boomgrid.BoomGridRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.chess.ChessLiveRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.drawguess.DrawGuessRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.HideSystemBars
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.RacerLiveRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.RacerGarage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.RacerWarmUp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rodeo.RodeoLiveRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass.JassLiveRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.maze.MazeLiveRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.oddoneout.OddOneOutLiveRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements.ElementsRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.RunnerLiveRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.RunnerWarmUp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.salt.SaltRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggguess.GuessLiveRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio.IoLiveRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggo.SchneaggoRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack.BlackjackRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.swipe.SwipeRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock.TarockRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.tower.TowerLiveRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.undercover.UndercoverLiveRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.categories.CategoriesRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.whowroteit.WhoWroteItRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.wordle.WordleRaceRoot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.yatzi.YatziLiveRoot
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.live_connecting
import schneaggchatv3mp.composeapp.generated.resources.live_games_title
import schneaggchatv3mp.composeapp.generated.resources.live_join
import schneaggchatv3mp.composeapp.generated.resources.live_join_bot_hint
import schneaggchatv3mp.composeapp.generated.resources.live_join_next_match_hint
import schneaggchatv3mp.composeapp.generated.resources.live_join_waiting
import schneaggchatv3mp.composeapp.generated.resources.live_leave
import schneaggchatv3mp.composeapp.generated.resources.live_leave_match_message
import schneaggchatv3mp.composeapp.generated.resources.live_leave_match_title
import schneaggchatv3mp.composeapp.generated.resources.live_play_here
import schneaggchatv3mp.composeapp.generated.resources.live_reconnecting
import schneaggchatv3mp.composeapp.generated.resources.live_replaced
import schneaggchatv3mp.composeapp.generated.resources.live_switch_message
import schneaggchatv3mp.composeapp.generated.resources.live_switch_title
import schneaggchatv3mp.composeapp.generated.resources.live_unavailable
import schneaggchatv3mp.composeapp.generated.resources.live_unavailable_hint
import schneaggchatv3mp.composeapp.generated.resources.live_update_required
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_retry

/** Until then a spinner says enough. */
private const val SLOW_CONNECTION_MILLIS = 2_000L

/** Games with time to type. */
private val GAMES_WITH_CHAT = setOf(
    LiveGameId.JASS_LIVE,
    LiveGameId.CHESS_LIVE,
    LiveGameId.YATZI_LIVE,
    LiveGameId.TIC_TAC_TOE_LIVE,
    LiveGameId.FOUR_IN_A_ROW_LIVE,
    LiveGameId.UNDERCOVER_LIVE,
    LiveGameId.SALT_LIVE,
    LiveGameId.TAROCK_LIVE,
    LiveGameId.TOWER_LIVE,
    LiveGameId.SCHNEAGGO_LIVE,
    LiveGameId.BLACKJACK_LIVE,
    LiveGameId.DRAW_GUESS_LIVE,
    LiveGameId.SCHNEAGG_RODEO_LIVE,
    LiveGameId.ELEMENTS_LIVE,
)

private fun lanesOf(settings: Map<String, String>?): Int = settings?.get(LANES_SETTING)?.toIntOrNull()?.coerceIn(1, MOST_LANES) ?: NORMAL_LANES

private fun trackLanesOf(settings: Map<String, String>?): Int = settings?.get(TRACK_LANES_SETTING)?.toIntOrNull()?.coerceIn(FEWEST_LANES, MOST_TRACK_LANES) ?: LANES

/** Their picture has the whole display. */
private val GAMES_WITHOUT_SYSTEM_BARS = setOf(LiveGameId.RUNNER_LIVE, LiveGameId.RACER_LIVE, LiveGameId.ELEMENTS_LIVE)

/** Lists and forms stay readable on tablets and desktop. */
internal val LIVE_CONTENT_MAX_WIDTH = 640.dp

/**
 * The online games area with its [LiveGamesViewModel]. [invitedLobbyId] is set after a tap on an invite: its lobby is joined right away.
 * [gameToHost] is set after a tap on an online game in the games search: an own lobby for it opens right away.
 * Keywords: online, live, games, lobby, invite, host, screen
 */
@Composable
fun LiveGamesRoot(
    invitedLobbyId: String?,
    gameToHost: LiveGameId?,
    viewModel: LiveGamesViewModel = invitedViewModel(invitedLobbyId),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Saved, so a restored screen doesn't open a second lobby
    var isHostingAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (gameToHost != null && !isHostingAsked) viewModel.onAction(LiveGamesAction.OnHostGame(gameToHost))
        isHostingAsked = true
    }

    // Leaves the lobby first, then the area
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = state.lobby != null,
        onBackCompleted = { viewModel.onAction(LiveGamesAction.OnBackClick) },
    )

    PlayGameMusic(track = state.lobby?.run { playedGameId ?: chosenGameId }?.track, isQuiet = state.lobby?.phase != LiveLobbyPhase.RUNNING)

    // Stays for the whole lobby, so a rematch finds it ready as well
    when (state.lobby?.gameId) {
        LiveGameId.RUNNER_LIVE -> RunnerWarmUp(isRaceOpen = state.lobby?.playedGameId != null, lanes = trackLanesOf(state.lobby?.settings))
        LiveGameId.RACER_LIVE -> RacerWarmUp(isRaceOpen = state.lobby?.playedGameId != null, lanes = lanesOf(state.lobby?.settings), hasRails = state.lobby?.settings?.get(RAILS_SETTING) != "false")
        else -> Unit
    }
    // From the countdown on: Android explains it over the picture the first time, that has to be read before the race
    if (state.lobby?.gameId in GAMES_WITHOUT_SYSTEM_BARS && state.lobby?.isBusy == true && state.connection.wasConnected) HideSystemBars()

    LiveGamesScreen(
        state = state,
        serverNow = viewModel::serverNow,
        onAction = viewModel::onAction,
        match = { gameId ->
            when (gameId) {
                LiveGameId.SCHNEAGGGUESS_LIVE -> GuessLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.SCHNEAGG_IO -> IoLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.JASS_LIVE -> JassLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.WORDLE_LIVE -> WordleRaceRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.BLOCKFALL_LIVE -> BlockfallLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.TIC_TAC_TOE_LIVE, LiveGameId.FOUR_IN_A_ROW_LIVE ->
                    BoardLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.CHESS_LIVE -> ChessLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.YATZI_LIVE -> YatziLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.BOOM_GRID_LIVE -> BoomGridRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.TOWER_LIVE -> TowerLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.CATEGORIES_LIVE -> CategoriesRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.WHO_WROTE_IT_LIVE -> WhoWroteItRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.MAZE_LIVE -> MazeLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.SALT_LIVE -> SaltRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.ODD_ONE_OUT_LIVE -> OddOneOutLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.UNDERCOVER_LIVE -> UndercoverLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.TAROCK_LIVE -> TarockRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.SCHNEAGGO_LIVE -> SchneaggoRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.BLACKJACK_LIVE -> BlackjackRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.DRAW_GUESS_LIVE -> DrawGuessRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.SCHNEAGG_RODEO_LIVE -> RodeoLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.RUNNER_LIVE -> RunnerLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.ELEMENTS_LIVE -> ElementsRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.RACER_LIVE -> RacerLiveRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.SWIPE_LIVE -> SwipeRoot(onBackClick = { viewModel.onAction(LiveGamesAction.OnBackClick) })
                LiveGameId.PARTY_LIVE -> Unit
            }
        },
        scenery = { gameId, modifier ->
            // The start covers it, and the race wants the graphics chip for itself
            if (gameId == LiveGameId.RACER_LIVE && state.lobby?.isBusy != true) RacerGarage(modifier) else LiveScenery(gameId = gameId, modifier = modifier)
        },
    )
}

/**
 * The invite is only answered when the screen opens for the first time: once the system has killed the app, the
 * restored screen would answer it again. One that is still open comes back as a card.
 * Keywords: invite, lobby, view model, restore, process death, once
 */
@Composable
private fun invitedViewModel(invitedLobbyId: String?): LiveGamesViewModel {
    var isInviteTaken by rememberSaveable { mutableStateOf(false) }
    val viewModel = koinViewModel<LiveGamesViewModel> { parametersOf(invitedLobbyId.takeUnless { isInviteTaken }) }
    LaunchedEffect(Unit) { isInviteTaken = true }
    return viewModel
}

/** [match] shows the running game over the whole screen. [scenery]: on top of the lobby, there a game can show something of its own. */
@Composable
fun LiveGamesScreen(
    state: LiveGamesState,
    serverNow: () -> Long,
    onAction: (LiveGamesAction) -> Unit,
    match: @Composable (LiveGameId) -> Unit,
    modifier: Modifier = Modifier,
    scenery: @Composable (LiveGameId?, Modifier) -> Unit = { gameId, sceneryModifier -> LiveScenery(gameId = gameId, modifier = sceneryModifier) },
) {
    val playedGame = state.lobby?.playedGameId
    val partyWithWinner = state.partyWithWinnerShown
    Column(modifier = modifier.fillMaxSize()) {
        if (state.connection == LiveConnectionState.RECONNECTING) ReconnectingBar()
        Box(modifier = Modifier.weight(1f)) {
            when {
                state.connection == LiveConnectionState.UNAVAILABLE -> WithTitle(onAction) {
                    LiveMessage(
                        icon = Icons.Default.CloudOff,
                        title = stringResource(Res.string.live_unavailable),
                        text = stringResource(Res.string.live_unavailable_hint),
                        buttonText = stringResource(Res.string.schneaggguess_retry),
                        onButtonClick = { onAction(LiveGamesAction.OnRetryClick) },
                    )
                }
                state.connection == LiveConnectionState.UPDATE_REQUIRED -> WithTitle(onAction) {
                    LiveMessage(icon = Icons.Default.SystemUpdate, title = stringResource(Res.string.live_update_required))
                }
                state.connection == LiveConnectionState.REPLACED -> WithTitle(onAction) {
                    LiveMessage(
                        icon = Icons.Default.Devices,
                        title = stringResource(Res.string.live_replaced),
                        buttonText = stringResource(Res.string.live_play_here),
                        onButtonClick = { onAction(LiveGamesAction.OnRetryClick) },
                    )
                }
                !state.connection.wasConnected -> WithTitle(onAction) { ConnectingProgress() }
                partyWithWinner != null -> LivePartyEnd(state = state, party = partyWithWinner, onAction = onAction)
                state.lobby != null && playedGame != null -> {
                    val chat = chatAccess(state, onAction)
                    CompositionLocalProvider(
                        LocalLiveChat provides chat.takeIf { playedGame in GAMES_WITH_CHAT && !state.lobby.isGone },
                        LocalLiveParty provides partyAccess(state, serverNow, onAction),
                        LocalSpectatorCount provides state.lobby.matchSpectatorCount,
                    ) { match(playedGame) }
                }
                state.lobby != null -> LiveLobbyContent(state = state, lobby = state.lobby, serverNow = serverNow, onAction = onAction, scenery = scenery)
                else -> LiveLobbyList(state = state, onAction = onAction)
            }
        }
        if (state.connection.wasConnected && (state.canJoinMatch || state.isWaitingToJoin)) {
            JoinMatchBar(
                isMatchRunning = state.lobby?.phase == LiveLobbyPhase.RUNNING,
                isWaiting = state.isWaitingToJoin,
                onJoin = { onAction(LiveGamesAction.OnJoinMatch(it)) },
            )
        }
    }

    LiveSheets(state = state, serverNow = serverNow, onAction = onAction)
    if (state.isLeaveDialogShown) LeaveMatchDialog(onAction = onAction)
    if (state.isSwitchDialogShown) SwitchLobbyDialog(onAction = onAction)
    if (state.isEndPartyDialogShown) EndPartyDialog(onAction = onAction)
}

@Composable
private fun WithTitle(onAction: (LiveGamesAction) -> Unit, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        ActivityTitle(
            isTitleScrollable = false,
            title = stringResource(Res.string.live_games_title),
            onBackClick = { onAction(LiveGamesAction.OnBackClick) },
        )
        content()
    }
}

/** A calm full-screen note instead of an error popup. */
@Composable
internal fun LiveMessage(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    buttonText: String? = null,
    onButtonClick: () -> Unit = {},
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        modifier = modifier.fillMaxSize().padding(32.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp),
        )
        Text(text = title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        if (text != null) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 360.dp),
            )
        }
        if (buttonText != null) NormalButton(text = buttonText, onClick = onButtonClick)
    }
}

/** Mostly over at once. Only a slow connection needs an explanation. */
@Composable
private fun ConnectingProgress() {
    var isSlow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SLOW_CONNECTION_MILLIS)
        isSlow = true
    }
    CenteredProgress(text = if (isSlow) stringResource(Res.string.live_connecting) else null)
}

@Composable
internal fun CenteredProgress(modifier: Modifier = Modifier, text: String? = null) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        modifier = modifier.fillMaxSize(),
    ) {
        CircularProgressIndicator()
        if (text != null) Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Below the match for who watches it. [isWaiting]: joined, but only from the next round on. */
@Composable
private fun JoinMatchBar(isMatchRunning: Boolean, isWaiting: Boolean, onJoin: (Boolean) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = stringResource(
                when {
                    isWaiting -> Res.string.live_join_waiting
                    isMatchRunning -> Res.string.live_join_bot_hint
                    else -> Res.string.live_join_next_match_hint
                }
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.weight(1f),
        )
        NormalButton(
            text = stringResource(if (isWaiting) Res.string.cancel else Res.string.live_join),
            onClick = { onJoin(!isWaiting) },
            primary = !isWaiting,
        )
    }
}

@Preview
@Composable
private fun JoinMatchBarPreview() {
    SchneaggchatTheme {
        Column {
            JoinMatchBar(isMatchRunning = true, isWaiting = false, onJoin = {})
            JoinMatchBar(isMatchRunning = true, isWaiting = true, onJoin = {})
        }
    }
}

@Composable
private fun ReconnectingBar() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer).padding(8.dp),
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            strokeWidth = 2.dp,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(Res.string.live_reconnecting),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun LeaveMatchDialog(onAction: (LiveGamesAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(LiveGamesAction.OnLeaveDismiss) },
        title = { Text(stringResource(Res.string.live_leave_match_title)) },
        text = { Text(stringResource(Res.string.live_leave_match_message)) },
        confirmButton = {
            NormalButton(
                text = stringResource(Res.string.live_leave),
                onClick = { onAction(LiveGamesAction.OnLeaveConfirm) },
                destructive = true,
            )
        },
        dismissButton = {
            NormalButton(
                text = stringResource(Res.string.cancel),
                onClick = { onAction(LiveGamesAction.OnLeaveDismiss) },
                primary = false,
            )
        },
    )
}

/** An invite was tapped while the user is in another lobby or match. */
@Composable
private fun SwitchLobbyDialog(onAction: (LiveGamesAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(LiveGamesAction.OnSwitchDismiss) },
        title = { Text(stringResource(Res.string.live_switch_title)) },
        text = { Text(stringResource(Res.string.live_switch_message)) },
        confirmButton = {
            NormalButton(
                text = stringResource(Res.string.live_join),
                onClick = { onAction(LiveGamesAction.OnSwitchConfirm) },
            )
        },
        dismissButton = {
            NormalButton(
                text = stringResource(Res.string.cancel),
                onClick = { onAction(LiveGamesAction.OnSwitchDismiss) },
                primary = false,
            )
        },
    )
}

@Preview
@Composable
private fun LiveUnavailablePreview() {
    SchneaggchatTheme {
        LiveGamesScreen(
            state = LiveGamesState(connection = LiveConnectionState.UNAVAILABLE),
            serverNow = { 0L },
            onAction = {},
            match = {},
        )
    }
}

@Preview
@Composable
private fun LiveLobbyListPreview() {
    SchneaggchatTheme {
        LiveGamesScreen(state = previewListState(), serverNow = { 0L }, onAction = {}, match = {})
    }
}

@Preview
@Composable
private fun LiveLobbyPreview() {
    SchneaggchatTheme {
        LiveGamesScreen(state = previewLobbyState(), serverNow = { 0L }, onAction = {}, match = {})
    }
}

@Preview
@Composable
private fun LeaveMatchDialogPreview() {
    SchneaggchatTheme { LeaveMatchDialog(onAction = {}) }
}

@Preview
@Composable
private fun SwitchLobbyDialogPreview() {
    SchneaggchatTheme { SwitchLobbyDialog(onAction = {}) }
}
