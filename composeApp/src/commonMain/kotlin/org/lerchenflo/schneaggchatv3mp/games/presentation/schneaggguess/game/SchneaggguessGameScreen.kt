package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPhoto
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPlayedRound
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.isPerfectRound
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameHighscores
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoresState
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ConfettiBurst
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.geo.formatDistance
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.close
import schneaggchatv3mp.composeapp.generated.resources.game_over_final_time
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_title
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_guess
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_guess_map
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_next_round
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_perfect
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_retry
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_daily_ranking
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round_result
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
    val appVersion = koinInject<AppVersion>()

    SchneaggguessGameScreen(
        state = state,
        isDesktop = remember(appVersion) { appVersion.isDesktop() },
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
    )
}

/** [isDesktop]: guess map, result and status box look and work like GeoGuessr's (plan decisions 76-84). */
@Composable
fun SchneaggguessGameScreen(
    state: SchneaggguessGameState,
    isDesktop: Boolean,
    onAction: (SchneaggguessGameAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val game = state.game
    val region = state.region
    val mapStyle = state.mapStyle
    val desktopGuessMapState = remember { DesktopGuessMapState() }
    val map = rememberSchneaggguessMap(onMapClick = { onAction(SchneaggguessGameAction.OnMapClick(it)) })
    // Here, above the rounds, so it keeps loading while a result is shown
    PreloadPhotoEffect(photo = state.photoToPreload)
    val keyModifier = if (isDesktop) Modifier.playWithSpaceKey(state, onAction) else Modifier
    // On desktop the round and the points are in the status box while playing
    val hasStatusBox = isDesktop && game != null && region != null && !state.isStarting && !state.isGameOver

    Column(modifier = modifier.fillMaxSize().then(keyModifier)) {
        ActivityTitle(
            title = if (hasStatusBox) stringResource(Res.string.games_schneaggguess_title) else gameTitle(state),
            onBackClick = onBackClick,
            actions = {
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
                state.isGameOver -> GameOverSummary(
                    game = game,
                    mapStyle = mapStyle,
                    map = map,
                    dailyRanking = state.dailyRanking,
                    friendPins = state.friendPins.values.flatten(),
                    onRankingRetry = { onAction(SchneaggguessGameAction.OnDailyRankingRetryClick) },
                )
                isDesktop && state.resultRound != null -> game.playedRound(state.resultRound)?.let { playedRound ->
                    DesktopRoundResult(
                        playedRound = playedRound,
                        nextStepText = nextStepText(game),
                        onNextClick = { onAction(SchneaggguessGameAction.OnNextRoundClick) },
                        map = { mapModifier ->
                            map(
                                SchneaggguessMapContent(
                                    mapStyle = mapStyle,
                                    rounds = listOf(playedRound),
                                    friendPins = state.friendPins[state.resultRound].orEmpty(),
                                ),
                                mapModifier,
                            )
                        },
                    )
                }
                state.resultRound != null -> RoundResult(
                    game = game,
                    round = state.resultRound,
                    mapStyle = mapStyle,
                    map = map,
                    friendPins = state.friendPins[state.resultRound].orEmpty(),
                    onNextClick = { onAction(SchneaggguessGameAction.OnNextRoundClick) },
                )
                isDesktop -> DesktopRoundContent(
                    state = state,
                    mapContent = SchneaggguessMapContent(mapStyle, region, state.pendingGuess),
                    map = map,
                    guessMapState = desktopGuessMapState,
                    onAction = onAction,
                )
                else -> RoundContent(
                    state = state,
                    mapContent = SchneaggguessMapContent(mapStyle, region, state.pendingGuess),
                    map = map,
                    onAction = onAction,
                )
            }
            if (hasStatusBox) {
                DesktopStatusBox(
                    regionName = region.localizedName(currentAppLanguage()),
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
    return stringResource(Res.string.schneaggguess_round, state.resultRound ?: game.currentRound, game.photos.size)
}

@Composable
private fun DesktopRoundContent(
    state: SchneaggguessGameState,
    mapContent: SchneaggguessMapContent,
    map: SchneaggguessMapSlot,
    guessMapState: DesktopGuessMapState,
    onAction: (SchneaggguessGameAction) -> Unit,
) {
    val photo = state.currentPhoto ?: return
    Box(modifier = Modifier.fillMaxSize()) {
        RoundPhoto(
            photo = photo,
            state = state,
            onAction = onAction,
            // The status box is top right
            compassAlignment = Alignment.BottomStart,
        )
        DesktopGuessPanel(
            state = state,
            mapState = guessMapState,
            map = { map(mapContent, Modifier) },
            onAction = onAction,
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
    onAction: (SchneaggguessGameAction) -> Unit,
) {
    val photo = state.currentPhoto ?: return
    var isMapPinned by rememberSaveable { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize()) {
        RoundPhoto(
            photo = photo,
            state = state,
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
            state = state,
            mapContent = mapContent,
            map = map,
            isMapPinned = isMapPinned,
            onMapPinnedChange = { isMapPinned = it },
            onAction = onAction,
            modifier = Modifier.align(Alignment.BottomEnd),
        )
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
private fun GuessPanel(
    state: SchneaggguessGameState,
    mapContent: SchneaggguessMapContent,
    map: SchneaggguessMapSlot,
    isMapPinned: Boolean,
    onMapPinnedChange: (Boolean) -> Unit,
    onAction: (SchneaggguessGameAction) -> Unit,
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

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(12.dp).hoverable(hoverSource),
    ) {
        Box(
            modifier = Modifier
                .animateContentSize()
                .then(mapSize)
                .clip(MaterialTheme.shapes.medium)
        ) {
            map(mapContent, Modifier)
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
        Button(
            onClick = { onAction(SchneaggguessGameAction.OnGuessClick) },
            enabled = state.canGuess,
        ) {
            Text(stringResource(Res.string.schneaggguess_guess))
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
    mapStyle: MapStyleSetting,
    map: SchneaggguessMapSlot,
    friendPins: List<SchneaggguessFriendPin>,
    onNextClick: () -> Unit,
) {
    val playedRound = game.playedRound(round) ?: return
    val isPerfect = isPerfectRound(playedRound.guess.points)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            map(
                SchneaggguessMapContent(mapStyle, rounds = listOf(playedRound), friendPins = friendPins),
                Modifier.fillMaxWidth().weight(1f),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp),
            ) {
                if (isPerfect) {
                    Text(
                        text = stringResource(Res.string.schneaggguess_perfect),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = roundResultText(playedRound),
                    style = MaterialTheme.typography.titleMedium,
                )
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
private fun GameOverSummary(
    game: SchneaggguessGame,
    mapStyle: MapStyleSetting,
    map: SchneaggguessMapSlot,
    dailyRanking: HighscoresState?,
    friendPins: List<SchneaggguessFriendPin>,
    onRankingRetry: () -> Unit,
) {
    val playedRounds = game.playedRounds
    Column(modifier = Modifier.fillMaxSize()) {
        map(
            SchneaggguessMapContent(mapStyle, rounds = playedRounds, friendPins = friendPins),
            Modifier.fillMaxWidth().weight(1f),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            playedRounds.forEach { playedRound ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(Res.string.schneaggguess_round, playedRound.guess.round, game.photos.size),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = roundResultText(playedRound),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            HorizontalDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(Res.string.schneaggguess_total_points, game.totalPoints),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(Res.string.game_over_final_time, formatGameTime(game.totalTimeMillis)),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        dailyRanking?.let { ranking ->
            DailyRanking(ranking = ranking, onRetry = onRankingRetry, modifier = Modifier.weight(1f))
        }
    }
}

// Shares the height with the map: GameHighscores scrolls itself, so no scrolling around it
@Composable
private fun DailyRanking(ranking: HighscoresState, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        Text(
            text = stringResource(Res.string.schneaggguess_daily_ranking),
            style = MaterialTheme.typography.titleSmall,
        )
        GameHighscores(state = ranking, onRetry = onRetry)
    }
}

@Composable
private fun roundResultText(playedRound: SchneaggguessPlayedRound): String = stringResource(
    Res.string.schneaggguess_round_result,
    formatDistance(playedRound.distanceMeters),
    playedRound.guess.points,
)

@Composable
private fun StartError(error: UiText, onRetryClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize().padding(16.dp),
    ) {
        Text(text = error.asString(), color = MaterialTheme.colorScheme.error)
        TextButton(onClick = onRetryClick) {
            Text(stringResource(Res.string.schneaggguess_retry))
        }
    }
}

@Composable
private fun CenteredSpinner() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
