package org.lerchenflo.schneaggchatv3mp.games.presentation.snailrush

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameTrack
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameMusicButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameOverOverlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.GamePauseOverlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameStartOverlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayGameMusic
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudSurface
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.GiveUpAfterLongStart
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.HideSystemBars
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.No3dMessage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.RaceCover
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.StartCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.keepSwipesFromBackGesture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.overWholeWindow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.CountdownPlace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.PopUpPlace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.RunnerEffects
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.RunnerLiveAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.RunnerPopUpIcon
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.RunnerScene
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.RunnerTopBar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.SoundWithRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.VibrateWithRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.previewRunnerState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.rememberRunnerNumbers
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.rememberRunnerPopUp
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.steerRunnerWithKeys
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.steerWithFingers
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.game_pause
import schneaggchatv3mp.composeapp.generated.resources.games_snailrush_how_to_keys
import schneaggchatv3mp.composeapp.generated.resources.games_snailrush_instructions
import schneaggchatv3mp.composeapp.generated.resources.live_game_runner_title
import schneaggchatv3mp.composeapp.generated.resources.live_games_title
import schneaggchatv3mp.composeapp.generated.resources.live_runner_how_to_no_push

/**
 * Snail Rush alone. The run pauses when the app is no longer in front, and is lost when the screen is left.
 * Keywords: snail rush, solo, runner, single player, game
 */
@Composable
fun SnailRushRoot(onBackClick: () -> Unit, onPlayOnlineClick: () -> Unit, viewModel: SnailRushViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlayGameMusic(GameTrack.RUNNER)
    LifecycleResumeEffect(viewModel) {
        onPauseOrDispose { viewModel.onAction(SnailRushAction.OnPause) }
    }
    SnailRushScreen(
        state = state,
        isDesktop = viewModel.isDesktop,
        times = remember(viewModel) { SnailRushTimes(viewModel::runTime, viewModel::uptime, viewModel::isStanding) },
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
        onPlayOnlineClick = onPlayOnlineClick,
    )
}

/** The clocks of [SnailRushViewModel], asked with every picture and never a reason to compose anew. */
internal class SnailRushTimes(val run: () -> Long, val uptime: () -> Long, val isStanding: () -> Boolean)

/**
 * The start, the run over the whole screen, and on top of it the pause or the result.
 * Keywords: snail rush, screen, start, pause, game over
 */
@Composable
internal fun SnailRushScreen(
    state: SnailRushState,
    isDesktop: Boolean,
    times: SnailRushTimes,
    onAction: (SnailRushAction) -> Unit,
    onBackClick: () -> Unit,
    onPlayOnlineClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The next run gets a new chance, the device may only have been too busy
    var canShow3d by remember(state.race) { mutableStateOf(true) }
    val title = stringResource(Res.string.live_game_runner_title)
    if (state.race == null || state.match == null || !canShow3d) {
        Column(modifier = modifier.fillMaxSize()) {
            ActivityTitle(title = title, onBackClick = onBackClick, actions = { GameMusicButton() })
            if (canShow3d) SnailRushStart(title, onAction, onPlayOnlineClick) else No3dMessage(onBackClick)
        }
        return
    }
    HideSystemBars()
    Box(modifier = modifier.fillMaxSize()) {
        SoloRun(state, state.match, state.race, isDesktop, times, onAction, onBackClick, onFailed = { canShow3d = false })
        if (state.result != null) {
            GameOverOverlay(
                game = GameId.SNAIL_RUSH,
                finalScore = state.result.score,
                finalTimeMillis = state.result.timeMillis,
                onRestart = { onAction(SnailRushAction.OnStart) },
                onExit = onBackClick,
                modifier = Modifier.overWholeWindow(),
            )
        } else if (state.isPaused) {
            GamePauseOverlay(onResume = { onAction(SnailRushAction.OnResume) }, modifier = Modifier.overWholeWindow())
        }
    }
}

/**
 * What it is about, and the way to the online game.
 * Keywords: start, instructions, explanation, play online
 */
@Composable
private fun SnailRushStart(title: String, onAction: (SnailRushAction) -> Unit, onPlayOnlineClick: () -> Unit) = GameStartOverlay(
    title = title,
    explanation = stringResource(Res.string.games_snailrush_instructions),
    onStart = { onAction(SnailRushAction.OnStart) },
    footer = { NormalButton(text = stringResource(Res.string.live_games_title), onClick = onPlayOnlineClick, primary = false, modifier = Modifier.padding(top = 24.dp)) },
)

/**
 * The 3D picture behind everything, also behind the bars of the system. Fingers and keys only steer while somebody runs.
 * Keywords: run, 3d, picture, steering, solo
 */
