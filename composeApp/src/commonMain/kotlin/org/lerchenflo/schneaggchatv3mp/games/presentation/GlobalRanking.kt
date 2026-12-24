package org.lerchenflo.schneaggchatv3mp.games.presentation

import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.GlobalRankingEntry
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.close
import schneaggchatv3mp.composeapp.generated.resources.global_ranking_boards
import schneaggchatv3mp.composeapp.generated.resources.global_ranking_empty
import schneaggchatv3mp.composeapp.generated.resources.global_ranking_error
import schneaggchatv3mp.composeapp.generated.resources.global_ranking_explanation
import schneaggchatv3mp.composeapp.generated.resources.global_ranking_points
import schneaggchatv3mp.composeapp.generated.resources.global_ranking_title
import schneaggchatv3mp.composeapp.generated.resources.highscores_retry

/**
 * Ranking dialog over all games: its ViewModel fetches the global leaderboard from the server
 * every time the dialog is opened or another period is selected. Unlike the per-game highscores this
 * has no difficulty filter — the server sums points over every game and difficulty.
 */
@Composable
fun GlobalRankingDialog(
    onDismiss: () -> Unit,
    viewModel: GlobalRankingViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    DisposableEffect(viewModel) {
        viewModel.onAction(GlobalRankingAction.OnOpen)
        onDispose { viewModel.onAction(GlobalRankingAction.OnClose) }
    }

    GlobalRankingDialogContent(
        state = state,
        onAction = viewModel::onAction,
        onDismiss = onDismiss,
    )
}

@Composable
private fun GlobalRankingDialogContent(
    state: GlobalRankingState,
    onAction: (GlobalRankingAction) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.global_ranking_title)) },
        confirmButton = {
            NormalButton(
                text = stringResource(Res.string.close),
                onClick = onDismiss,
                primary = false,
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(Res.string.global_ranking_explanation),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                PeriodSelector(
                    selected = state.selectedPeriod,
                    onSelect = { onAction(GlobalRankingAction.OnSelectPeriod(it)) },
                )

                Spacer(modifier = Modifier.height(8.dp))

                GlobalRanking(
                    state = state,
                    onRetry = { onAction(GlobalRankingAction.OnRetry) },
                    modifier = Modifier.heightIn(max = 400.dp)
                )
            }
        }
    )
}

/**
 * Leaderboard over all games, highlighting the logged-in user's own entry.
 */
@Composable
fun GlobalRanking(
    state: GlobalRankingState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ownUserId = SessionCache.requireLoggedIn()?.userId

    Column(modifier = modifier) {
        when {
            state.isLoading -> {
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
                        text = stringResource(Res.string.global_ranking_error),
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
                    text = stringResource(Res.string.global_ranking_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    state.entries.forEach { entry ->
                        GlobalRankingRow(
                            entry = entry,
                            isOwn = entry.userId == ownUserId,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalRankingRow(
    entry: GlobalRankingEntry,
    isOwn: Boolean,
) {
    val contentColor = if (isOwn) MaterialTheme.colorScheme.onPrimaryContainer else Color.Unspecified

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isOwn) Modifier.background(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) else Modifier
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = "${entry.rank}.",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            modifier = Modifier.width(32.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.username,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isOwn) FontWeight.Bold else FontWeight.Normal,
                color = contentColor,
                maxLines = 1,
            )
            Text(
                text = stringResource(
                    Res.string.global_ranking_boards,
                    entry.boardsPlayed,
                    entry.gamesPlayed
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (isOwn) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(Res.string.global_ranking_points, entry.points),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = contentColor,
        )
    }
}

@Preview
@Composable
private fun GlobalRankingDialogPreview() {
    SchneaggchatTheme {
        GlobalRankingDialogContent(
            state = GlobalRankingState(
                entries = listOf(
                    GlobalRankingEntry(rank = 1, userId = "1", username = "Luca", points = 940, boardsPlayed = 12, gamesPlayed = 7),
                    GlobalRankingEntry(rank = 2, userId = "2", username = "Emma", points = 815, boardsPlayed = 9, gamesPlayed = 5),
                ),
                isLoading = false,
            ),
            onAction = {},
            onDismiss = {},
        )
    }
}
