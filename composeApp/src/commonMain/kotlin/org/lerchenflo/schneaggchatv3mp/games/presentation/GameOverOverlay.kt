package org.lerchenflo.schneaggchatv3mp.games.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.games.domain.BoardAxis
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.leaderboard
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.game_exit
import schneaggchatv3mp.composeapp.generated.resources.game_over
import schneaggchatv3mp.composeapp.generated.resources.game_over_final_score
import schneaggchatv3mp.composeapp.generated.resources.game_over_final_time
import schneaggchatv3mp.composeapp.generated.resources.game_restart
import schneaggchatv3mp.composeapp.generated.resources.highscores_title

/**
 * Unified game-over overlay for all games: shows the final score with a difficulty
 * selection for the next round (only for games whose board is keyed by difficulty), a restart button, a button opening the server
 * highscores of [game] for the selected difficulty and an exit button leaving the game.
 */
@Composable
fun GameOverOverlay(
    game: GameId,
    finalScore: Long,
    finalTimeMillis: Long,
    onRestart: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    playedDifficulty: GameDifficulty? = null,
    difficultyViewModel: GameDifficultyViewModel = koinViewModel(),
) {
    var showHighscores by remember { mutableStateOf(false) }
    val selectedDifficulty by difficultyViewModel.selected.collectAsStateWithLifecycle()
    // The chips below pick the difficulty of the NEXT round, so the highscores button keeps the one
    // of the run that just ended - otherwise it opens a board the finished score never reached.
    // Without [playedDifficulty] that is whatever was selected when this overlay appeared.
    val highscoresDifficulty = remember(playedDifficulty) { playedDifficulty ?: selectedDifficulty }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f))
            // Consume touches so the finished game underneath does not receive input
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
        ) {
            // Scrolls in landscape instead of squashing the buttons
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(Res.string.game_over),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(Res.string.game_over_final_score, finalScore),
                    style = MaterialTheme.typography.titleLarge,
                )

                Text(
                    text = stringResource(Res.string.game_over_final_time, formatGameTime(finalTimeMillis)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Games without a difficulty setting have nothing to pick for the next round
                if (game.leaderboard.boardAxis == BoardAxis.DIFFICULTY) {
                    Spacer(modifier = Modifier.height(16.dp))

                    DifficultySelector(
                        selected = selectedDifficulty,
                        onSelect = difficultyViewModel::select,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                NormalButton(
                    text = stringResource(Res.string.game_restart),
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(8.dp))

                NormalButton(
                    text = stringResource(Res.string.highscores_title),
                    onClick = { showHighscores = true },
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(8.dp))

                NormalButton(
                    text = stringResource(Res.string.game_exit),
                    onClick = onExit,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showHighscores) {
        HighscoresDialog(
            game = game,
            initialDifficulty = highscoresDifficulty,
            onDismiss = { showHighscores = false }
        )
    }
}
