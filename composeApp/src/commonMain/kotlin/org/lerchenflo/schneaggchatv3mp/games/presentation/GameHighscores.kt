package org.lerchenflo.schneaggchatv3mp.games.presentation

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.BoardAxis
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.HighscoreEntry
import org.lerchenflo.schneaggchatv3mp.games.domain.LeaderboardPeriod
import org.lerchenflo.schneaggchatv3mp.games.domain.dartCounterCountdown
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.close
import schneaggchatv3mp.composeapp.generated.resources.highscores_board_english
import schneaggchatv3mp.composeapp.generated.resources.highscores_board_german
import schneaggchatv3mp.composeapp.generated.resources.highscores_empty
import schneaggchatv3mp.composeapp.generated.resources.highscores_error
import schneaggchatv3mp.composeapp.generated.resources.highscores_period_all_time
import schneaggchatv3mp.composeapp.generated.resources.highscores_period_daily
import schneaggchatv3mp.composeapp.generated.resources.highscores_period_weekly
import schneaggchatv3mp.composeapp.generated.resources.highscores_period_yearly
import schneaggchatv3mp.composeapp.generated.resources.highscores_retry
import schneaggchatv3mp.composeapp.generated.resources.highscores_title

/**
 * Highscores dialog: asks its ViewModel for the leaderboard of [game] and lets the player
 * switch board and time window. [initialDifficulty] is only the board it opens on.
 */
@Composable
fun HighscoresDialog(
    game: GameId,
    initialDifficulty: GameDifficulty,
    onDismiss: () -> Unit,
    viewModel: HighscoresViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Keyed on the game only: [initialDifficulty] is just a starting point, so a caller changing
    // it must never re-open the board and throw away the chip the user picked in here.
    LaunchedEffect(game) {
        viewModel.onAction(HighscoresAction.OnOpen(game, initialDifficulty))
    }

    HighscoresDialogContent(
        state = state,
        onAction = viewModel::onAction,
        onDismiss = onDismiss,
    )
}

@Composable
fun HighscoresDialogContent(
    state: HighscoresState,
    onAction: (HighscoresAction) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.highscores_title)) },
        confirmButton = {
            NormalButton(
                text = stringResource(Res.string.close),
                onClick = onDismiss,
                primary = false,
            )
        },
        text = {
            Column {
                BoardSelector(
                    axis = state.spec.boardAxis,
                    boards = state.boards,
                    selected = state.selectedDifficulty,
                    onSelect = { onAction(HighscoresAction.OnSelectDifficulty(it)) },
                )

                PeriodSelector(
                    selected = state.selectedPeriod,
                    periods = state.periods,
                    onSelect = { onAction(HighscoresAction.OnSelectPeriod(it)) },
                )

                Spacer(modifier = Modifier.height(8.dp))

                GameHighscores(
                    state = state,
                    onRetry = { onAction(HighscoresAction.OnRetry) },
                    modifier = Modifier.heightIn(max = 400.dp),
                )
            }
        }
    )
}

/**
 * The chips that pick a board. What they mean differs per game (difficulty, puzzle language,
 * dart countdown), so the labels come from the axis instead of being difficulty names.
 */
