package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_saved_game_label
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.game_reset_cancel
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_continue
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_new_game_confirm
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_new_game_message
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_new_game_title
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_saved_game

/** The unfinished region game on top of the selector (plan decision 42). */
@Composable
fun SchneaggguessContinueCard(
    game: SchneaggguessGame,
    region: SchneaggguessRegion,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SelectorActionCard(
        label = stringResource(Res.string.schneaggguess_saved_game_label),
        text = stringResource(
            Res.string.schneaggguess_saved_game,
            region.localizedName(currentAppLanguage()),
            game.currentRound,
            game.photos.size,
        ),
        actionLabel = stringResource(Res.string.schneaggguess_continue),
        onActionClick = onContinueClick,
        modifier = modifier,
    )
}

@Composable
private fun SelectorActionCard(
    label: String,
    text: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MaterialTheme.typography.labelMedium)
                Text(text = text, style = MaterialTheme.typography.bodyLarge)
            }
            NormalButton(
                text = actionLabel,
                onClick = onActionClick,
            )
        }
    }
}

/** Asked before another region starts, because only one region game is kept. */
@Composable
fun SchneaggguessNewGameDialog(
    savedRegion: SchneaggguessRegion,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.schneaggguess_new_game_title)) },
        text = {
            Text(stringResource(Res.string.schneaggguess_new_game_message, savedRegion.localizedName(currentAppLanguage())))
        },
        confirmButton = {
            NormalButton(
                text = stringResource(Res.string.schneaggguess_new_game_confirm),
                onClick = onConfirm,
            )
        },
        dismissButton = {
            NormalButton(
                text = stringResource(Res.string.game_reset_cancel),
                onClick = onDismiss,
                primary = false,
            )
        },
    )
}
