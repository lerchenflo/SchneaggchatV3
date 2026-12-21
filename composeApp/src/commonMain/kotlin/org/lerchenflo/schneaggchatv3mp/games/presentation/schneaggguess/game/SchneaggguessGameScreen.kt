package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.utilities.geo.formatDistance
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.close
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_title
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_guess
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_guess_map
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_next_round
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_retry
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round_result
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_show_result
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points

private val MINI_MAP_WIDTH = 180.dp
private val MINI_MAP_HEIGHT = 130.dp
private const val EXPANDED_MAP_HEIGHT_FRACTION = 0.6f

/** [regionId] null plays today's daily. */
@Composable
fun SchneaggguessGameRoot(
    regionId: String?,
    onBackClick: () -> Unit,
    viewModel: SchneaggguessGameViewModel = koinViewModel { parametersOf(regionId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SchneaggguessGameScreen(
        state = state,
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
    )
}

@Composable
fun SchneaggguessGameScreen(
    state: SchneaggguessGameState,
    onAction: (SchneaggguessGameAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val game = state.game
    val region = state.region
    val mapStyle = state.mapStyle

    Column(modifier = modifier.fillMaxSize()) {
        ActivityTitle(
            title = gameTitle(state),
            onBackClick = onBackClick,
            actions = {
                if (game != null) {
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
                state.isGameOver -> GameOverSummary(game = game)
                state.resultRound != null -> RoundResult(
                    game = game,
                    round = state.resultRound,
                    mapStyle = mapStyle,
                    onNextClick = { onAction(SchneaggguessGameAction.OnNextRoundClick) },
                )
                else -> RoundContent(state = state, region = region, mapStyle = mapStyle, onAction = onAction)
            }
        }
    }
}

@Composable
private fun gameTitle(state: SchneaggguessGameState): String {
    val game = state.game
    if (game == null || state.isGameOver) return stringResource(Res.string.games_schneaggguess_title)
    return stringResource(Res.string.schneaggguess_round, state.resultRound ?: game.currentRound, game.photos.size)
}

@Composable
private fun RoundContent(
    state: SchneaggguessGameState,
    region: SchneaggguessRegion,
    mapStyle: MapStyleSetting,
    onAction: (SchneaggguessGameAction) -> Unit,
) {
    val photo = state.currentPhoto ?: return
    Box(modifier = Modifier.fillMaxSize()) {
        SchneaggguessPhotoView(
            photo = photo,
            isLoaded = state.isPhotoLoaded,
            loadFailed = state.photoLoadFailed,
            loadAttempt = state.photoLoadAttempt,
            onLoaded = { onAction(SchneaggguessGameAction.OnPhotoLoaded) },
            onLoadFailed = { onAction(SchneaggguessGameAction.OnPhotoLoadFailed) },
            onRetryClick = { onAction(SchneaggguessGameAction.OnPhotoRetryClick) },
        )
        GuessPanel(
            state = state,
            region = region,
            mapStyle = mapStyle,
            onAction = onAction,
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }
}

/**
 * Small map in the corner so the photo stays visible; a tap makes it big enough to place the
 * guess precisely. The first tap only opens it, so it never places a guess by accident.
 */
@Composable
private fun GuessPanel(
    state: SchneaggguessGameState,
    region: SchneaggguessRegion,
    mapStyle: MapStyleSetting,
    onAction: (SchneaggguessGameAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isMapExpanded by rememberSaveable { mutableStateOf(false) }
    val mapSize = if (isMapExpanded) {
        Modifier.fillMaxWidth().fillMaxHeight(EXPANDED_MAP_HEIGHT_FRACTION)
    } else {
        Modifier.size(width = MINI_MAP_WIDTH, height = MINI_MAP_HEIGHT)
    }

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(12.dp),
    ) {
        Box(
            modifier = Modifier
                .animateContentSize()
                .then(mapSize)
                .clip(MaterialTheme.shapes.medium)
        ) {
            SchneaggguessGuessMap(
                mapStyle = mapStyle,
                region = region,
                pendingGuess = state.pendingGuess,
                onMapClick = { onAction(SchneaggguessGameAction.OnMapClick(it)) },
            )
            if (isMapExpanded) {
                FilledTonalIconButton(
                    onClick = { isMapExpanded = false },
                    modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                ) {
                    Icon(Icons.Default.CloseFullscreen, contentDescription = stringResource(Res.string.close))
                }
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            onClickLabel = stringResource(Res.string.schneaggguess_guess_map),
                            role = Role.Button,
                        ) { isMapExpanded = true }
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

@Composable
private fun RoundResult(
    game: SchneaggguessGame,
    round: Int,
    mapStyle: MapStyleSetting,
    onNextClick: () -> Unit,
) {
    val guess = game.guesses.firstOrNull { it.round == round } ?: return
    val photo = game.photos.getOrNull(round - 1) ?: return
    val distanceMeters = game.distanceMetersOf(round) ?: return

    Column(modifier = Modifier.fillMaxSize()) {
        SchneaggguessResultMap(
            mapStyle = mapStyle,
            guess = guess.position,
            actual = photo.position,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Text(
                text = stringResource(Res.string.schneaggguess_round_result, formatDistance(distanceMeters), guess.points),
                style = MaterialTheme.typography.titleMedium,
            )
            Button(onClick = onNextClick, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(
                        if (game.isFinished) Res.string.schneaggguess_show_result else Res.string.schneaggguess_next_round
                    )
                )
            }
        }
    }
}

// Placeholder until the end-of-game map (plan step 6)
@Composable
private fun GameOverSummary(game: SchneaggguessGame) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(Res.string.schneaggguess_total_points, game.totalPoints),
            style = MaterialTheme.typography.headlineMedium,
        )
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
