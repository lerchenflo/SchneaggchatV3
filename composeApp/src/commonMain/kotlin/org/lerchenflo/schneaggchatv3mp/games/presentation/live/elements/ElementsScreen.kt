package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsStage
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsPlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.CenteredProgress
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.HudText
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGameTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.overWholeWindow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberIsEndDue
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rememberSecondsUntil
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.HideSystemBars
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.keepSwipesFromBackGesture
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_elements_wants_again
import schneaggchatv3mp.composeapp.generated.resources.live_elements_wants_to_give_up
import schneaggchatv3mp.composeapp.generated.resources.live_elements_wants_to_skip
import schneaggchatv3mp.composeapp.generated.resources.live_game_elements_title
import schneaggchatv3mp.composeapp.generated.resources.live_reconnecting
import schneaggchatv3mp.composeapp.generated.resources.live_watching

/** The stars of the last level are seen for this long before the result comes. */
private const val LAST_LEVEL_MILLIS = 4_500L

/** A level that starts again after a death does so faster, without any words. */
private const val LONGEST_RESTART_MILLIS = 1_600L

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun ElementsRoot(onBackClick: () -> Unit, viewModel: ElementsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ElementsScreen(state = state, hasKeyboard = viewModel.hasKeyboard, serverNow = viewModel::serverNow, onAction = viewModel::onAction, onBackClick = onBackClick)
}

/** The running level over the whole screen, and the stars of all levels at the end. */
@Composable
internal fun ElementsScreen(
    state: ElementsState,
    hasKeyboard: Boolean,
    serverNow: () -> Long,
    onAction: (ElementsAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val match = state.match
    val stage = match?.stage
    val end = match?.end
    val isResultDue = rememberIsEndDue(isOver = end != null, lastMoment = match?.stageEnd, millis = LAST_LEVEL_MILLIS)
    if (state.play != null && match != null && stage != null && !isResultDue) {
        RunningLevel(state, match, stage, state.play, hasKeyboard, serverNow, onAction, onBackClick, modifier)
        return
    }
    Column(modifier = modifier.fillMaxSize()) {
        LiveGameTitle(title = stringResource(Res.string.live_game_elements_title), onBackClick = onBackClick)
        if (end != null) ElementsEndView(state = state, end = end, onAction = onAction) else CenteredProgress()
    }
}

@Composable
private fun RunningLevel(
    state: ElementsState,
    match: ElementsMatch,
    stage: ElementsStage,
    play: ElementsPlay,
    hasKeyboard: Boolean,
    serverNow: () -> Long,
    onAction: (ElementsAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // A level that starts again closes it, so nobody stands there without seeing it
    var isPauseOpen by remember(stage.epoch) { mutableStateOf(false) }
    val steering = rememberElementsSteering(onAction)
    val canSteer = play.own != null && !hasKeyboard
    HideSystemBars()
    BoxWithConstraints(modifier = modifier.fillMaxSize().keepScreenOn().keepSwipesFromBackGesture().steerElementsWithKeys(steering, isActive = !isPauseOpen)) {
        Box(modifier = Modifier.overWholeWindow().background(ElementsColors.shadow))
        val isWide = maxWidth > maxHeight
        val buttons = @Composable { buttonsModifier: Modifier -> if (canSteer) SteeringButtons(steering, isOverPicture = isWide, buttonsModifier) }
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout.exclude(WindowInsets.systemBars))) {
            val topBar = @Composable { ElementsTopBar(match = match, stage = stage, isWide = isWide, serverNow = serverNow, onPauseClick = { isPauseOpen = true }) }
            val board = @Composable { boardModifier: Modifier ->
                ElementsBoard(play = play, players = stage.players, users = state.users, ownUserId = state.ownUserId, serverNow = serverNow, modifier = boardModifier)
            }
            if (isWide) {
                board(Modifier.fillMaxSize())
                topBar()
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    topBar()
                    board(Modifier.weight(1f).fillMaxWidth())
                    buttons(Modifier)
                }
            }
            LevelNotes(state, match, stage, play, hasKeyboard, serverNow, modifier = Modifier.align(Alignment.Center))
        }
        // In the corners there is no camera, and the further out they are the less of the level they cover
        if (isWide) buttons(Modifier.align(Alignment.BottomCenter))
    }
    if (isPauseOpen) {
        ElementsPauseMenu(
            state = state,
            onAction = onAction,
            onLeaveClick = {
                isPauseOpen = false
                onBackClick()
            },
            onDismiss = { isPauseOpen = false },
        )
    }
}

