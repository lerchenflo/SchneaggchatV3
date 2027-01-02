package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import coil3.compose.LocalPlatformContext
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_place_pin
import androidx.compose.ui.tooling.preview.Preview
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_play
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_daily_intro
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_daily_round
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_daily_challenge
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameTrack
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPhoto
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.isPerfectRound
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameMusicButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayGameMusic
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ConfettiBurst
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.close
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_title
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_guess
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_guess_map
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_next_round
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_retry
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_show_result
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points

private val MINI_MAP_WIDTH = 180.dp
private val MINI_MAP_HEIGHT = 130.dp
private const val EXPANDED_MAP_HEIGHT_FRACTION = 0.6f

/** A mouse that slips out of the panel for a moment doesn't make the map jump (plan decision 71). */
private val HOVER_CLOSE_DELAY = 500.milliseconds

/** [regionId] null plays today's daily. */
@Composable
fun SchneaggguessGameRoot(
    regionId: String?,
    onBackClick: () -> Unit,
    viewModel: SchneaggguessGameViewModel = koinViewModel { parametersOf(regionId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlayGameMusic(GameTrack.COSY)
    val context = LocalPlatformContext.current

    SchneaggguessGameScreen(
        state = state,
        isDesktop = viewModel.isDesktop,
        loadPhoto = { url -> viewModel.loadPhoto(context, url) },
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
    )
}

/** [isDesktop]: guess map, result and status box look and work like GeoGuessr's (plan decisions 76-84). */
@Composable
fun SchneaggguessGameScreen(
    state: SchneaggguessGameState,
    isDesktop: Boolean,
    loadPhoto: SchneaggguessPhotoLoader,
    onAction: (SchneaggguessGameAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val game = state.game
    val region = state.region
    val mapStyle = state.mapStyle
    val desktopGuessMapState = remember { DesktopGuessMapState() }
    val map = rememberSchneaggguessMap(onMapClick = { onAction(SchneaggguessGameAction.OnMapClick(it)) })
    val resultMap: SchneaggguessResultMapSlot = { rounds, mapModifier ->
        if (mapStyle != null) {
            SchneaggguessResultMap(
                state = state,
                mapStyle = mapStyle,
                rounds = rounds,
                map = map,
                onPinFilterChange = { onAction(SchneaggguessGameAction.OnPinFilterChange(it)) },
                modifier = mapModifier,
            )
        }
    }
    // Here, above the rounds, so it keeps loading while a result is shown
    PreloadPhotoEffect(photo = state.photoToPreload, loadPhoto = loadPhoto)
    val keyModifier = if (isDesktop) Modifier.playWithSpaceKey(state, onAction) else Modifier
    // On desktop the round and the points are in the status box while playing
    val hasStatusBox = isDesktop && game != null && region != null && !state.isStarting && !state.isGameOver

    if (state.isDailyIntroShown) {
        DailyIntroDialog(onStartClick = { onAction(SchneaggguessGameAction.OnDailyIntroDismiss) })
    }

    Column(modifier = modifier.fillMaxSize().then(keyModifier)) {
        ActivityTitle(
            title = if (hasStatusBox) stringResource(Res.string.games_schneaggguess_title) else gameTitle(state),
            onBackClick = onBackClick,
            actions = {
                GameMusicButton()
                if (game != null && !hasStatusBox) {
                    Text(
                        text = stringResource(Res.string.schneaggguess_total_points, game.totalPoints),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                }
            },
        )

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                state.startError != null -> StartError(
                    error = state.startError,
                    onRetryClick = { onAction(SchneaggguessGameAction.OnStartRetryClick) },
                )
                state.isStarting || game == null || region == null || mapStyle == null -> CenteredSpinner()
                state.isGameOver -> SchneaggguessGameOver(
                    game = game,
                    map = resultMap,
                    dailyRanking = state.dailyRanking,
                    regionStanding = state.regionStanding,
                    onRankingRetry = { onAction(SchneaggguessGameAction.OnDailyRankingRetryClick) },
                    onRestartClick = { onAction(SchneaggguessGameAction.OnRestartClick) },
                    onBackToMapClick = onBackClick,
                )
                isDesktop && state.resultRound != null -> game.playedRound(state.resultRound)?.let { playedRound ->
                    DesktopRoundResult(
                        playedRound = playedRound,
                        nextStepText = nextStepText(game),
                        onNextClick = { onAction(SchneaggguessGameAction.OnNextRoundClick) },
                        map = { mapModifier -> resultMap(listOf(playedRound), mapModifier) },
                    )
                }
                state.resultRound != null -> RoundResult(
                    game = game,
                    round = state.resultRound,
                    map = resultMap,
                    onNextClick = { onAction(SchneaggguessGameAction.OnNextRoundClick) },
                )
                isDesktop -> DesktopRoundContent(
                    state = state,
                    mapContent = SchneaggguessMapContent(mapStyle, region, state.pendingGuess),
                    map = map,
                    guessMapState = desktopGuessMapState,
                    loadPhoto = loadPhoto,
                    onAction = onAction,
                )
                else -> RoundContent(
                    state = state,
                    mapContent = SchneaggguessMapContent(mapStyle, region, state.pendingGuess),
                    map = map,
                    loadPhoto = loadPhoto,
                    onAction = onAction,
                )
            }
            if (hasStatusBox) {
                DesktopStatusBox(
                    regionName = if (game.isDaily) {
                        stringResource(Res.string.schneaggguess_daily_challenge)
                    } else {
                        region.localizedName(currentAppLanguage())
                    },
                    round = state.resultRound ?: game.currentRound,
                    roundCount = game.photos.size,
                    totalPoints = game.totalPoints,
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun nextStepText(game: SchneaggguessGame): String = stringResource(
    if (game.isFinished) Res.string.schneaggguess_show_result else Res.string.schneaggguess_next_round
)

@Composable
private fun gameTitle(state: SchneaggguessGameState): String {
    val game = state.game
    if (game == null || state.isGameOver) return stringResource(Res.string.games_schneaggguess_title)
    return stringResource(
        if (game.isDaily) Res.string.schneaggguess_daily_round else Res.string.schneaggguess_round,
        state.resultRound ?: game.currentRound,
        game.photos.size,
    )
}

/** Before the first round, so nobody plays the one attempt of the day without knowing it. */
@Composable
private fun DailyIntroDialog(onStartClick: () -> Unit) {
    AlertDialog(
        onDismissRequest = onStartClick,
        icon = { Icon(Icons.Default.Today, contentDescription = null) },
        title = { Text(stringResource(Res.string.schneaggguess_daily_challenge)) },
        text = { Text(stringResource(Res.string.schneaggguess_daily_intro)) },
        confirmButton = {
            NormalButton(
                text = stringResource(Res.string.schneaggguess_play),
                onClick = onStartClick,
            )
        },
    )
}

@Preview
@Composable
private fun DailyIntroDialogPreview() {
    SchneaggchatTheme {
        DailyIntroDialog(onStartClick = {})
    }
}

@Composable
private fun DesktopRoundContent(
    state: SchneaggguessGameState,
    mapContent: SchneaggguessMapContent,
    map: SchneaggguessMapSlot,
    guessMapState: DesktopGuessMapState,
    loadPhoto: SchneaggguessPhotoLoader,
    onAction: (SchneaggguessGameAction) -> Unit,
) {
    val photo = state.currentPhoto ?: return
    Box(modifier = Modifier.fillMaxSize()) {
        RoundPhoto(
            photo = photo,
            state = state,
            loadPhoto = loadPhoto,
            onAction = onAction,
            // The status box is top right
            compassAlignment = Alignment.BottomStart,
        )
        DesktopGuessPanel(
            mapState = guessMapState,
            map = { map(mapContent, Modifier) },
            guessButton = { DesktopGuessButton(state = state, onGuessClick = { onAction(SchneaggguessGameAction.OnGuessClick) }) },
        )
        if (!state.isPhotoLoaded && !state.photoLoadFailed) PhotoLoadingCover()
    }
}

/**
 * Hides the round until its photo is there, and keeps clicks away from the map: that still shows
 * the last result or the whole world before it moves to the region, whose tiny outline then looks
 * like a marked answer (user, 2026-12-22).
 */
@Composable
private fun PhotoLoadingCover() {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        CenteredSpinner()
    }
}

@Composable
private fun RoundPhoto(
    photo: SchneaggguessPhoto,
    state: SchneaggguessGameState,
    loadPhoto: SchneaggguessPhotoLoader,
    onAction: (SchneaggguessGameAction) -> Unit,
    modifier: Modifier = Modifier,
    compassAlignment: Alignment = Alignment.TopEnd,
) {
    SchneaggguessPhotoView(
        modifier = modifier,
        compassAlignment = compassAlignment,
        photo = photo,
        isLoaded = state.isPhotoLoaded,
        loadFailed = state.photoLoadFailed,
        loadAttempt = state.photoLoadAttempt,
        loadPhoto = loadPhoto,
        onLoaded = { onAction(SchneaggguessGameAction.OnPhotoLoaded) },
        onLoadFailed = { onAction(SchneaggguessGameAction.OnPhotoLoadFailed) },
        onRetryClick = { onAction(SchneaggguessGameAction.OnPhotoRetryClick) },
    )
}

@Composable
private fun RoundContent(
    state: SchneaggguessGameState,
    mapContent: SchneaggguessMapContent,
    map: SchneaggguessMapSlot,
    loadPhoto: SchneaggguessPhotoLoader,
    onAction: (SchneaggguessGameAction) -> Unit,
) {
    val photo = state.currentPhoto ?: return
    var isMapPinned by rememberSaveable { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                RoundPhoto(
                    photo = photo,
                    state = state,
                    loadPhoto = loadPhoto,
                    onAction = onAction,
                    // Seen before the photo's zoom and look-around take the touch, which still works as usual
                    modifier = Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            isMapPinned = false
                        }
                    },
                )
                GuessPanel(
                    mapContent = mapContent,
                    map = map,
                    isMapPinned = isMapPinned,
                    onMapPinnedChange = { isMapPinned = it },
                    modifier = Modifier.align(Alignment.BottomEnd),
                )
            }
            // Same size and place as the button of the round result
            val hasGuess = state.pendingGuess != null
            NormalButton(
                text = stringResource(if (hasGuess) Res.string.schneaggguess_guess else Res.string.schneaggguess_place_pin),
                onClick = { if (hasGuess) onAction(SchneaggguessGameAction.OnGuessClick) else isMapPinned = true },
                disabled = hasGuess && !state.canGuess,
                // Without a guess it only says what to do and opens the map
                primary = hasGuess,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
        }
        if (!state.isPhotoLoaded && !state.photoLoadFailed) PhotoLoadingCover()
    }
}

/**
 * Small map in the corner so the photo stays visible; a tap makes it big enough to place the
 * guess precisely ([isMapPinned], a touch on the photo closes it again). The first tap only opens
 * it, so it never places a guess by accident. A mouse over the panel opens it too, until the mouse
 * leaves (plan decisions 21, 71).
 */
@Composable
internal fun GuessPanel(
    mapContent: SchneaggguessMapContent,
    map: SchneaggguessMapSlot,
    isMapPinned: Boolean,
    onMapPinnedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hoverSource = remember { MutableInteractionSource() }
    val isHoverOpen = rememberHoverOpen(hoverSource)
    val isMapExpanded = isMapPinned || isHoverOpen
    val mapSize = if (isMapExpanded) {
        Modifier.fillMaxWidth().fillMaxHeight(EXPANDED_MAP_HEIGHT_FRACTION)
    } else {
        Modifier.size(width = MINI_MAP_WIDTH, height = MINI_MAP_HEIGHT)
    }

    Box(
        modifier = modifier
            .padding(12.dp)
            .hoverable(hoverSource)
            .animateContentSize()
            .then(mapSize)
            .clip(MaterialTheme.shapes.medium)
    ) {
        map(mapContent.copy(isMini = !isMapExpanded), Modifier)
        if (isMapPinned) {
            FilledTonalIconButton(
                onClick = { onMapPinnedChange(false) },
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
            ) {
                Icon(Icons.Default.CloseFullscreen, contentDescription = stringResource(Res.string.close))
            }
        } else if (!isMapExpanded) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(
                        onClickLabel = stringResource(Res.string.schneaggguess_guess_map),
                        role = Role.Button,
                    ) { onMapPinnedChange(true) }
            )
        }
    }
}

/** True while the mouse is over [hoverSource]'s element, and [HOVER_CLOSE_DELAY] after it left. */
@Composable
internal fun rememberHoverOpen(hoverSource: MutableInteractionSource): Boolean {
    val isHovered by hoverSource.collectIsHoveredAsState()
    var isOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isHovered) {
        if (!isHovered) delay(HOVER_CLOSE_DELAY)
        isOpen = isHovered
    }
    return isOpen
}

@Composable
private fun RoundResult(
    game: SchneaggguessGame,
    round: Int,
    map: SchneaggguessResultMapSlot,
    onNextClick: () -> Unit,
) {
    val playedRound = game.playedRound(round) ?: return
    val isPerfect = isPerfectRound(playedRound.guess.points)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            map(listOf(playedRound), Modifier.fillMaxWidth().weight(1f))
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                PointsBar(points = playedRound.guess.points, modifier = Modifier.fillMaxWidth())
                DistanceText(playedRound = playedRound, isPerfect = isPerfect)
                NormalButton(
                    text = nextStepText(game),
                    onClick = onNextClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (isPerfect) ConfettiBurst(key = round)
    }
}

@Composable
private fun StartError(error: UiText, onRetryClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize().padding(16.dp),
    ) {
        Text(text = error.asString(), color = MaterialTheme.colorScheme.error)
        NormalButton(
            text = stringResource(Res.string.schneaggguess_retry),
            onClick = onRetryClick,
            primary = false,
        )
    }
}

@Composable
private fun CenteredSpinner() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
