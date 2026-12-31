package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerOverview
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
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
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.RaceCall
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.RaceCallText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.RaceCover
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.StartCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.keepSwipesFromBackGesture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.liveWinnerText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.overWholeWindow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.CRASH_FILM_MILLIS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberIsEndDue
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.FrameRate
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.FrameRateCorner
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.GameMeter
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_game_racer_title
import schneaggchatv3mp.composeapp.generated.resources.live_racer_how_to_keys
import schneaggchatv3mp.composeapp.generated.resources.live_racer_how_to_tilt
import schneaggchatv3mp.composeapp.generated.resources.live_racer_how_to_touch
import schneaggchatv3mp.composeapp.generated.resources.live_racer_result_caught
import schneaggchatv3mp.composeapp.generated.resources.live_racer_result_detail
import schneaggchatv3mp.composeapp.generated.resources.live_racer_result_wrecked
import schneaggchatv3mp.composeapp.generated.resources.live_reconnecting
import schneaggchatv3mp.composeapp.generated.resources.live_runner_metres

/** The last moment of a race before its result. */
private const val RACE_END_MILLIS = 4_500L

/** The own crash or the way over the line is seen before the picture goes to somebody else. */
private const val OWN_FINISH_MILLIS = 1_900L


/** Right below the block with the own rank. */
private val BELOW_TOP_BAR = 76.dp

/** All start at once, so they change places all the time at first. */
private const val RANKS_SORT_MILLIS = 5_000L

/** A phone held sideways. */
private val LOW_SCREEN = 500.dp

/** Above the own car. */
private val CountdownPlace = BiasAlignment(horizontalBias = 0f, verticalBias = -0.35f)

/** In the sky, the road below it stays free. */
private val CallPlace = BiasAlignment(horizontalBias = 0f, verticalBias = -0.5f)

/** On a low screen the bar at the top is there. */
private val CallPlaceLow = BiasAlignment(horizontalBias = 0f, verticalBias = -0.3f)

