package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.ProminentButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_back_to_lobby
import schneaggchatv3mp.composeapp.generated.resources.live_end_draw
import schneaggchatv3mp.composeapp.generated.resources.live_end_winner
import schneaggchatv3mp.composeapp.generated.resources.live_end_you_won
import schneaggchatv3mp.composeapp.generated.resources.live_waiting_for_lobby

// Every live game ends with these two

/** Nobody in [winners]: a draw. */
@Composable
internal fun LiveWinnerTitle(winners: List<UserIdentity?>, isOwnWin: Boolean, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Icon(
            imageVector = Icons.Default.EmojiEvents,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp),
        )
        Text(
            text = when {
                isOwnWin -> stringResource(Res.string.live_end_you_won)
                winners.isEmpty() -> stringResource(Res.string.live_end_draw)
                else -> stringResource(Res.string.live_end_winner, winners.map { it?.name.text() }.joinToString())
            },
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

/** Only the host can take everyone back at once, else the server does it after a minute. */
@Composable
internal fun LiveBackToLobby(isHost: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (isHost) {
        ProminentButton(
            text = stringResource(Res.string.live_back_to_lobby),
            onClick = onClick,
            modifier = modifier.fillMaxWidth().padding(16.dp),
        )
    } else {
        Text(
            text = stringResource(Res.string.live_waiting_for_lobby),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = modifier.fillMaxWidth().padding(24.dp),
        )
    }
}

@Preview
@Composable
private fun LiveWinnerTitlePreview() {
    SchneaggchatTheme { LiveWinnerTitle(winners = listOf(previewUser("ben", "Ben")), isOwnWin = false) }
}

@Preview
@Composable
private fun LiveBackToLobbyPreview() {
    SchneaggchatTheme { LiveBackToLobby(isHost = true, onClick = {}) }
}
