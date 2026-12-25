package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ObjectKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudWatchingBar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveEndLine
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveMessage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveScenery
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.liveWinnerText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.overWholeWindow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberIsEndDue
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.go_back
import schneaggchatv3mp.composeapp.generated.resources.live_game_runner_title
import schneaggchatv3mp.composeapp.generated.resources.live_points
import schneaggchatv3mp.composeapp.generated.resources.live_reconnecting
import schneaggchatv3mp.composeapp.generated.resources.live_runner_go
import schneaggchatv3mp.composeapp.generated.resources.live_runner_how_to
import schneaggchatv3mp.composeapp.generated.resources.live_runner_how_to_keys
import schneaggchatv3mp.composeapp.generated.resources.live_runner_metres
import schneaggchatv3mp.composeapp.generated.resources.live_runner_no_3d
import schneaggchatv3mp.composeapp.generated.resources.live_runner_no_3d_hint
import schneaggchatv3mp.composeapp.generated.resources.live_runner_pushed_you
import schneaggchatv3mp.composeapp.generated.resources.live_runner_result_detail

/** The last moment of a race before its result. */
private const val RACE_END_MILLIS = 4_200L

/** The own last fall is seen before the picture goes to somebody else. */
private const val OWN_FALL_MILLIS = 1_300L

/** Above the own snail. */
private val CountdownPlace = BiasAlignment(horizontalBias = 0f, verticalBias = -0.3f)

/** In the sky, the road below it stays free. */
private val CallPlace = BiasAlignment(horizontalBias = 0f, verticalBias = -0.42f)
private const val COUNT_UP_MILLIS = 1_100
private const val PUSHED_NOTE_MILLIS = 1_800L
private const val COUNTDOWN_FALLS_FROM = 2.2f

/** A device that has not shown anything by then never will. */
private val LONGEST_3D_START = 15.seconds
private val HOW_TO_MAX_WIDTH = 360.dp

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
            !canShow3d -> LiveMessage(
                icon = Icons.Default.ViewInAr,
                title = stringResource(Res.string.live_runner_no_3d),
                text = stringResource(Res.string.live_runner_no_3d_hint),
                buttonText = stringResource(Res.string.go_back),
                onButtonClick = onBackClick,
            )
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
        Modifier.keepSwipesFromBackGesture().steerWithSwipes(onAction).steerRunnerWithKeys(onAction)
    }
    if (!isShown) GiveUpAfterLongStart(race, onFailed)
    HideSystemBars()
    Box(modifier = modifier.fillMaxSize().then(input)) {
        RunnerScene(
            race = race,
            followedId = followedId,
            users = state.users,
            serverNow = serverNow,
            onShown = { isShown = true },
            onFailed = onFailed,
            modifier = Modifier.overWholeWindow(),
        )
        AnimatedVisibility(visible = !isShown, enter = EnterTransition.None, exit = fadeOut(), modifier = Modifier.overWholeWindow()) { RaceCover(howToRide(isDesktop)) }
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

/** The scenery of the lobby's countdown stays until the 3D picture is there. */
@Composable
private fun RaceCover(howTo: String) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LiveScenery(gameId = LiveGameId.RUNNER_LIVE, modifier = Modifier.weight(1f).fillMaxWidth())
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
        ) {
            CircularProgressIndicator()
            Text(
                text = howTo,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = HOW_TO_MAX_WIDTH),
            )
        }
    }
}

@Composable
private fun howToRide(isDesktop: Boolean): String = stringResource(if (isDesktop) Res.string.live_runner_how_to_keys else Res.string.live_runner_how_to)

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
    val pusherId = rememberPusherId(race, state.ownUserId)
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
            RunnerTopBar(state = state, match = match, numbers = numbers, serverNow = serverNow, onBackClick = onBackClick)
            state.placeWhenOut?.let { OwnPlace(place = it) }
            if (state.isReconnecting) HudText(text = stringResource(Res.string.live_reconnecting), style = MaterialTheme.typography.titleMedium)
            if (pusherId != null) {
                HudText(text = stringResource(Res.string.live_runner_pushed_you, state.users[pusherId]?.name.text()), style = MaterialTheme.typography.titleMedium)
            }
        }
        RunnerEffects(effects = numbers.effects, serverNow = serverNow, modifier = Modifier.align(Alignment.BottomStart).padding(16.dp))
        if (state.isWatching) {
            HudWatchingBar(
                watchedName = state.watchedId?.let { state.users[it] }?.name.text(),
                onNextClick = { onAction(RunnerLiveAction.OnWatchNextClick) },
                isWide = isWide,
                // The followed runner is in the middle, a wide picture has room beside it
                modifier = Modifier.align(if (isWide) Alignment.BottomEnd else Alignment.BottomCenter).padding(16.dp),
            )
        } else {
            RunnerButtons(numbers = numbers, serverNow = serverNow, onAction = onAction, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp))
        }
        StartCountdown(
            startsAt = match.startsAt,
            howTo = howToRide(isDesktop).takeUnless { state.isWatching },
            serverNow = serverNow,
            modifier = Modifier.align(CountdownPlace),
        )
        if (!state.isWatching) rememberRaceCall(race, state.ownUserId, match.mode)?.let { RaceCallText(call = it, modifier = Modifier.align(CallPlace)) }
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