@Composable
private fun SoloRun(
    state: SnailRushState,
    match: RunnerMatch,
    race: RunnerRace,
    isDesktop: Boolean,
    times: SnailRushTimes,
    onAction: (SnailRushAction) -> Unit,
    onBackClick: () -> Unit,
    onFailed: () -> Unit,
) {
    var isShown by remember(race) { mutableStateOf(false) }
    if (!isShown) GiveUpAfterLongStart(race, onFailed)
    val howTo = stringResource(if (isDesktop) Res.string.games_snailrush_how_to_keys else Res.string.live_runner_how_to_no_push)
    Box(modifier = Modifier.fillMaxSize().keepScreenOn().then(if (state.isRunning && !state.isPaused) steering(onAction) else Modifier)) {
        RunnerScene(
            race = race,
            followedId = state.ownUserId,
            users = state.users,
            serverNow = times.run,
            onShown = {
                isShown = true
                onAction(SnailRushAction.OnSceneShown)
            },
            onFailed = onFailed,
            frameRate = null,
            modifier = Modifier.overWholeWindow(),
            isStanding = times.isStanding,
        )
        AnimatedVisibility(visible = !isShown, enter = EnterTransition.None, exit = fadeOut(), modifier = Modifier.overWholeWindow()) { RaceCover(LiveGameId.RUNNER_LIVE, howTo) }
        AnimatedVisibility(visible = isShown, enter = fadeIn(), exit = ExitTransition.None) {
            SoloControls(
                state = state,
                match = match,
                race = race,
                howTo = howTo,
                times = times,
                onAction = onAction,
                onBackClick = onBackClick,
                // With hidden bars the app's content begins at the very edge
                modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout.exclude(WindowInsets.systemBars)),
            )
        }
    }
}

/**
 * Swipes, and arrow keys on a computer.
 * Keywords: steering, swipe, keys, input
 */
@Composable
private fun steering(onAction: (SnailRushAction) -> Unit): Modifier {
    val steer = remember(onAction) { { move: RunnerLiveAction -> onAction(SnailRushAction.OnSteer(move)) } }
    return Modifier.keepSwipesFromBackGesture().steerWithFingers(steer).steerRunnerWithKeys(steer)
}

/**
 * Everything that lies on the 3D picture: numbers, pause, running items, countdowns and short icons.
 * Keywords: controls, hud, pause, countdown, effects
 */
@Composable
private fun SoloControls(
    state: SnailRushState,
    match: RunnerMatch,
    race: RunnerRace,
    howTo: String,
    times: SnailRushTimes,
    onAction: (SnailRushAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val numbers by rememberRunnerNumbers(race, state.ownUserId)
    VibrateWithRace(race, state.ownUserId)
    SoundWithRace(race, state.ownUserId, hasWon = false)
    Box(modifier = modifier) {
        RunnerTopBar(match = match, numbers = numbers, serverNow = times.run, onBackClick = onBackClick, modifier = Modifier.padding(8.dp)) {
            if (state.isRunning) PauseButton(onClick = { onAction(SnailRushAction.OnPause) })
        }
        RunnerEffects(effects = numbers.effects, serverNow = times.run, modifier = Modifier.align(Alignment.BottomStart).padding(16.dp))
        StartCountdown(startsAt = match.startsAt, howTo = howTo, serverNow = times.run, modifier = Modifier.align(CountdownPlace))
        if (state.goesOnAt != null) key(state.goesOnAt) {
            StartCountdown(startsAt = state.goesOnAt, howTo = null, serverNow = times.uptime, modifier = Modifier.align(CountdownPlace))
        }
        // The only crash costs the only life, whatever the points say
        rememberRunnerPopUp(race, state.ownUserId, RunnerMode.LAST_RUNNER)?.let { RunnerPopUpIcon(it, state.users, modifier = Modifier.align(PopUpPlace)) }
    }
}

/**
 * Readable on every picture.
 * Keywords: pause, button, stop, round
 */
@Composable
private fun PauseButton(onClick: () -> Unit) = HudSurface(shape = CircleShape) {
    IconButton(onClick = onClick) { Icon(imageVector = Icons.Default.Pause, contentDescription = stringResource(Res.string.game_pause)) }
}

private val previewTimes = SnailRushTimes(run = { 30_000L }, uptime = { 0L }, isStanding = { true })

@Preview
@Composable
private fun SnailRushStartPreview() {
    SchneaggchatTheme { SnailRushScreen(state = SnailRushState(), isDesktop = false, times = previewTimes, onAction = {}, onBackClick = {}, onPlayOnlineClick = {}) }
}

@Preview
@Composable
private fun SnailRushPausePreview() {
    val run = previewRunnerState(RunnerMode.POINTS)
    val state = SnailRushState(ownUserId = run.ownUserId, users = run.users, race = run.race, match = run.match, isPaused = true)
    SchneaggchatTheme { SnailRushScreen(state = state, isDesktop = false, times = previewTimes, onAction = {}, onBackClick = {}, onPlayOnlineClick = {}) }
}
