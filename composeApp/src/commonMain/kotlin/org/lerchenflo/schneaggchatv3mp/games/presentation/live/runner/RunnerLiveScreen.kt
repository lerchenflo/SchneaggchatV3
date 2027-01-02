package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ButtonSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ObjectKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSpectatorCount
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudWatchingBar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.GiveUpAfterLongStart
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.HideSystemBars
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.No3dMessage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.RaceCover
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.StartCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.Vibration
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.keepSwipesFromBackGesture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.rememberCountUp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.rememberVibrator
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.liveWinnerText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.overWholeWindow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberIsEndDue
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.FrameRate
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.FrameRateCorner
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_game_runner_title
import schneaggchatv3mp.composeapp.generated.resources.live_points
import schneaggchatv3mp.composeapp.generated.resources.live_reconnecting
import schneaggchatv3mp.composeapp.generated.resources.live_runner_how_to
import schneaggchatv3mp.composeapp.generated.resources.live_runner_how_to_keys
import schneaggchatv3mp.composeapp.generated.resources.live_runner_how_to_keys_no_push
import schneaggchatv3mp.composeapp.generated.resources.live_runner_how_to_no_push
import schneaggchatv3mp.composeapp.generated.resources.live_runner_metres
import schneaggchatv3mp.composeapp.generated.resources.live_runner_result_detail
import kotlin.math.roundToInt

/** The last moment of a race before its result. */
private const val RACE_END_MILLIS = 4_200L

/** The own last fall is seen before the picture goes to somebody else. */
private const val OWN_FALL_MILLIS = 1_300L

/** Above the own snail. */
internal val CountdownPlace = BiasAlignment(horizontalBias = 0f, verticalBias = -0.3f)

