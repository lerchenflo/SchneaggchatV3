package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameTrack
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameMusicButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameStartOverlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayGameMusic
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.CountSegmentedSwitch
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.close
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_title
import schneaggchatv3mp.composeapp.generated.resources.route_tab_list
import schneaggchatv3mp.composeapp.generated.resources.route_tab_map
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_colors_note
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_credits
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_instructions
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_more_info
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_no_regions
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_privacy_note
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_region_hint
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_retry

private val DAILY_PANEL_MIN_SCREEN_WIDTH = 840.dp

/** Below that, as on a phone held sideways, the panel's own play button would be cut off. */
private val DAILY_PANEL_MIN_MAP_HEIGHT = 360.dp

private val DAILY_CORNER_MAX_WIDTH = 240.dp
private val DAILY_CORNER_MIN_HEIGHT = 220.dp

/** Keeps the daily panel off the map's zoom slider and its copyright line. */
private val ZOOM_SLIDER_SPACE = 48.dp
private val CONTINUE_CARD_MAX_WIDTH = 480.dp
private val ATTRIBUTION_SPACE = 32.dp

@Composable
fun SchneaggguessSelectorRoot(
    onBackClick: () -> Unit,
    viewModel: SchneaggguessSelectorViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlayGameMusic(GameTrack.COSY)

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
            actions = { GameMusicButton() },
        )

        Box(modifier = Modifier.weight(1f)) {
            SelectorContent(state = state, onAction = onAction)
            if (state.isExplanationShown) {
                GameStartOverlay(
                    title = stringResource(Res.string.games_schneaggguess_title),
                    explanation = stringResource(Res.string.schneaggguess_instructions),
                    onStart = { onAction(SchneaggguessSelectorAction.OnExplanationDismiss) },
                    footer = { MoreInfoButton() },
                )
            }
        }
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

    if (state.isDailyRankingOpen && state.daily != null) {
        SchneaggguessDailyRankingSheet(
            daily = state.daily,
            ranking = state.dailyRanking,
            onOpenDailyClick = { onAction(SchneaggguessSelectorAction.OnOpenDailyClick) },
            onRankingRetry = { onAction(SchneaggguessSelectorAction.OnDailyRankingRetryClick) },
            onDismiss = { onAction(SchneaggguessSelectorAction.OnDailyRankingDismiss) },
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
            NormalButton(
                text = stringResource(Res.string.schneaggguess_retry),
                onClick = onRetryClick,
                primary = false,
            )
        }
    }
}

@Composable
private fun SelectorContent(
    state: SchneaggguessSelectorState,
    onAction: (SchneaggguessSelectorAction) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        when {
            state.isLoading || state.mapStyle == null -> CenteredBox { CircularProgressIndicator() }
            state.loadError != null -> LoadError(
                error = state.loadError,
                onRetryClick = { onAction(SchneaggguessSelectorAction.OnRetryClick) },
            )
            state.regionsByLevel.isEmpty() -> CenteredBox {
                Text(stringResource(Res.string.schneaggguess_no_regions))
            }
            else -> Regions(state = state, mapStyle = state.mapStyle, onAction = onAction)
        }
    }
}

/** The same regions on the map or as a list. The map stays below the list, so it is where it was when the user comes back. */
@Composable
private fun Regions(
    state: SchneaggguessSelectorState,
    mapStyle: MapStyleSetting,
    onAction: (SchneaggguessSelectorAction) -> Unit,
) {
    val regions = remember(state.regionsByLevel) { state.regionsByLevel.values.flatten() }
    var expandedIds by rememberExpandedRegionIds(regions)
    Column {
        CountSegmentedSwitch(
            options = SchneaggguessSelectorView.entries,
            selected = state.view,
            label = { stringResource(it.label) },
            count = { null },
            onSelect = { onAction(SchneaggguessSelectorAction.OnViewChange(it)) },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
            RegionMap(state = state, mapStyle = mapStyle, onAction = onAction)
            if (state.view == SchneaggguessSelectorView.LIST) {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    SchneaggguessRegionList(
                        regions = regions,
                        overviews = state.regionOverviews,
                        expandedIds = expandedIds,
                        onExpandedIdsChange = { expandedIds = it },
                        searchQuery = state.regionSearchQuery,
                        onSearchQueryChange = { onAction(SchneaggguessSelectorAction.OnRegionSearchChange(it)) },
                        onRegionClick = { onAction(SchneaggguessSelectorAction.OnListRegionClick(it)) },
                    )
                }
            }
        }
    }
}

private val SchneaggguessSelectorView.label: StringResource
    get() = when (this) {
        SchneaggguessSelectorView.MAP -> Res.string.route_tab_map
        SchneaggguessSelectorView.LIST -> Res.string.route_tab_list
    }