@Composable
private fun BoardSelector(
    axis: BoardAxis,
    boards: List<GameDifficulty>,
    selected: GameDifficulty,
    onSelect: (GameDifficulty) -> Unit,
) {
    if (axis == BoardAxis.NONE || boards.size <= 1) return

    if (axis == BoardAxis.DIFFICULTY) {
        DifficultySelector(selected = selected, onSelect = onSelect)
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            boards.forEach { board ->
                FilterChip(
                    selected = board == selected,
                    onClick = { onSelect(board) },
                    label = { Text(boardLabel(axis, board)) },
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun boardLabel(axis: BoardAxis, board: GameDifficulty): String = when (axis) {
    BoardAxis.DART_COUNTDOWN -> dartCounterCountdown(board).toString()
    BoardAxis.LANGUAGE -> stringResource(
        if (board == GameDifficulty.LOW) Res.string.highscores_board_german
        else Res.string.highscores_board_english
    )
    BoardAxis.DIFFICULTY -> stringResource(board.stringRes())
    BoardAxis.NONE -> ""
}

@Composable
internal fun LeaderboardPeriod.stringRes(): StringResource = when (this) {
    LeaderboardPeriod.DAILY    -> Res.string.highscores_period_daily
    LeaderboardPeriod.WEEKLY   -> Res.string.highscores_period_weekly
    LeaderboardPeriod.YEARLY   -> Res.string.highscores_period_yearly
    LeaderboardPeriod.ALL_TIME -> Res.string.highscores_period_all_time
}

/**
 * Row of chips to pick the leaderboard time window.
 */
@Composable
internal fun PeriodSelector(
    selected: LeaderboardPeriod,
    onSelect: (LeaderboardPeriod) -> Unit,
    modifier: Modifier = Modifier,
    periods: List<LeaderboardPeriod> = LeaderboardPeriod.entries,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        periods.forEach { period ->
            FilterChip(
                selected = period == selected,
                onClick = { onSelect(period) },
                label = { Text(stringResource(period.stringRes())) },
            )
        }
    }
}

/**
 * Reusable leaderboard for game screens. Shows the live server highscores of one game,
 * highlighting the logged-in user's own entry. [textStyle] is the size of the rows, [showTime]
 * can leave the time out where the names need the width.
 */
@Composable
fun GameHighscores(
    state: HighscoresState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    showTime: Boolean = state.spec.showTime,
    isScrollable: Boolean = true,
) {
    val ownUserId = SessionCache.requireLoggedIn()?.userId
    // Shared-device games submit no time at all, so an all-zero column would only show "00:00"

    Column(modifier = modifier) {
        when {
            // No game set yet means OnOpen has not run - that is still loading, not an empty board
            state.isLoading || state.game == null -> {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
            }
            state.hasError -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(Res.string.highscores_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    // Without this the only way to retry is closing and reopening the dialog
                    NormalButton(
                        text = stringResource(Res.string.highscores_retry),
                        onClick = onRetry,
                        primary = false,
                    )
                }
            }
            state.entries.isEmpty() -> {
                Text(
                    text = stringResource(Res.string.highscores_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> {
                Column(
                    // Off inside something that scrolls already, a list in it would crash
                    modifier = if (isScrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
                ) {
                    state.entries.forEach { entry ->
                        HighscoreRow(
                            entry = entry,
                            isOwn = entry.userId == ownUserId,
                            scoreText = state.spec.formatScore(entry.score),
                            showScore = state.spec.showScore,
                            showTime = showTime,
                            textStyle = textStyle,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HighscoreRow(
    entry: HighscoreEntry,
    isOwn: Boolean,
    scoreText: String,
    showScore: Boolean,
    showTime: Boolean,
    textStyle: TextStyle,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                // No fill, that looked like a button (user, 2026-12-22)
                if (isOwn) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)) else Modifier
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = "${entry.rank}.",
            style = textStyle,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(32.dp)
        )
        Text(
            text = entry.username,
            style = textStyle,
            fontWeight = if (isOwn) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        if (showScore) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = scoreText,
                style = textStyle,
                fontWeight = FontWeight.Bold,
                )
        }
        if (showTime) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatGameTime(entry.timeMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview
@Composable
private fun HighscoresDialogPreview() {
    SchneaggchatTheme {
        HighscoresDialogContent(
            state = HighscoresState(
                game = GameId.TETRIS,
                entries = listOf(
                    HighscoreEntry(rank = 1, userId = "1", username = "Luca", score = 1200, timeMillis = 95_000, achievedAt = 0),
                    HighscoreEntry(rank = 2, userId = "2", username = "Emma", score = 900, timeMillis = 80_000, achievedAt = 0),
                ),
            ),
            onAction = {},
            onDismiss = {},
        )
    }
}
