package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveOverview
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_card_nobody
import schneaggchatv3mp.composeapp.generated.resources.live_card_open_games
import schneaggchatv3mp.composeapp.generated.resources.live_card_players
import schneaggchatv3mp.composeapp.generated.resources.live_games_title

private const val NO_BREAK_SPACE = '\u00A0'

/** The way to the online games, with how much is going on there; [overview] null: not known, e.g. offline. */
@Composable
internal fun PlayOnlineCard(overview: LiveOverview?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primaryContainer
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = color,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(IntrinsicSize.Min)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f).padding(16.dp)) {
                Text(text = stringResource(Res.string.live_games_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(text = overviewText(overview), style = MaterialTheme.typography.bodyMedium, minLines = 2)
            }
            LiveScenery(gameId = null, ground = color, modifier = Modifier.width(140.dp).fillMaxHeight()) {
                // Comes out of its shell as soon as somebody is there to play with
                LiveSnail(
                    user = null,
                    isOut = (overview?.playersOnline ?: 0) > 0,
                    height = 44.dp,
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun overviewText(overview: LiveOverview?): String {
    val parts = listOfNotNull(
        overview?.playersOnline?.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.live_card_players, it, it) },
        overview?.openLobbies?.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.live_card_open_games, it, it) },
    )
    if (parts.isEmpty()) return stringResource(Res.string.live_card_nobody)
    // A new line only between the two, not in the middle of one
    return parts.joinToString(" · ") { it.replace(' ', NO_BREAK_SPACE) }
}

@Preview
@Composable
private fun PlayOnlineCardPreview() {
    SchneaggchatTheme {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PlayOnlineCard(overview = LiveOverview(playersOnline = 4, openLobbies = 2), onClick = {})
            PlayOnlineCard(overview = LiveOverview(playersOnline = 0, openLobbies = 0), onClick = {})
            PlayOnlineCard(overview = null, onClick = {})
        }
    }
}
