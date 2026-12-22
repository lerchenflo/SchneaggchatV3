package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameStartOverlay
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_credits
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_privacy_note
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_instructions
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_title
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_no_regions
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_region_list
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_retry
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_daily_challenge

@Composable
fun SchneaggguessSelectorRoot(
    onBackClick: () -> Unit,
    viewModel: SchneaggguessSelectorViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.onAction(SchneaggguessSelectorAction.OnScreenResumed)
        onPauseOrDispose { }
    }

    SchneaggguessSelectorScreen(
        state = state,
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
    )
}

@Composable
fun SchneaggguessSelectorScreen(
    state: SchneaggguessSelectorState,
    onAction: (SchneaggguessSelectorAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        ActivityTitle(
            title = stringResource(Res.string.games_schneaggguess_title),
            onBackClick = onBackClick,
            actions = {
                state.daily?.let { daily ->
                    DailyChallengeButton(
                        isOver = daily.isOver,
                        onClick = { onAction(SchneaggguessSelectorAction.OnDailyCardClick) },
                    )
                }
                if (state.regionsByLevel.isNotEmpty()) {
                    IconButton(onClick = { onAction(SchneaggguessSelectorAction.OnRegionListClick) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = stringResource(Res.string.schneaggguess_region_list),
                        )
                    }
                }
            },
        )

        Box(modifier = Modifier.weight(1f)) {
            SelectorContent(state = state, onAction = onAction)
            if (state.isExplanationShown) {
                GameStartOverlay(
                    title = stringResource(Res.string.games_schneaggguess_title),
                    explanation = schneaggguessExplanation(),
                    onStart = { onAction(SchneaggguessSelectorAction.OnExplanationDismiss) },
                )
            }
        }
    }

    if (state.isRegionListOpen) {
        SchneaggguessRegionListSheet(
            regionsByLevel = state.regionsByLevel,
            searchQuery = state.regionSearchQuery,
            onSearchQueryChange = { onAction(SchneaggguessSelectorAction.OnRegionSearchChange(it)) },
            onRegionClick = { onAction(SchneaggguessSelectorAction.OnListRegionClick(it)) },
            onDismiss = { onAction(SchneaggguessSelectorAction.OnRegionListDismiss) },
        )
    }

    state.selectedRegion?.let { region ->
        SchneaggguessRegionSheet(
            region = region,
            overview = state.regionOverviews[region.id],
            leaderboard = state.regionLeaderboard,
            onLeaderboardRetry = { onAction(SchneaggguessSelectorAction.OnLeaderboardRetryClick) },
            onPlayClick = { onAction(SchneaggguessSelectorAction.OnPlayClick(region.id)) },
            onDismiss = { onAction(SchneaggguessSelectorAction.OnRegionSheetDismiss) },
        )
    }

    val savedGameRegion = state.savedGameRegion
    if (state.regionToConfirm != null && savedGameRegion != null) {
        SchneaggguessNewGameDialog(
            savedRegion = savedGameRegion,
            onConfirm = { onAction(SchneaggguessSelectorAction.OnNewGameConfirm) },
            onDismiss = { onAction(SchneaggguessSelectorAction.OnNewGameDismiss) },
        )
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        content()
    }
}

@Composable
private fun LoadError(error: UiText, onRetryClick: () -> Unit) {
    CenteredBox {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = error.asString(), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetryClick) {
                Text(stringResource(Res.string.schneaggguess_retry))
            }
        }
    }
}

@Composable
private fun SelectorContent(
    state: SchneaggguessSelectorState,
    onAction: (SchneaggguessSelectorAction) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        val savedGame = state.savedGame
        val savedGameRegion = state.savedGameRegion
        if (savedGame != null && savedGameRegion != null) {
            SchneaggguessContinueCard(
                game = savedGame,
                region = savedGameRegion,
                onContinueClick = { onAction(SchneaggguessSelectorAction.OnContinueClick) },
            )
        }

        when {
            state.isLoading || state.mapStyle == null -> CenteredBox { CircularProgressIndicator() }
            state.loadError != null -> LoadError(
                error = state.loadError,
                onRetryClick = { onAction(SchneaggguessSelectorAction.OnRetryClick) },
            )
            state.regionsByLevel.isEmpty() -> CenteredBox {
                Text(stringResource(Res.string.schneaggguess_no_regions))
            }
            else -> SchneaggguessSelectorMap(
                mapStyle = state.mapStyle,
                regionsByLevel = state.regionsByLevel,
                conquestTiers = state.conquestTiers,
                kings = state.kings,
                selectedRegion = state.selectedRegion,
                cameraFit = state.cameraFit,
                onAction = onAction,
            )
        }
    }
}

/** How to play, the privacy note (photos come straight from Meta) and the data credits. */
@Composable
private fun schneaggguessExplanation(): String = listOf(
    stringResource(Res.string.schneaggguess_instructions),
    stringResource(Res.string.schneaggguess_privacy_note),
    stringResource(Res.string.schneaggguess_credits),
).joinToString(separator = "\n\n")

/** Today's daily (plan decision 74); the dot says it isn't played to the end yet. */
@Composable
private fun DailyChallengeButton(isOver: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        BadgedBox(badge = { if (!isOver) Badge() }) {
            Icon(
                imageVector = Icons.Default.Today,
                contentDescription = stringResource(Res.string.schneaggguess_daily_challenge),
            )
        }
    }
}
