package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.games.domain.HighscoreEntry
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameHighscores
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoresState
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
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
private const val DAILY_CORNER_ENTRY_COUNT = 3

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

/**
 * Today's daily with the best few and the own place, small in the top right corner of the map on
 * narrow screens (plan decision 96); a tap shows the whole ranking.
 */
@Composable
fun SchneaggguessDailyCorner(
    daily: SchneaggguessDailyCard,
    ranking: HighscoresState,
    onClick: () -> Unit,
    onOpenDailyClick: () -> Unit,
    onRankingRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        // Flush with the screen edges, only the corner towards the map is round
        shape = RoundedCornerShape(bottomStart = 12.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 6.dp,
        modifier = modifier,
    ) {
        Column {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                DailyHeader(
                    daily = daily,
                    isCompact = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
            GameHighscores(
                state = ranking.copy(entries = ranking.entries.bestAndOwn()),
                onRetry = onRankingRetry,
                modifier = Modifier.weight(1f, fill = false).padding(start = 4.dp, end = 4.dp, top = 8.dp),
                textStyle = MaterialTheme.typography.bodySmall,
                showTime = false,
            )
            NormalButton(
                text = dailyActionText(daily),
                onClick = onOpenDailyClick,
                modifier = Modifier.fillMaxWidth().padding(12.dp).height(36.dp),
            )
        }
    }
}

/** The best few, and the own entry below them when it is further down. */
private fun List<HighscoreEntry>.bestAndOwn(): List<HighscoreEntry> {
    val ownUserId = SessionCache.requireLoggedIn()?.userId
    return filterIndexed { index, entry -> index < DAILY_CORNER_ENTRY_COUNT || entry.userId == ownUserId }
}

/** The whole ranking for narrow screens, opened from [SchneaggguessDailyCorner]. */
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
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded), // no half-open state
        ),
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
private fun DailyHeader(
    daily: SchneaggguessDailyCard,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
) {
    val game = daily.game
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp),
        modifier = modifier,
    ) {
        Icon(
            imageVector = Icons.Default.Today,
            contentDescription = null,
            modifier = Modifier.size(if (isCompact) 20.dp else 32.dp),
        )
        Column {
            Text(
                text = stringResource(Res.string.schneaggguess_daily_challenge),
                style = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (daily.isOver) {
                    stringResource(Res.string.schneaggguess_total_points, game.totalPoints)
                } else {
                    stringResource(Res.string.schneaggguess_round, game.currentRound, game.photos.size)
                },
                style = if (isCompact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge,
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
