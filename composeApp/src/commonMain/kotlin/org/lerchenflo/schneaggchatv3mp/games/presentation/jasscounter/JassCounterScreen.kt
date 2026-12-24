package org.lerchenflo.schneaggchatv3mp.games.presentation.jasscounter

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameResetButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadDialog
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoresDialog
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayerSelector.PlayerSelector
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayerSelector.PlayerSelectorViewModel
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.close
import schneaggchatv3mp.composeapp.generated.resources.games_jasscounter_title
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_highscores
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_stoeck
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_stoeck_info_text
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_weis
import schneaggchatv3mp.composeapp.generated.resources.jasscounter_weis_info_text

@Composable
fun JassCounterRoot(
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: JassCounterViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Leaving the screen (e.g. opening a chat from a notification) keeps the running game
    DisposableEffect(Unit) {
        onDispose { viewModel.onAction(JassCounterAction.OnLeave) }
    }

    JassCounterScreen(
        state = state,
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@Composable
fun JassCounterScreen(
    state: JassCounterState,
    onAction: (JassCounterAction) -> Unit,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        ActivityTitle(
            title = stringResource(Res.string.games_jasscounter_title),
            onBackClick = onBackClick,
            actions = {
                IconButton(onClick = { onAction(JassCounterAction.OnHighscoresClick) }) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = stringResource(Res.string.jasscounter_highscores))
                }
                // Back to the setup with the same teams; also drops the saved game
                if (state.game != null) {
                    GameResetButton(onReset = { onAction(JassCounterAction.OnResetGame) })
                }
            }
        )

        val game = state.game
        if (game == null) {
            JassSetupContent(state = state, onAction = onAction)
        } else {
            JassGameContent(state = state, onAction = onAction)
        }
    }

    state.playerSelectorTeamId?.let { teamId ->
        // One picker per team, so every team card keeps its own selection
        val pickerViewModel: PlayerSelectorViewModel = koinViewModel(key = "jass_team_$teamId")
        PlayerSelector(
            onDismiss = { onAction(JassCounterAction.OnPlayerSelectorDismiss) },
            onFinish = { players -> onAction(JassCounterAction.OnPlayersSelected(players)) },
            viewModel = pickerViewModel,
        )
    }

    val draft = state.roundDraft
    val game = state.game
    if (draft != null && game != null) {
        JassRoundSheet(draft = draft, game = game, onAction = onAction)
    }

    if (state.showWeisInfo) {
        JassInfoDialog(
            title = stringResource(Res.string.jasscounter_weis),
            text = stringResource(Res.string.jasscounter_weis_info_text),
            onDismiss = { onAction(JassCounterAction.OnInfoDismiss) },
        )
    }
    if (state.showStoeckInfo) {
        JassInfoDialog(
            title = stringResource(Res.string.jasscounter_stoeck),
            text = stringResource(Res.string.jasscounter_stoeck_info_text),
            onDismiss = { onAction(JassCounterAction.OnInfoDismiss) },
        )
    }

    if (state.showHighscores) {
        HighscoresDialog(
            game = GameId.JASS_COUNTER,
            initialDifficulty = GameDifficulty.MEDIUM,
            onDismiss = { onAction(JassCounterAction.OnHighscoresDismiss) },
        )
    }

    // Asked once when a team wins - wins only reach the leaderboard on explicit confirmation
    HighscoreUploadDialog(
        state = state.highscoreUpload,
        onUpload = { onAction(JassCounterAction.OnUploadHighscores) },
        onDecline = { onAction(JassCounterAction.OnDeclineHighscoreUpload) },
    )
}

/** Short rule explanation for players who don't know Weis or Stöck. */
@Composable
private fun JassInfoDialog(title: String, text: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Text(
                text = text,
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        },
        confirmButton = {
            NormalButton(
                text = stringResource(Res.string.close),
                onClick = onDismiss,
                primary = false,
            )
        }
    )
}

@Preview
@Composable
private fun JassCounterScreenPreview() {
    SchneaggchatTheme {
        JassCounterScreen(state = JassCounterState(), onAction = {})
    }
}