/** In the sky, the road below it stays free. */
internal val PopUpPlace = BiasAlignment(horizontalBias = 0f, verticalBias = -0.42f)

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun RunnerLiveRoot(onBackClick: () -> Unit, viewModel: RunnerLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RunnerLiveScreen(state = state, isDesktop = viewModel.isDesktop, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The race over the whole screen, and the winners at the end. */
@Composable
internal fun RunnerLiveScreen(
    state: RunnerLiveState,
    isDesktop: Boolean,
    serverNow: () -> Long,
    onAction: (RunnerLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val match = state.match
    val end = match?.end
    // The next race gets a new chance, the device may only have been too busy
    var canShow3d by remember(state.race) { mutableStateOf(true) }
    val isResultDue = rememberIsEndDue(isOver = end != null, lastMoment = end.takeIf { state.race != null }, millis = RACE_END_MILLIS)
    if (match != null && state.race != null && !isResultDue && canShow3d) {
        RunningRace(state, match, state.race, isDesktop, serverNow, onAction, onBackClick, onFailed = { canShow3d = false }, modifier)
        return
    }
    Column(modifier = modifier.fillMaxSize()) {
        LiveGameTitle(title = stringResource(Res.string.live_game_runner_title), onBackClick = onBackClick)
        when {
            isResultDue && match != null && end != null -> RaceEndView(state = state, match = match, end = end, onAction = onAction)
            !canShow3d -> No3dMessage(onBackClick)
            else -> CenteredProgress()
        }
    }
}

/** The 3D picture fills the whole screen, also behind the bars of the system; everything else lies on it. */
@Composable
private fun RunningRace(
    state: RunnerLiveState,
    match: RunnerMatch,
    race: RunnerRace,
    isDesktop: Boolean,
    serverNow: () -> Long,
    onAction: (RunnerLiveAction) -> Unit,
    onBackClick: () -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isShown by remember(race) { mutableStateOf(false) }
    val followedId = rememberFollowedId(state)
    val numbers by rememberRunnerNumbers(race, followedId)
    val input = if (state.isWatching) {
        // The button below does the same, for everyone who doesn't find the tap
        Modifier.clickable(interactionSource = null, indication = null) { onAction(RunnerLiveAction.OnWatchNextClick) }
    } else {
        Modifier.keepSwipesFromBackGesture().steerWithFingers(onAction).steerRunnerWithKeys(onAction)
    }
    val frameRate = remember(race) { FrameRate() }
    if (!isShown) GiveUpAfterLongStart(race, onFailed)
    HideSystemBars()
    Box(modifier = modifier.fillMaxSize().keepScreenOn().then(input)) {
        RunnerScene(
            race = race,
            followedId = followedId,
            users = state.users,
            serverNow = serverNow,
            onShown = { isShown = true },
            onFailed = onFailed,
            frameRate = frameRate.takeIf { state.showsFrameRate },
            modifier = Modifier.overWholeWindow(),
        )
        if (state.showsFrameRate) FrameRateCorner(frameRate, modifier = Modifier.overWholeWindow())
        AnimatedVisibility(visible = !isShown, enter = EnterTransition.None, exit = fadeOut(), modifier = Modifier.overWholeWindow()) { RaceCover(LiveGameId.RUNNER_LIVE, howToRide(isDesktop, match.hasPushing)) }
        AnimatedVisibility(visible = isShown, enter = fadeIn(), exit = ExitTransition.None) {
            RaceControls(
                state = state,
                match = match,
                race = race,
                numbers = numbers,
                isDesktop = isDesktop,
                serverNow = serverNow,
                onAction = onAction,
                onBackClick = onBackClick,
                // With hidden bars the app's content begins at the very edge
                modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout.exclude(WindowInsets.systemBars)),
            )
        }
    }
}

/**
 * Only names what works in this match.
 * Keywords: how to, controls, help, keys, swipe, push
 */
@Composable
private fun howToRide(isDesktop: Boolean, hasPushing: Boolean): String = stringResource(
    when {
        isDesktop && hasPushing -> Res.string.live_runner_how_to_keys
        isDesktop -> Res.string.live_runner_how_to_keys_no_push
        hasPushing -> Res.string.live_runner_how_to
        else -> Res.string.live_runner_how_to_no_push
    },
)

/** Everything that lies on the 3D picture. */
@Composable
private fun RaceControls(
    state: RunnerLiveState,
    match: RunnerMatch,
    race: RunnerRace,
    numbers: RunnerNumbers,
    isDesktop: Boolean,
    serverNow: () -> Long,
    onAction: (RunnerLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VibrateWithRace(race, state.ownUserId)
    SoundWithRace(race, state.ownUserId, hasWon = match.end != null && state.ownUserId in match.end.winnerIds)
    if (match.end != null) {
        WinnerCall(state = state, end = match.end, modifier = modifier)
        return
    }
    BoxWithConstraints(modifier = modifier) {
        val isWide = maxWidth > maxHeight
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().padding(8.dp),
        ) {
            RunnerTopBar(match = match, numbers = numbers, serverNow = serverNow, onBackClick = onBackClick) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RunnerStandings(state, match.mode)
                    HudSpectatorCount()
                }
            }
            state.placeWhenOut?.let { OwnPlace(place = it) }
            if (state.isReconnecting) HudText(text = stringResource(Res.string.live_reconnecting), style = MaterialTheme.typography.titleMedium)
        }
        val areButtonsLeft = !state.isWatching && state.buttonSide == ButtonSide.LEFT
        val buttonCorner = if (areButtonsLeft) Alignment.BottomStart else Alignment.BottomEnd
        val freeCorner = if (areButtonsLeft) Alignment.BottomEnd else Alignment.BottomStart
        RunnerEffects(effects = numbers.effects, serverNow = serverNow, modifier = Modifier.align(freeCorner).padding(16.dp))
        if (state.isWatching) {
            HudWatchingBar(
                watchedName = state.watchedId?.let { state.users[it] }?.name.text(),
                onNextClick = { onAction(RunnerLiveAction.OnWatchNextClick) },
                isWide = isWide,
                // The followed runner is in the middle, a wide picture has room beside it
                modifier = Modifier.align(if (isWide) Alignment.BottomEnd else Alignment.BottomCenter).padding(16.dp),
            )
        } else {
            RunnerButtons(numbers = numbers, hasPushing = match.hasPushing, serverNow = serverNow, onAction = onAction, modifier = Modifier.align(buttonCorner).padding(16.dp))
            SwapSidesButton(
                startsAt = match.startsAt,
                serverNow = serverNow,
                onClick = { onAction(RunnerLiveAction.OnSwapSidesClick) },
                modifier = Modifier.align(freeCorner).padding(16.dp),
            )
        }
        StartCountdown(
            startsAt = match.startsAt,
            howTo = howToRide(isDesktop, match.hasPushing).takeUnless { state.isWatching },
            serverNow = serverNow,
            modifier = Modifier.align(CountdownPlace),
        )
        if (!state.isWatching) rememberRunnerPopUp(race, state.ownUserId, match.mode)?.let { RunnerPopUpIcon(it, state.users, modifier = Modifier.align(PopUpPlace)) }
    }
}

