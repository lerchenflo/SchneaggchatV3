package org.lerchenflo.schneaggchatv3mp.games.presentation.tetris

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisMove
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameHud
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameMusicButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameRun
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameRunOverlays
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayGameMusic
import org.lerchenflo.schneaggchatv3mp.games.presentation.rememberGameRun
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_tetris_instructions
import schneaggchatv3mp.composeapp.generated.resources.games_tetris_title

@Composable
fun TetrisScreenRoot(
    onBackClick: () -> Unit,
) {
    val viewModel = koinViewModel<TetrisViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlayGameMusic(GameTrack.BLOCKS)
    val restoreChecked by viewModel.restoreChecked.collectAsStateWithLifecycle()

    TetrisScreen(
        state = state,
        run = rememberGameRun(
            restoreChecked = restoreChecked,
            isStarted = state.isStarted,
            onAction = { viewModel.onAction(TetrisAction.Common(it)) },
        ),
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
    )
}

@Composable
fun TetrisScreen(
    state: TetrisState,
    run: GameRun,
    onAction: (TetrisAction) -> Unit,
    onBackClick: () -> Unit,
) {
    val game = state.game

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        ActivityTitle(
            title = stringResource(Res.string.games_tetris_title),
            onBackClick = onBackClick,
            actions = { GameMusicButton() },
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp, top = 4.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            TetrisGameBoard(
                game = game,
                onMove = { onAction(TetrisAction.Move(it)) },
            )

            val nextPiece = game.nextPiece
            if (nextPiece != null && state.isRunning) {
                NextPiecePreview(
                    piece = nextPiece,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
            }

            if (state.isStarted) {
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
                game = GameId.TETRIS,
                title = stringResource(Res.string.games_tetris_title),
                explanation = stringResource(Res.string.games_tetris_instructions),
                isPaused = state.isPaused,
                isGameOver = game.isOver,
                finalScore = game.score.toLong(),
                finalTimeMillis = game.elapsedMillis,
                playedDifficulty = game.difficulty,
                onExit = onBackClick,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun TetrisScreenPreview() {
    val engine = TetrisEngine(Random(1))
    val game = (1..5).fold(engine.newGame(GameDifficulty.MEDIUM)) { game, _ -> engine.apply(game, TetrisMove.HARD_DROP) }
    SchneaggchatTheme {
        TetrisScreen(
            state = TetrisState(game = game, isStarted = true),
            run = GameRun(showStartOverlay = false, onAction = {}, endForExit = {}),
            onAction = {},
            onBackClick = {},
        )
    }
}
