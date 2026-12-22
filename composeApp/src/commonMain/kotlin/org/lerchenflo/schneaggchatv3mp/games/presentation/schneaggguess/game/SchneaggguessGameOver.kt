package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.compose.material3.Surface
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
import androidx.compose.material3.HorizontalDivider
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

/** Share of the height for the map above the daily's details, whose ranking scrolls. */
private const val STACKED_MAP_FRACTION = 0.4f

/**
 * The end of a game: the rounds on the map (a tap in the list shows only that one), their list, today's ranking for the daily, and the ways
 * on. Only a region game can be restarted, the daily is played once per day (plan decisions 13, 90).
 */
@Composable
fun SchneaggguessGameOver(
    game: SchneaggguessGame,
    map: SchneaggguessResultMapSlot,
    dailyRanking: HighscoresState?,
    onRankingRetry: () -> Unit,
    onRestartClick: () -> Unit,
    onBackToMapClick: () -> Unit,
) {
    var selectedRound by rememberSaveable { mutableStateOf<Int?>(null) }
    val roundsOnMap = game.playedRounds.filter { selectedRound == null || it.guess.round == selectedRound }
    val details: @Composable (Modifier) -> Unit = { modifier ->
        GameOverDetails(
            game = game,
            selectedRound = selectedRound,
            onRoundSelect = { selectedRound = it },
            dailyRanking = dailyRanking,
            onRankingRetry = onRankingRetry,
            onRestartClick = onRestartClick.takeUnless { game.isDaily },
            onBackToMapClick = onBackToMapClick,
            modifier = modifier,
        )
    }

    // The window's width and no BoxWithConstraints: the running map can't move into one, it would start again
    val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    if (windowWidth >= SIDE_BY_SIDE_MIN_WIDTH) {
        Row(modifier = Modifier.fillMaxSize()) {
            map(roundsOnMap, Modifier.weight(1f).fillMaxHeight())
            details(Modifier.width(DETAILS_PANEL_WIDTH).fillMaxHeight())
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
            val detailsHeight = if (game.isDaily) Modifier.weight(1f - STACKED_MAP_FRACTION) else Modifier
            map(roundsOnMap, Modifier.fillMaxWidth().weight(STACKED_MAP_FRACTION))
            details(detailsHeight.widthIn(max = DETAILS_MAX_WIDTH).fillMaxWidth())
        }
    }
}

/** The ranking gets the height that is left and scrolls, the buttons are always visible. */
@Composable
private fun GameOverDetails(
    game: SchneaggguessGame,
    selectedRound: Int?,
    onRoundSelect: (Int?) -> Unit,
    dailyRanking: HighscoresState?,
    onRankingRetry: () -> Unit,
    onRestartClick: (() -> Unit)?,
    onBackToMapClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier.padding(16.dp)) {
        RoundsSummary(game = game, selectedRound = selectedRound, onRoundSelect = onRoundSelect)
        dailyRanking?.let { ranking ->
            DailyRanking(ranking = ranking, onRetry = onRankingRetry, modifier = Modifier.weight(1f, fill = false))
        }
        GameOverButtons(onRestartClick = onRestartClick, onBackToMapClick = onBackToMapClick)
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

// GameHighscores scrolls itself, so no scrolling around it
@Composable
private fun DailyRanking(ranking: HighscoresState, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        Text(
            text = stringResource(Res.string.schneaggguess_daily_ranking),
            style = MaterialTheme.typography.titleSmall,
        )
        GameHighscores(state = ranking, onRetry = onRetry)
    }
}

/** Every played round with its distance and points in the same columns, the game's total below. */
@Composable
private fun RoundsSummary(
    game: SchneaggguessGame,
    selectedRound: Int?,
    onRoundSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.selectableGroup()) {
        game.playedRounds.forEach { playedRound ->
            val round = playedRound.guess.round
            SelectableRow(isSelected = round == selectedRound, onClick = { onRoundSelect(round) }) {
                RoundRow(playedRound = playedRound, roundCount = game.photos.size)
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        SelectableRow(isSelected = selectedRound == null, onClick = { onRoundSelect(null) }) {
            TotalRow(game = game)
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
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,
        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onBackground,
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
