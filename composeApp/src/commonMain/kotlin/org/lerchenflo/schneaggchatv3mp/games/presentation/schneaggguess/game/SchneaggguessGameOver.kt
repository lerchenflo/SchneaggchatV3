package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_your_best
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_new_record
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_place_today
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ConfettiBurst
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPlayedRound
import org.lerchenflo.schneaggchatv3mp.games.presentation.formatGameTime
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameHighscores
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoresState
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.utilities.geo.formatDistance
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.game_over_final_time
import schneaggchatv3mp.composeapp.generated.resources.game_restart
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_back_to_map
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_daily_ranking
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points

/** From this width on the details are beside the map, which would only be a strip above them (user, 2026-12-22). */
private val SIDE_BY_SIDE_MIN_WIDTH = 840.dp
private val DETAILS_PANEL_WIDTH = 400.dp
private val DETAILS_MAX_WIDTH = 560.dp

/** Of the window's height for the open sheet, so a part of the map stays visible. */
private const val SHEET_MAX_HEIGHT_FRACTION = 0.7f

/**
 * The end of a game: the rounds on the map (a tap in the list shows only that one), their list, today's ranking for the daily, and the ways
 * on. Only a region game can be restarted, the daily is played once per day (plan decisions 13, 90).
 */
@Composable
fun SchneaggguessGameOver(
    game: SchneaggguessGame,
    map: SchneaggguessResultMapSlot,
    dailyRanking: HighscoresState?,
    regionStanding: SchneaggguessStanding?,
    onRankingRetry: () -> Unit,
    onRestartClick: () -> Unit,
    onBackToMapClick: () -> Unit,
) {
    var selectedRound by rememberSaveable { mutableStateOf<Int?>(null) }
    val roundsOnMap = game.playedRounds.filter { selectedRound == null || it.guess.round == selectedRound }
    val total: @Composable () -> Unit = {
        StandingText(game = game, dailyRanking = dailyRanking, regionStanding = regionStanding)
        SelectableRow(isSelected = selectedRound == null, onClick = { selectedRound = null }) { TotalRow(game = game) }
    }
    val buttons: @Composable () -> Unit = {
        GameOverButtons(
            onRestartClick = onRestartClick.takeUnless { game.isDaily },
            onBackToMapClick = onBackToMapClick,
        )
    }
    val roundsAndRanking: @Composable (onRoundSelected: () -> Unit, modifier: Modifier) -> Unit = { onRoundSelected, modifier ->
        RoundsAndRanking(
            game = game,
            selectedRound = selectedRound,
            onRoundSelect = {
                selectedRound = it
                onRoundSelected()
            },
            dailyRanking = dailyRanking,
            onRankingRetry = onRankingRetry,
            modifier = modifier,
        )
    }

    MapWithDetails(
        map = { modifier -> map(roundsOnMap, modifier) },
        header = total,
        buttons = buttons,
        details = roundsAndRanking,
    )
    if (regionStanding?.isNewRecord == true) ConfettiBurst(key = regionStanding)
}

/**
 * The [map] with the [details] beside it on a wide window, else in a sheet over its lower edge. They
 * get a function that closes the sheet again, to show the map.
 */
@Composable
internal fun MapWithDetails(
    map: @Composable (Modifier) -> Unit,
    header: @Composable () -> Unit,
    buttons: @Composable () -> Unit,
    details: @Composable (closeSheet: () -> Unit, modifier: Modifier) -> Unit,
) {
    // The window's width and no BoxWithConstraints: the running map can't move into one, it would start again
    val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    if (windowWidth >= SIDE_BY_SIDE_MIN_WIDTH) {
        Row(modifier = Modifier.fillMaxSize()) {
            map(Modifier.weight(1f).fillMaxHeight())
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.width(DETAILS_PANEL_WIDTH).fillMaxHeight().padding(16.dp),
            ) {
                header()
                details({}, Modifier.weight(1f, fill = false))
                buttons()
            }
        }
    } else {
        GameOverSheet(
            map = map,
            header = {
                header()
                buttons()
            },
            details = details,
        )
    }
}

