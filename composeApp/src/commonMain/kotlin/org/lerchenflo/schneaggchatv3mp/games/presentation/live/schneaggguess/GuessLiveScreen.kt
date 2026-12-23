package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggguess

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.LocalPlatformContext
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessRound
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveRoundCountdown
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveTimeCutAlarm
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.DesktopGuessMapState
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.DesktopGuessPanel
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.GuessPanel
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.SchneaggguessMapContent
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.SchneaggguessMapSlot
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.SchneaggguessPhotoLoader
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.SchneaggguessPhotoView
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.rememberSchneaggguessMap
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_title
import schneaggchatv3mp.composeapp.generated.resources.live_guess_eliminated
import schneaggchatv3mp.composeapp.generated.resources.live_guess_loading
import schneaggchatv3mp.composeapp.generated.resources.live_guess_multiplier
import schneaggchatv3mp.composeapp.generated.resources.live_guess_waiting
import schneaggchatv3mp.composeapp.generated.resources.live_round
import schneaggchatv3mp.composeapp.generated.resources.live_watching
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_guess
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_place_pin
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round

/** [onBackClick] asks before it leaves a running match. */
@Composable
fun GuessLiveRoot(onBackClick: () -> Unit, viewModel: GuessLiveViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalPlatformContext.current

    GuessLiveScreen(
        state = state,
        isDesktop = viewModel.isDesktop,
        map = rememberSchneaggguessMap(onMapClick = { viewModel.onAction(GuessLiveAction.OnMapClick(it)) }),
        loadPhoto = { photo -> viewModel.loadPhoto(context, photo) },
        serverNow = viewModel::serverNow,
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
    )
}

/** Photo and guess map, everyone's result after each round, and the winners at the end. */
@Composable
internal fun GuessLiveScreen(
    state: GuessLiveState,
    isDesktop: Boolean,
    map: SchneaggguessMapSlot,
    loadPhoto: SchneaggguessPhotoLoader,
    serverNow: () -> Long,
    onAction: (GuessLiveAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        ActivityTitle(isTitleScrollable = false, title = roundTitle(state), onBackClick = onBackClick)
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val round = state.match?.round
            when (state.step) {
                GuessLiveStep.LOADING -> LoadingPhotos()
                GuessLiveStep.GUESSING -> if (round != null) {
                    GuessingContent(state, round, isDesktop, map, loadPhoto, serverNow, onAction)
                }
                GuessLiveStep.ROUND_RESULT -> GuessLiveRoundResult(state, map, serverNow, onAction)
                GuessLiveStep.MATCH_END -> GuessLiveEnd(state, onAction)
            }
        }
    }
}

@Composable
private fun roundTitle(state: GuessLiveState): String {
    val round = state.match?.round?.takeIf { state.step == GuessLiveStep.GUESSING || state.step == GuessLiveStep.ROUND_RESULT }
        ?: return stringResource(Res.string.games_schneaggguess_title)
    val roundText = round.rounds?.let { stringResource(Res.string.schneaggguess_round, round.round, it) }
        ?: stringResource(Res.string.live_round, round.round)
    val placeText = state.region?.localizedName(currentAppLanguage())
    return listOfNotNull(roundText, placeText).joinToString(" · ")
}