/** Counts only while the app is seen: in the background nothing is drawn. */
@Composable
private fun GiveUpAfterLongStart(race: RunnerRace, onFailed: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(race, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(LONGEST_3D_START)
            onFailed()
        }
    }
}

/** Who pushed the own runner a moment ago. The phone vibrates with everything that happens to that runner. */
@Composable
private fun rememberPusherId(race: RunnerRace, ownUserId: String): String? {
    val haptic = LocalHapticFeedback.current
    var lastPush by remember(race) { mutableStateOf<RunnerHappening.Push?>(null) }
    LaunchedEffect(race, haptic) {
        val happenings = race.happenings.reader()
        val feel = { happening: RunnerHappening ->
            vibrationOf(happening, ownUserId)?.let(haptic::performHapticFeedback)
            if (happening is RunnerHappening.Push && happening.toId == ownUserId) lastPush = happening
        }
        while (true) withFrameNanos { happenings.readNew(feel) }
    }
    LaunchedEffect(lastPush) {
        delay(PUSHED_NOTE_MILLIS)
        lastPush = null
    }
    return lastPush?.fromId
}

private fun vibrationOf(happening: RunnerHappening, ownUserId: String): HapticFeedbackType? = when (happening) {
    is RunnerHappening.Crash -> HapticFeedbackType.LongPress.takeIf { happening.userId == ownUserId }
    is RunnerHappening.Slip -> HapticFeedbackType.LongPress.takeIf { happening.userId == ownUserId }
    is RunnerHappening.Push -> HapticFeedbackType.LongPress.takeIf { ownUserId == happening.toId || ownUserId == happening.fromId && happening.toId != null }
    is RunnerHappening.Pickup -> HapticFeedbackType.Confirm.takeIf { happening.thing.kind != ObjectKind.COIN }
    is RunnerHappening.EdgeTouched, is RunnerHappening.DuckedUnder, is RunnerHappening.CloseCall -> HapticFeedbackType.SegmentTick
    is RunnerHappening.Swing -> HapticFeedbackType.SegmentTick.takeIf { happening.userId == ownUserId }
    is RunnerHappening.ItemTaken, is RunnerHappening.Out, is RunnerHappening.SlimeThrown, RunnerHappening.OwnMove -> null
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

/** Over the track, so everyone can already see where they start. */
@Composable
private fun StartCountdown(startsAt: Long, howTo: String?, serverNow: () -> Long, modifier: Modifier = Modifier) {
    val seconds by rememberSecondsUntil(startsAt, serverNow)
    var hasWaited by remember { mutableStateOf(false) }
    if (seconds <= 0) {
        if (hasWaited) RaceCallText(call = RaceCall(number = 0, text = Res.string.live_runner_go), modifier = modifier)
        return
    }
    LaunchedEffect(Unit) { hasWaited = true }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier.padding(24.dp)) {
        CountdownNumber(seconds)
        if (howTo != null) HudText(text = howTo, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.widthIn(max = HOW_TO_MAX_WIDTH))
    }
}

/** Every second falls into the picture. */
@Composable
private fun CountdownNumber(seconds: Int) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(seconds) {
        scale.snapTo(COUNTDOWN_FALLS_FROM)
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    ArcadeText(
        text = seconds.toString(),
        style = MaterialTheme.typography.displayLarge,
        modifier = Modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
    )
}

/** From 0 to 1, for numbers that count up to their value. */
@Composable
private fun rememberCountUp(): State<Float> {
    val share = remember { Animatable(0f) }
    LaunchedEffect(Unit) { share.animateTo(1f, tween(COUNT_UP_MILLIS, easing = FastOutSlowInEasing)) }
    return share.asState()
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