/** The place this game brought: today's for the daily, the region's all-time one with a new record, else the best so far. */
@Composable
private fun StandingText(
    game: SchneaggguessGame,
    dailyRanking: HighscoresState?,
    regionStanding: SchneaggguessStanding?,
) {
    val ownUserId = SessionCache.requireLoggedIn()?.userId
    val placeToday = dailyRanking?.entries?.find { it.userId == ownUserId }?.rank
    val text = when {
        game.isDaily -> placeToday?.let { stringResource(Res.string.schneaggguess_place_today, it) }
        regionStanding == null -> null
        regionStanding.isNewRecord -> stringResource(Res.string.schneaggguess_new_record, regionStanding.rank)
        else -> stringResource(Res.string.schneaggguess_your_best, regionStanding.bestScore.toString())
    } ?: return
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * The [map] with a sheet over its lower edge: closed it shows only the [header], pulled up also the
 * [details], which scroll. They get a function that closes the sheet again, to show the map.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameOverSheet(
    map: @Composable (Modifier) -> Unit,
    header: @Composable () -> Unit,
    details: @Composable (closeSheet: () -> Unit, modifier: Modifier) -> Unit,
) {
    val scaffoldState = rememberBottomSheetScaffoldState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val maxHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() } * SHEET_MAX_HEIGHT_FRACTION
    // Measured, because big system fonts make the header higher
    var handleHeight by remember { mutableIntStateOf(0) }
    var headerHeight by remember { mutableIntStateOf(0) }

    BottomSheetScaffold(
        // The closed sheet is only moved down, it would show behind the system's home bar
        modifier = Modifier.clipToBounds(),
        scaffoldState = scaffoldState,
        sheetPeekHeight = with(density) { (handleHeight + headerHeight).toDp() },
        sheetMaxWidth = DETAILS_MAX_WIDTH,
        sheetDragHandle = {
            Box(modifier = Modifier.onSizeChanged { handleHeight = it.height }) { BottomSheetDefaults.DragHandle() }
        },
        sheetContent = {
            Column(modifier = Modifier.heightIn(max = maxHeight)) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .onSizeChanged { headerHeight = it.height }
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                ) {
                    header()
                }
                details(
                    { scope.launch { scaffoldState.bottomSheetState.partialExpand() } },
                    Modifier.weight(1f, fill = false).padding(horizontal = 16.dp),
                )
            }
        },
    ) { padding ->
        map(Modifier.fillMaxSize().padding(padding))
    }
}

/** One scrolling list: the rounds and, in the daily, today's ranking. */
@Composable
private fun RoundsAndRanking(
    game: SchneaggguessGame,
    selectedRound: Int?,
    onRoundSelect: (Int) -> Unit,
    dailyRanking: HighscoresState?,
    onRankingRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
    ) {
        RoundsSummary(game = game, selectedRound = selectedRound, onRoundSelect = onRoundSelect)
        dailyRanking?.let { ranking -> DailyRanking(ranking = ranking, onRetry = onRankingRetry) }
    }
}

/** Without [onRestartClick] there is only the way back. */
@Composable
private fun GameOverButtons(
    onRestartClick: (() -> Unit)?,
    onBackToMapClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier) {
        NormalButton(
            text = stringResource(Res.string.schneaggguess_back_to_map),
            onClick = onBackToMapClick,
            primary = onRestartClick == null,
            modifier = Modifier.weight(1f),
        )
        onRestartClick?.let { onClick ->
            NormalButton(
                text = stringResource(Res.string.game_restart),
                onClick = onClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DailyRanking(ranking: HighscoresState, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        Text(
            text = stringResource(Res.string.schneaggguess_daily_ranking),
            style = MaterialTheme.typography.titleSmall,
        )
        GameHighscores(state = ranking, onRetry = onRetry, isScrollable = false)
    }
}

/** Every played round with its distance and points in the same columns. */
@Composable
private fun RoundsSummary(
    game: SchneaggguessGame,
    selectedRound: Int?,
    onRoundSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.selectableGroup()) {
        game.playedRounds.forEach { playedRound ->
            val round = playedRound.guess.round
            SelectableRow(isSelected = round == selectedRound, onClick = { onRoundSelect(round) }) {
                RoundRow(playedRound = playedRound, roundCount = game.photos.size)
            }
        }
    }
}

/** A line of the list that picks what the map shows: one round, or all of them with the total. */
@Composable
private fun SelectableRow(isSelected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        selected = isSelected,
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        // No fill, that looked like a button (user, 2026-12-22)
        border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) { content() }
    }
}

@Composable
private fun RoundRow(playedRound: SchneaggguessPlayedRound, roundCount: Int) {
    val textStyle = MaterialTheme.typography.bodyLarge
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.schneaggguess_round, playedRound.guess.round, roundCount),
            style = textStyle,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = formatDistance(playedRound.distanceMeters),
            style = textStyle,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(Res.string.schneaggguess_total_points, playedRound.guess.points),
            style = textStyle,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

/** The total ends where the points of the rounds end. */
@Composable
private fun TotalRow(game: SchneaggguessGame) {
    val textStyle = MaterialTheme.typography.titleMedium
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.game_over_final_time, formatGameTime(game.totalTimeMillis)),
            style = textStyle,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(Res.string.schneaggguess_total_points, game.totalPoints),
            style = textStyle,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}
