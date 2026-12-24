package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.ConquestTier
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegionOverview
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameHighscores
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoresState
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_not_played
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_play
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_your_best
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_your_best_place

/** A picked region: its name, the player's best game and place there and the region's all-time board. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchneaggguessRegionSheet(
    region: SchneaggguessRegion,
    overview: SchneaggguessRegionOverview?,
    leaderboard: HighscoresState,
    onLeaderboardRetry: () -> Unit,
    onPlayClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        ) {
            Text(
                text = region.localizedName(currentAppLanguage()),
                style = MaterialTheme.typography.titleLarge,
            )
            BestScoreRow(overview = overview)
            NormalButton(
                text = stringResource(Res.string.schneaggguess_play),
                onClick = onPlayClick,
                modifier = Modifier.fillMaxWidth(),
            )
            GameHighscores(state = leaderboard, onRetry = onLeaderboardRetry)
        }
    }
}

/** The own place in a region, in the color the region has on the map. */
@Composable
internal fun ConquestTierDot(tier: ConquestTier) {
    Box(modifier = Modifier.size(12.dp).background(color = conquestTierColors().getValue(tier), shape = CircleShape))
}

@Composable
private fun BestScoreRow(overview: SchneaggguessRegionOverview?) {
    val bestScore = overview?.myBestScore
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ConquestTierDot(overview?.conquestTier ?: ConquestTier.NOT_PLAYED)
        Text(
            text = when {
                bestScore == null -> stringResource(Res.string.schneaggguess_not_played)
                // A server that doesn't send the place yet
                overview.myRank == null -> stringResource(Res.string.schneaggguess_your_best, bestScore.toString())
                else -> stringResource(
                    Res.string.schneaggguess_your_best_place,
                    bestScore.toString(),
                    overview.myRank,
                    overview.playerCount,
                )
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