/** The map with the hint what to do and today's daily: a panel beside the regions, or small in the corner where that has no room. */
@Composable
private fun RegionMap(
    state: SchneaggguessSelectorState,
    mapStyle: MapStyleSetting,
    onAction: (SchneaggguessSelectorAction) -> Unit,
) {
    val openDaily = { onAction(SchneaggguessSelectorAction.OnOpenDailyClick) }
    val retryRanking = { onAction(SchneaggguessSelectorAction.OnDailyRankingRetryClick) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val hasRoomForPanel = maxWidth >= DAILY_PANEL_MIN_SCREEN_WIDTH && maxHeight >= DAILY_PANEL_MIN_MAP_HEIGHT
        // About a sixth of a phone screen
        val cornerWidth = (maxWidth / 2).coerceAtMost(DAILY_CORNER_MAX_WIDTH)
        val cornerMaxHeight = (maxHeight / 3).coerceAtLeast(DAILY_CORNER_MIN_HEIGHT)
        SchneaggguessSelectorMap(
            mapStyle = mapStyle,
            regionsByLevel = state.regionsByLevel,
            conquestTiers = state.conquestTiers,
            kings = state.kings,
            selectedRegion = state.selectedRegion,
            cameraFit = state.cameraFit,
            onAction = onAction,
        ) {
            if (state.daily != null && !hasRoomForPanel) {
                SchneaggguessDailyCorner(
                    daily = state.daily,
                    ranking = state.dailyRanking,
                    onClick = { onAction(SchneaggguessSelectorAction.OnDailyCornerClick) },
                    onOpenDailyClick = openDaily,
                    onRankingRetry = retryRanking,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .width(cornerWidth)
                        .heightIn(max = cornerMaxHeight),
                )
            }
            Row(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Box(
                    contentAlignment = if (hasRoomForPanel) Alignment.TopCenter else Alignment.BottomCenter,
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(bottom = ATTRIBUTION_SPACE),
                ) {
                    ContinueCardAndHint(state = state, onAction = onAction)
                }
                if (state.daily != null && hasRoomForPanel) {
                    SchneaggguessDailyPanel(
                        daily = state.daily,
                        ranking = state.dailyRanking,
                        onOpenDailyClick = openDaily,
                        onRankingRetry = retryRanking,
                        modifier = Modifier.padding(end = ZOOM_SLIDER_SPACE, bottom = ATTRIBUTION_SPACE),
                    )
                }
            }
        }
    }
}

/** The unfinished game right above the hint; once the hint is gone the card slides into its place. */
@Composable
private fun ContinueCardAndHint(state: SchneaggguessSelectorState, onAction: (SchneaggguessSelectorAction) -> Unit) {
    val savedGame = state.savedGame
    val savedGameRegion = state.savedGameRegion
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.widthIn(max = CONTINUE_CARD_MAX_WIDTH),
    ) {
        if (savedGame != null && savedGameRegion != null) {
            SchneaggguessContinueCard(
                game = savedGame,
                region = savedGameRegion,
                onContinueClick = { onAction(SchneaggguessSelectorAction.OnContinueClick) },
            )
        }
        AnimatedVisibility(
            visible = state.isMapHintShown,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Box(modifier = Modifier.padding(top = 8.dp)) {
                RegionMapHint(onClick = { onAction(SchneaggguessSelectorAction.OnMapClick) })
            }
        }
    }
}

@Composable
private fun RegionMapHint(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 6.dp,
    ) {
        Text(
            text = stringResource(Res.string.schneaggguess_region_hint),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/** Opens what is too long for the start screen: the region colours, privacy and the sources. */
@Composable
private fun MoreInfoButton() {
    var isInfoShown by remember { mutableStateOf(false) }
    NormalButton(
        text = stringResource(Res.string.schneaggguess_more_info),
        onClick = { isInfoShown = true },
        primary = false,
        leadingIcon = {
            Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
        },
        modifier = Modifier.padding(top = 16.dp),
    )
    if (isInfoShown) {
        AlertDialog(
            onDismissRequest = { isInfoShown = false },
            title = { Text(stringResource(Res.string.schneaggguess_more_info)) },
            text = { Text(text = moreInfoText(), modifier = Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                NormalButton(
                    text = stringResource(Res.string.close),
                    onClick = { isInfoShown = false },
                    primary = false,
                )
            },
        )
    }
}

/** The region colours, the privacy note (photos come straight from Meta) and the data credits. */
@Composable
private fun moreInfoText(): String = listOf(
    stringResource(Res.string.schneaggguess_colors_note),
    stringResource(Res.string.schneaggguess_privacy_note),
    stringResource(Res.string.schneaggguess_credits),
).joinToString(separator = "\n\n")

@Preview
@Composable
private fun SchneaggguessSelectorScreenPreview() {
    SchneaggchatTheme {
        SchneaggguessSelectorScreen(state = SchneaggguessSelectorState(), onAction = {}, onBackClick = {})
    }
}
