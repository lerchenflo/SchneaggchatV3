package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameHighscores
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoresState
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.ProminentButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_continue
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_daily_challenge
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_daily_ranking
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_play
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_round
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_show_result
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_total_points

private val DAILY_PANEL_WIDTH = 340.dp
private const val DAILY_BAR_ENTRY_COUNT = 3

/** Today's daily and its whole ranking, beside the regions on wide screens (plan decision 87). */
@Composable
fun SchneaggguessDailyPanel(
    daily: SchneaggguessDailyCard,
    ranking: HighscoresState,
    onOpenDailyClick: () -> Unit,
    onRankingRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 6.dp,
        modifier = modifier.width(DAILY_PANEL_WIDTH),
    ) {
        Column {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                DailyHeader(daily = daily, modifier = Modifier.fillMaxWidth().padding(16.dp))
            }
            DailyDetails(
                daily = daily,
                ranking = ranking,
                onOpenDailyClick = onOpenDailyClick,
                onRankingRetry = onRankingRetry,
            )
        }
    }
}

/** Today's daily with the best few, below the regions on narrow screens; a tap shows the whole ranking. */
@Composable
fun SchneaggguessDailyBar(
    daily: SchneaggguessDailyCard,
    ranking: HighscoresState,
    onClick: () -> Unit,
    onOpenDailyClick: () -> Unit,
    onRankingRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                DailyHeader(daily = daily, modifier = Modifier.weight(1f))
                Button(onClick = onOpenDailyClick) {
                    Text(dailyActionText(daily))
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                GameHighscores(
                    state = ranking.copy(entries = ranking.entries.take(DAILY_BAR_ENTRY_COUNT)),
                    onRetry = onRankingRetry,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

/** The whole ranking for narrow screens, opened from [SchneaggguessDailyBar]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchneaggguessDailyRankingSheet(
    daily: SchneaggguessDailyCard,
    ranking: HighscoresState,
    onOpenDailyClick: () -> Unit,
    onRankingRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        DailyHeader(daily = daily, modifier = Modifier.padding(horizontal = 16.dp))
        DailyDetails(
            daily = daily,
            ranking = ranking,
            onOpenDailyClick = onOpenDailyClick,
            onRankingRetry = onRankingRetry,
        )
    }
}

/** The daily's name with the own points, or the round it is in while it isn't played to the end. */
@Composable
private fun DailyHeader(daily: SchneaggguessDailyCard, modifier: Modifier = Modifier) {
    val game = daily.game
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        Icon(imageVector = Icons.Default.Today, contentDescription = null, modifier = Modifier.size(32.dp))
        Column {
            Text(
                text = stringResource(Res.string.schneaggguess_daily_challenge),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (daily.isOver) {
                    stringResource(Res.string.schneaggguess_total_points, game.totalPoints)
                } else {
                    stringResource(Res.string.schneaggguess_round, game.currentRound, game.photos.size)
                },
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

/** The ranking scrolls itself and leaves room for the button, which is always visible. */
@Composable
private fun ColumnScope.DailyDetails(
    daily: SchneaggguessDailyCard,
    ranking: HighscoresState,
    onOpenDailyClick: () -> Unit,
    onRankingRetry: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.weight(1f, fill = false).padding(16.dp),
    ) {
        Text(
            text = stringResource(Res.string.schneaggguess_daily_ranking),
            style = MaterialTheme.typography.titleMedium,
        )
        GameHighscores(
            state = ranking,
            onRetry = onRankingRetry,
            modifier = Modifier.weight(1f, fill = false),
            textStyle = MaterialTheme.typography.bodyLarge,
        )
        ProminentButton(
            text = dailyActionText(daily),
            onClick = onOpenDailyClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun dailyActionText(daily: SchneaggguessDailyCard): String = stringResource(
    when {
        daily.isOver -> Res.string.schneaggguess_show_result
        daily.game.guesses.isEmpty() -> Res.string.schneaggguess_play
        else -> Res.string.schneaggguess_continue
    }
)