/** What is said quietly stays away from the road, over the boost button. */
private val MinorCallPlace = BiasAlignment(horizontalBias = 0.92f, verticalBias = 0.25f)
private val MinorCallPlaceLow = BiasAlignment(horizontalBias = 0.92f, verticalBias = -0.35f)

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun RacerLiveRoot(onBackClick: () -> Unit, viewModel: RacerLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RacerLiveScreen(state = state, isDesktop = viewModel.isDesktop, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The race over the whole screen, and the winners at the end. */
@Composable
internal fun RacerLiveScreen(
    state: RacerLiveState,
    isDesktop: Boolean,
    serverNow: () -> Long,
    onAction: (RacerLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val overview = state.overview
    val end = overview?.end
    // The next race gets a new chance, the device may only have been too busy
    var canShow3d by remember(state.race) { mutableStateOf(true) }
    val isResultDue = rememberIsEndDue(isOver = end != null, lastMoment = end.takeIf { state.race != null }, millis = RACE_END_MILLIS)
    if (overview != null && state.race != null && !isResultDue && canShow3d) {
        RunningRace(state, overview, state.race, isDesktop, serverNow, onAction, onBackClick, onFailed = { canShow3d = false }, modifier)
        return
    }
    Column(modifier = modifier.fillMaxSize()) {
        LiveGameTitle(title = stringResource(Res.string.live_game_racer_title), onBackClick = onBackClick)
        when {
            isResultDue && end != null -> RaceEndView(state = state, end = end, onAction = onAction)
            !canShow3d -> No3dMessage(onBackClick)
            else -> CenteredProgress()
        }
    }
}

/** The 3D picture fills the whole screen, also behind the bars of the system; everything else lies on it. */
@Composable
private fun RunningRace(
    state: RacerLiveState,
    overview: RacerOverview,
    race: RacerRace,
    isDesktop: Boolean,
    serverNow: () -> Long,
    onAction: (RacerLiveAction) -> Unit,
    onBackClick: () -> Unit,
    onFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isShown by remember(race) { mutableStateOf(false) }
    val steering = rememberRacerSteering(race)
    var isOwnEndSeen by rememberOwnEndSeen(state)
    val followedId = if (state.isWatching && isOwnEndSeen) state.watchedId else state.ownUserId
    val input = if (state.isWatching) {
        // The button below does the same, for everyone who doesn't find the tap
        Modifier.clickable(interactionSource = null, indication = null) {
            if (isOwnEndSeen) onAction(RacerLiveAction.OnWatchNextClick) else isOwnEndSeen = true
        }
    } else {
        Modifier.keepSwipesFromBackGesture().driveWithKeys(steering, onAction)
    }
    val howTo = howToDrive(isDesktop, steering.way)
    val frameRate = remember(race) { FrameRate() }
    val rearView = rememberRearView(race, followedId, state.ownUserId)
    if (!isShown) GiveUpAfterLongStart(race, onFailed)
    HideSystemBars()
    KeepOrientation()
    LifecycleResumeEffect(steering) {
        onPauseOrDispose {
            steering.releaseAll()
            onAction(RacerLiveAction.OnLightHornHold(false))
        }
    }
    Box(modifier = modifier.fillMaxSize().keepScreenOn().then(input)) {
        RacerScene(
            race = race,
            steering = steering,
            followedId = followedId,
            ownCar = state.ownCar,
            picture = state.picture,
            users = state.users,
            serverNow = serverNow,
            onShown = { isShown = true },
            onFailed = onFailed,
            onMeasured = { onAction(RacerLiveAction.OnPictureMeasured(it)) },
            frameRate = frameRate,
            modifier = Modifier.overWholeWindow(),
        )
        BoostGlow(race = race, followedId = followedId, modifier = Modifier.overWholeWindow())
        HornGlowPicture(glow = rearView.glow, users = state.users, modifier = Modifier.overWholeWindow())
        AnimatedVisibility(visible = !isShown, enter = EnterTransition.None, exit = fadeOut(), modifier = Modifier.overWholeWindow()) { RaceCover(LiveGameId.RACER_LIVE, howTo) }
        AnimatedVisibility(visible = isShown, enter = fadeIn(), exit = ExitTransition.None) {
            RaceControls(
                state = state,
                overview = overview,
                race = race,
                steering = steering,
                rearView = rearView,
                frameRate = frameRate,
                followedId = followedId,
                howTo = howTo,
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

@Composable
private fun howToDrive(isDesktop: Boolean, way: SteeringWay): String = stringResource(
    when {
        isDesktop -> Res.string.live_racer_how_to_keys
        way == SteeringWay.TILT -> Res.string.live_racer_how_to_tilt
        else -> Res.string.live_racer_how_to_touch
    },
)

/** Everything that lies on the 3D picture. */
@Composable
private fun RaceControls(
    state: RacerLiveState,
    overview: RacerOverview,
    race: RacerRace,
    steering: RacerSteering,
    rearView: RearView,
    frameRate: FrameRate,
    followedId: String?,
    howTo: String,
    isDesktop: Boolean,
    serverNow: () -> Long,
    onAction: (RacerLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val call = rememberRacerCall(race, state.ownUserId)
    if (overview.end != null) {
        Box(contentAlignment = Alignment.TopCenter, modifier = modifier) {
            HudText(
                text = liveWinnerText(winnerNames = overview.end.winnerNames(state), isOwnWin = state.ownUserId in overview.end.winnerIds),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 48.dp),
            )
        }
        return
    }
    val numbers by rememberRacerNumbers(race, followedId)
    val needle = rememberNeedle(race, followedId)
    val rankChange = rememberRankChange(numbers.rank, followedId, isSorting = { serverNow() < overview.startsAt + RANKS_SORT_MILLIS })
    var isPictureOpen by rememberSaveable { mutableStateOf(false) }
    // While the card with the picture quality is open its slider must not give gas
    val halves = if (isDesktop || state.isWatching || isPictureOpen) Modifier else Modifier.driveWithHalves(steering)
    BoxWithConstraints(modifier = halves.then(modifier)) {
        val isWide = maxWidth > maxHeight
        val isLow = maxHeight < LOW_SCREEN
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(8.dp)) {
            RacerTopBar(numbers = numbers, followedId = followedId, onBackClick = onBackClick)
            HudSpectatorCount()
            if (state.isReconnecting) HudText(text = stringResource(Res.string.live_reconnecting), style = MaterialTheme.typography.titleMedium)
        }
        Column(
            horizontalAlignment = if (isWide) Alignment.End else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = if (isWide) Modifier.align(Alignment.TopEnd).padding(8.dp) else Modifier.align(Alignment.TopCenter).padding(top = BELOW_TOP_BAR),
        ) {
            if (isWide) GameMeter(frameRate, state.pingMillis)
            // First, or it would jump away from the finger when the mirror appears
            if (isPictureOpen) PictureQualityCard(state.picture, frameRate.perSecond, onAction, onClose = { isPictureOpen = false })
            // Nobody behind: the picture stays free
            AnimatedVisibility(visible = rearView.hasMirror && rearView.mirrored.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) { RearMirror(rearView, isSmall = isLow) }
            state.slowPictureHelp?.let { SlowPictureMessage(it, onAction) }
            RaceWarnings(numbers)
            if (rankChange != null) RankChangeText(change = rankChange, drivers = numbers.drivers)
        }
        when {
            state.isWatching -> {
                DialOnly(numbers, needle)
                HudWatchingBar(
                    watchedName = state.watchedId?.let { state.users[it] }?.name.text(),
                    onNextClick = { onAction(RacerLiveAction.OnWatchNextClick) },
                    isWide = isWide,
                    modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                )
            }
            isDesktop -> KeyboardControls(steering = steering, onPictureClick = { isPictureOpen = !isPictureOpen }, numbers = numbers, needle = needle, isWide = isWide, hasDrift = overview.hasDrift, onAction = onAction)
            else -> DrivingControls(steering = steering, onPictureClick = { isPictureOpen = !isPictureOpen }, numbers = numbers, needle = needle, isWide = isWide, hasDrift = overview.hasDrift, onAction = onAction)
        }
        // Upright the mirror needs the middle
        if (!isWide) FrameRateCorner(frameRate, modifier = Modifier.overWholeWindow(), pingMillis = state.pingMillis)
        StartCountdown(startsAt = overview.startsAt, howTo = howTo.takeUnless { state.isWatching }, serverNow = serverNow, modifier = Modifier.align(CountdownPlace))
        if (call != null) RaceCallText(call = call, modifier = Modifier.align(placeOf(call, isLow)))
    }
}

private fun placeOf(call: RaceCall, isLow: Boolean): Alignment = when {
    call.isMinor -> if (isLow) MinorCallPlaceLow else MinorCallPlace
    else -> if (isLow) CallPlaceLow else CallPlace
}

@Composable
private fun RacerEnd.winnerNames(state: RacerLiveState): List<String> = winnerIds.map { state.users[it]?.name.text() }

/** After the own finish or the film of the own crash one watches somebody else. A tap may set it earlier. */
@Composable
private fun rememberOwnEndSeen(state: RacerLiveState): MutableState<Boolean> {
    val isOwnEndSeen = remember(state.race) { mutableStateOf(state.isWatching) }
    LaunchedEffect(state.race, state.isWatching) {
        if (state.isWatching) delay(if (state.own?.outAt != null) CRASH_FILM_MILLIS else OWN_FINISH_MILLIS)
        isOwnEndSeen.value = state.isWatching
    }
    return isOwnEndSeen
}

@Composable
private fun RaceEndView(state: RacerLiveState, end: RacerEnd, onAction: (RacerLiveAction) -> Unit) {
    var canShowCar by remember(state.race) { mutableStateOf(true) }
    val ownCar = state.race?.let { race -> race.own?.let(race::lookOf) }
    val ownPlace = end.standings.find { it.userId == state.ownUserId }?.place
    val ownResult = state.ownRaceResult(end.standings)
    LiveMatchEnd(
        gameId = LiveGameId.RACER_LIVE,
        lines = end.standings.map { standing ->
            val user = state.users[standing.userId]
            LiveEndLine(
                place = standing.place,
                user = user,
                name = user?.name.text(),
                isOwn = standing.userId == state.ownUserId,
                score = standing.score(),
                detail = standing.detail(isCaught = state.overview?.statusOf(standing.userId)?.isCaught == true),
            )
        },
        winnerNames = end.winnerNames(state),
        isOwnWin = state.ownUserId in end.winnerIds,
        lobby = state.lobby,
        ownUserId = state.ownUserId,
        users = state.users,
        onPlayAgainClick = { onAction(RacerLiveAction.OnPlayAgainClick) },
        onBackToLobbyClick = { onAction(RacerLiveAction.OnBackToLobbyClick) },
        picture = if (ownCar != null && ownPlace != null && canShowCar) { { OwnCarOnStand(ownCar, ownPlace, onFailed = { canShowCar = false }) } } else null,
        extra = ownResult?.let { { OwnRaceCard(it, modifier = Modifier.padding(top = 8.dp)) } },
    )
}

/** The time for whoever is over the line, for the others how far they came. */
@Composable
private fun RacerStanding.score(): String = millis?.let(::formatGameTime) ?: stringResource(Res.string.live_runner_metres, metres)

/**
 * Says who is out and why: they stand below everybody who lasted longer, also with more metres. [isCaught]: by the line.
 * Keywords: result, standing, out, wrecked, caught, detail
 */
@Composable
private fun RacerStanding.detail(isCaught: Boolean): String {
    val reason = when {
        !isOut -> null
        isCaught -> stringResource(Res.string.live_racer_result_caught)
        else -> stringResource(Res.string.live_racer_result_wrecked)
    }
    return listOfNotNull(reason, stringResource(Res.string.live_racer_result_detail, rams, closePasses)).joinToString(" · ")
}

@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun RacerLiveScreenPreview() {
    SchneaggchatTheme { RacerLiveScreen(state = previewRacerState(), isDesktop = false, serverNow = { PREVIEW_RACER_NOW }, onAction = {}, onBackClick = {}) }
}

@Preview(widthDp = 360, heightDp = 760)
@Composable
private fun RacerLiveScreenUprightPreview() = RacerLiveScreenPreview()

@Preview
@Composable
private fun RacerEndPreview() {
    SchneaggchatTheme { RaceEndView(state = previewRacerState(), end = previewRacerEnd, onAction = {}) }
}
