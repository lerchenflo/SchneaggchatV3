package org.lerchenflo.schneaggchatv3mp.games.presentation.oddoneout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.random.Random
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameTrack
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.ODDONEOUT_STARTING_LIVES
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddOneOutEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddOneOutGame
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameHud
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameMusicButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameRun
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameRunOverlays
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayGameMusic
import org.lerchenflo.schneaggchatv3mp.games.presentation.rememberGameRun
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_instructions
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_lives_remaining
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_title

@Composable
fun OddOneOutScreenRoot(
    onBackClick: () -> Unit,
) {
    val viewmodel = koinViewModel<OddOneOutViewmodel>()
    val state by viewmodel.state.collectAsStateWithLifecycle()
    PlayGameMusic(GameTrack.QUIZ)
    val restoreChecked by viewmodel.restoreChecked.collectAsStateWithLifecycle()

    OddOneOutScreen(
        state = state,
        run = rememberGameRun(
            restoreChecked = restoreChecked,
            isStarted = state.game != null,
            onAction = { viewmodel.onAction(OddOneOutAction.Common(it)) },
        ),
        onAction = viewmodel::onAction,
        onBackClick = onBackClick,
    )
}

@Composable
private fun OddOneOutScreen(
    state: OddOneOutState,
    run: GameRun,
    onAction: (OddOneOutAction) -> Unit,
    onBackClick: () -> Unit,
) {
    val game = state.game

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        ActivityTitle(
            title = stringResource(Res.string.games_oddoneout_title),
            onBackClick = onBackClick,
            // The back button looks up the platform via Koin, which previews do not have
            showBackButton = !LocalInspectionMode.current,
            actions = { GameMusicButton() },
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            if (game != null) {
                RoundCountdown(game)

                OddOneOutBoard(
                    grid = game.grid,
                    wrongIndex = game.wrongIndex,
                    rightIndex = game.correctHighlightIndex,
                    onTileClick = { onAction(OddOneOutAction.OnTileTapped(it)) },
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 8.dp)
                        // Keep the board clear of the HUD, lives row and the countdown bar at the top
                        .padding(top = 72.dp, bottom = 8.dp)
                )

                LivesRow(
                    lives = game.lives,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 16.dp, top = 16.dp)
                )

                GameHud(
                    score = game.score.toLong(),
                    timeMillis = game.elapsedMillis,
                    onStop = { run.onAction(CommonGameAction.Stop) },
                    isPaused = state.isPaused,
                    onTogglePause = { run.onAction(CommonGameAction.TogglePause) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                )
            }

            GameRunOverlays(
                run = run,
                game = GameId.ODDONEOUT,
                title = stringResource(Res.string.games_oddoneout_title),
                explanation = stringResource(Res.string.games_oddoneout_instructions),
                isPaused = state.isPaused,
                isGameOver = game?.isOver == true,
                finalScore = game?.score?.toLong() ?: 0L,
                finalTimeMillis = game?.elapsedMillis ?: 0L,
                playedDifficulty = game?.difficulty,
                onExit = onBackClick,
            )
        }
    }
}

@Composable
private fun RoundCountdown(game: OddOneOutGame) {
    LinearProgressIndicator(
        progress = {
            if (game.roundTimeMillis <= 0L) 0f
            else (game.roundTimeRemainingMillis.toFloat() / game.roundTimeMillis).coerceIn(0f, 1f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    )
}

@Composable
private fun LivesRow(
    lives: Int,
    modifier: Modifier = Modifier,
) {
    val livesDescription = stringResource(Res.string.games_oddoneout_lives_remaining, lives)
    Row(
        modifier = modifier.semantics { contentDescription = livesDescription }
    ) {
        repeat(ODDONEOUT_STARTING_LIVES) { index ->
            Icon(
                imageVector = if (index < lives) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
            if (index != ODDONEOUT_STARTING_LIVES - 1) Spacer(modifier = Modifier.width(4.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OddOneOutScreenPreview() {
    SchneaggchatTheme {
        OddOneOutScreen(
            state = OddOneOutState(game = OddOneOutEngine(Random(1)).newGame(GameDifficulty.MEDIUM)),
            run = GameRun(showStartOverlay = false, onAction = {}, endForExit = {}),
            onAction = {},
            onBackClick = {},
        )
    }
}