@Composable
private fun SteeringButtons(steering: ElementsSteering, isOverPicture: Boolean, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.Bottom, modifier = modifier.fillMaxWidth()) {
        WalkButtons(steering, isOverPicture)
        Spacer(modifier = Modifier.weight(1f))
        JumpButton(steering, isOverPicture)
    }
}

/** What has to be read right now, in the middle of the picture. Touches go through it. */
@Composable
private fun LevelNotes(state: ElementsState, match: ElementsMatch, stage: ElementsStage, play: ElementsPlay, hasKeyboard: Boolean, serverNow: () -> Long, modifier: Modifier = Modifier) {
    val seconds by rememberSecondsUntil(stage.startsAt, serverNow)
    val isIntro = remember(stage.epoch) { stage.startsAt - serverNow() > LONGEST_RESTART_MILLIS }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.padding(horizontal = 16.dp)) {
        when {
            match.stageEnd != null -> LevelEndCard(stage = stage, end = match.stageEnd, serverNow = serverNow)
            isIntro && seconds > 0 -> LevelIntro(stage = stage, ownElement = play.own?.player?.element, seconds = seconds, hasKeyboard = hasKeyboard)
        }
        if (state.isReconnecting) HudText(text = stringResource(Res.string.live_reconnecting), style = MaterialTheme.typography.titleMedium)
        if (state.isWatching && match.stageEnd == null) HudText(text = stringResource(Res.string.live_watching), style = MaterialTheme.typography.labelLarge)
        wishOfOthers(state, match)?.let { HudText(text = it, style = MaterialTheme.typography.labelLarge) }
    }
}

/** Null when nobody waits for the own answer. */
@Composable
private fun wishOfOthers(state: ElementsState, match: ElementsMatch): String? {
    if (state.isWatching || match.stageEnd != null) return null
    val wantsAgain = match.wantAgainIds.firstOrNull().takeUnless { state.wantsAgain }
    val wantsToGiveUp = match.giveUpIds.firstOrNull().takeUnless { state.wantsToGiveUp }
    return when {
        wantsAgain != null -> stringResource(Res.string.live_elements_wants_again, state.users[wantsAgain]?.name.text())
        wantsToGiveUp != null -> stringResource(if (state.isTeamIncomplete) Res.string.live_elements_wants_to_skip else Res.string.live_elements_wants_to_give_up, state.users[wantsToGiveUp]?.name.text())
        else -> null
    }
}

@Preview(widthDp = 891, heightDp = 411)
@Composable
private fun ElementsSidewaysPreview() = ElementsPreview(previewElementsState())

@Preview(widthDp = 411, heightDp = 891)
@Composable
private fun ElementsUprightPreview() = ElementsPreview(previewElementsState())

@Preview(widthDp = 891, heightDp = 411)
@Composable
private fun ElementsRacePreview() = ElementsPreview(previewElementsState(ElementsMode.RACE))

@Preview(widthDp = 411, heightDp = 891)
@Composable
private fun ElementsEndPreview() = ElementsPreview(previewElementsEndState())

@Composable
private fun ElementsPreview(state: ElementsState) {
    SchneaggchatTheme { ElementsScreen(state = state, hasKeyboard = false, serverNow = { PREVIEW_ELEMENTS_NOW }, onAction = {}, onBackClick = {}) }
}