/** Over the podium, until the result with all runners comes. */
@Composable
private fun WinnerCall(state: RunnerLiveState, end: RunnerEnd, modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.TopCenter, modifier = modifier) {
        HudText(
            text = liveWinnerText(winnerNames = end.winnerNames(state), isOwnWin = state.ownUserId in end.winnerIds),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 72.dp),
        )
    }
}

@Composable
private fun RunnerEnd.winnerNames(state: RunnerLiveState): List<String> = winnerIds.map { state.users[it]?.name.text() }

/**
 * The phone vibrates with everything that happens to the own runner.
 * Keywords: vibrate, vibration, feel, haptic, happening
 */
@Composable
internal fun VibrateWithRace(race: RunnerRace, ownUserId: String) {
    val vibrator = rememberVibrator()
    LaunchedEffect(race, vibrator) {
        val happenings = race.happenings.reader()
        val feel = { happening: RunnerHappening ->
            vibrationOf(happening, ownUserId)?.let(vibrator::play)
            Unit
        }
        while (true) withFrameNanos { happenings.readNew(feel) }
    }
}

private fun vibrationOf(happening: RunnerHappening, ownUserId: String): Vibration? = when (happening) {
    is RunnerHappening.Crash -> Vibration.CRASH.takeIf { happening.userId == ownUserId }
    is RunnerHappening.Slip -> Vibration.PUSH.takeIf { happening.userId == ownUserId }
    is RunnerHappening.Push -> Vibration.PUSH.takeIf { ownUserId == happening.toId || ownUserId == happening.fromId && happening.toId != null }
    is RunnerHappening.Pickup -> if (happening.thing.kind == ObjectKind.COIN) Vibration.TOUCH else Vibration.CONFIRM
    is RunnerHappening.EdgeTouched, is RunnerHappening.DuckedUnder, is RunnerHappening.CloseCall -> Vibration.TICK
    is RunnerHappening.Swing -> Vibration.TICK.takeIf { happening.userId == ownUserId }
    is RunnerHappening.ItemTaken, is RunnerHappening.Out, is RunnerHappening.SlimeThrown, is RunnerHappening.OwnMove -> null
}

/** The own runner, and after its last fall whom one watches. */
@Composable
private fun rememberFollowedId(state: RunnerLiveState): String? {
    var isOwnFallSeen by remember(state.race) { mutableStateOf(state.isWatching) }
    LaunchedEffect(state.race, state.isWatching) {
        if (state.isWatching) delay(OWN_FALL_MILLIS)
        isOwnFallSeen = state.isWatching
    }
    return if (state.isWatching && isOwnFallSeen) state.watchedId else state.ownUserId
}

@Composable
private fun RaceEndView(state: RunnerLiveState, match: RunnerMatch, end: RunnerEnd, onAction: (RunnerLiveAction) -> Unit) {
    val countedShare by rememberCountUp()
    fun counted(value: Int) = (value * countedShare).roundToInt()
    LiveMatchEnd(
        gameId = LiveGameId.RUNNER_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = when (match.mode) {
                    RunnerMode.LAST_RUNNER -> stringResource(Res.string.live_runner_metres, counted(standing.metres))
                    RunnerMode.POINTS -> counted(standing.points).let { pluralStringResource(Res.plurals.live_points, it, it) }
                },
                detail = stringResource(Res.string.live_runner_result_detail, standing.coins, standing.pushes),
            )
        },
        winnerNames = end.winnerNames(state),
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(RunnerLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(RunnerLiveAction.OnBackToLobbyClick) },
    )
}

@Preview
@Composable
private fun RunnerLiveScreenPreview() {
    SchneaggchatTheme { RunnerLiveScreen(state = previewRunnerState(), isDesktop = false, serverNow = { 30_000L }, onAction = {}, onBackClick = {}) }
}

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun RunnerLiveScreenSidewaysPreview() {
    SchneaggchatTheme { RunnerLiveScreen(state = previewRunnerState(RunnerMode.POINTS), isDesktop = true, serverNow = { 30_000L }, onAction = {}, onBackClick = {}) }
}

@Preview
@Composable
private fun RunnerLiveEndPreview() {
    val state = previewRunnerState()
    val match = state.match ?: return
    SchneaggchatTheme { RaceEndView(state = state, match = match, end = previewRunnerEnd, onAction = {}) }
}