@Composable
private fun LoadingPhotos() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize(),
    ) {
        CircularProgressIndicator()
        Text(text = stringResource(Res.string.live_guess_loading), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun GuessingContent(
    state: GuessLiveState,
    round: GuessRound,
    isDesktop: Boolean,
    map: SchneaggguessMapSlot,
    loadPhoto: SchneaggguessPhotoLoader,
    serverNow: () -> Long,
    onAction: (GuessLiveAction) -> Unit,
) {
    val desktopMapState = remember { DesktopGuessMapState() }
    var isMapPinned by rememberSaveable { mutableStateOf(false) }
    val mapContent = state.mapStyle?.let {
        SchneaggguessMapContent(
            mapStyle = it,
            region = state.region,
            pendingGuess = state.myGuess ?: state.pendingGuess,
            livePins = if (state.seesLivePins) state.livePins else emptyList(),
        )
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            GuessLiveStatusBar(state = state, round = round, serverNow = serverNow, modifier = Modifier.fillMaxWidth())
            PhotoAndLivePins(
                mapContent = mapContent.takeIf { state.seesLivePins },
                map = map,
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) {
                RoundPhoto(
                    state = state,
                    round = round,
                    loadPhoto = loadPhoto,
                    compassAlignment = if (isDesktop) Alignment.BottomStart else Alignment.TopEnd,
                    onAction = onAction,
                    onTouch = { isMapPinned = false },
                )
                if (mapContent != null && state.isPlaying) {
                    if (isDesktop) {
                        DesktopGuessPanel(
                            mapState = desktopMapState,
                            map = { map(mapContent, Modifier) },
                            guessButton = { GuessStepButton(state = state, onPlacePinClick = { desktopMapState.isKeptOpen = true }, onAction = onAction) },
                        )
                    } else {
                        GuessPanel(
                            mapContent = mapContent,
                            map = map,
                            isMapPinned = isMapPinned,
                            onMapPinnedChange = { isMapPinned = it },
                            modifier = Modifier.align(Alignment.BottomEnd),
                        )
                    }
                }
            }
            when {
                !state.isPlaying -> WatchingNote(isEliminated = state.isPlayer)
                !isDesktop -> GuessStepButton(
                    state = state,
                    onPlacePinClick = { isMapPinned = true },
                    onAction = onAction,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        LiveTimeCutAlarm(
            round = round.round,
            endsAt = round.endsAt,
            serverNow = serverNow,
            isAffected = state.isPlaying && state.myGuess == null,
        )
        RoundCountdown(state = state, round = round, serverNow = serverNow)
    }
}

/** Who watches sees the map with everyone's pins all the time, next to the [photo] or below it. */
@Composable
private fun PhotoAndLivePins(
    /** Null: only the photo. */
    mapContent: SchneaggguessMapContent?,
    map: SchneaggguessMapSlot,
    modifier: Modifier = Modifier,
    photo: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val isWide = maxWidth > maxHeight
        val photoShare = if (mapContent == null) 1f else 0.5f
        val photoModifier = if (isWide) Modifier.fillMaxHeight().fillMaxWidth(photoShare) else Modifier.fillMaxWidth().fillMaxHeight(photoShare)
        Box(modifier = photoModifier.align(Alignment.TopStart), content = photo)
        if (mapContent != null) {
            val mapModifier = if (isWide) Modifier.fillMaxHeight().fillMaxWidth(0.5f) else Modifier.fillMaxWidth().fillMaxHeight(0.5f)
            Box(modifier = mapModifier.align(Alignment.BottomEnd)) { map(mapContent, Modifier.fillMaxSize()) }
        }
    }
}

@Composable
private fun RoundPhoto(
    state: GuessLiveState,
    round: GuessRound,
    loadPhoto: SchneaggguessPhotoLoader,
    compassAlignment: Alignment,
    onAction: (GuessLiveAction) -> Unit,
    onTouch: () -> Unit,
) {
    SchneaggguessPhotoView(
        photo = remember(round.round, round.photo) { round.toPhoto() },
        isLoaded = state.isPhotoLoaded,
        loadFailed = state.photoLoadFailed,
        loadAttempt = state.photoLoadAttempt,
        loadPhoto = loadPhoto,
        onLoaded = { onAction(GuessLiveAction.OnPhotoLoaded) },
        onLoadFailed = { onAction(GuessLiveAction.OnPhotoLoadFailed) },
        onRetryClick = { onAction(GuessLiveAction.OnPhotoRetryClick) },
        compassAlignment = compassAlignment,
        // Seen before the photo's zoom and look-around take the touch, which still works as usual
        modifier = Modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                onTouch()
            }
        },
    )
}

/** Place a pin, confirm it, then wait: always the same button, so the next step is where the last one was. */
@Composable
private fun GuessStepButton(
    state: GuessLiveState,
    onPlacePinClick: () -> Unit,
    onAction: (GuessLiveAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasPin = state.pendingGuess != null
    NormalButton(
        text = stringResource(
            when {
                state.myGuess != null -> Res.string.live_guess_waiting
                hasPin -> Res.string.schneaggguess_guess
                else -> Res.string.schneaggguess_place_pin
            }
        ),
        onClick = {
            when {
                state.canGuess -> onAction(GuessLiveAction.OnGuessClick)
                state.myGuess == null -> onPlacePinClick()
            }
        },
        primary = state.canGuess,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun WatchingNote(isEliminated: Boolean) {
    Text(
        text = stringResource(if (isEliminated) Res.string.live_guess_eliminated else Res.string.live_watching),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(20.dp),
    )
}

/** Hides the photo until the round starts, so nobody sees it earlier than the others. */
@Composable
private fun RoundCountdown(state: GuessLiveState, round: GuessRound, serverNow: () -> Long) {
    LiveRoundCountdown(startsAt = round.startsAt, serverNow = serverNow) {
        if (state.isDuel && round.multiplier > 1.0) {
            Text(
                text = stringResource(Res.string.live_guess_multiplier, round.multiplier.toString()),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.medium)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Preview
@Composable
private fun GuessLiveLoadingPreview() {
    SchneaggchatTheme { GuessLiveScreen(GuessLiveState(), false, { _, _ -> }, { null }, { 0L }, {}, {}) }
}

@Preview
@Composable
private fun GuessLiveRoundPreview() {
    SchneaggchatTheme { GuessLiveScreen(previewGuessState(), false, { _, _ -> }, { null }, { 1000L }, {}, {}) }
}

@Preview
@Composable
private fun GuessLiveCountdownPreview() {
    SchneaggchatTheme { GuessLiveScreen(previewGuessState(isDuel = true), false, { _, _ -> }, { null }, { -2500L }, {}, {}) }
}
