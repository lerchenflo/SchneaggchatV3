package org.lerchenflo.schneaggchatv3mp.games.presentation.gridrush

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.gridrush.Cell
import org.lerchenflo.schneaggchatv3mp.games.domain.gridrush.GridRushEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.gridrush.GridRushGame
import org.lerchenflo.schneaggchatv3mp.games.domain.gridrush.GridTileColor
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameTrack
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameHud
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameMusicButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameRun
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameRunOverlays
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayGameMusic
import org.lerchenflo.schneaggchatv3mp.games.presentation.rememberGameRun
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.utilities.format.rememberToday
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_gridrush_instructions
import schneaggchatv3mp.composeapp.generated.resources.games_gridrush_moves
import schneaggchatv3mp.composeapp.generated.resources.games_gridrush_title

@Composable
fun GridRushScreenRoot(
    onBackClick: () -> Unit,
) {
    val viewmodel = koinViewModel<GridRushViewmodel>()
    val state by viewmodel.state.collectAsStateWithLifecycle()
    PlayGameMusic(GameTrack.QUIZ)
    val restoreChecked by viewmodel.restoreChecked.collectAsStateWithLifecycle()
    val run = rememberGameRun(
        restoreChecked = restoreChecked,
        isStarted = state.isStarted,
        onAction = { viewmodel.onAction(GridRushAction.Common(it)) },
    )

    // The daily board rolls over at local midnight, also while this screen stays open
    val today = rememberToday()
    LaunchedEffect(today) {
        viewmodel.onAction(GridRushAction.CheckDayChanged)
    }

    GridRushScreen(
        state = state,
        run = run,
        onAction = viewmodel::onAction,
        onBackClick = onBackClick,
    )
}

@Composable
private fun GridRushScreen(
    state: GridRushState,
    run: GameRun,
    onAction: (GridRushAction) -> Unit,
    onBackClick: () -> Unit,
) {
    val game = state.game

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        ActivityTitle(
            title = stringResource(Res.string.games_gridrush_title),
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
            GridRushBoard(
                game = game,
                onAction = onAction,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 8.dp)
                    // Keep the board clear of the HUD and the move counter at the top
                    .padding(top = 72.dp, bottom = 8.dp)
            )

            if (state.isStarted) {
                Text(
                    text = stringResource(Res.string.games_gridrush_moves, game.movesUsed, game.parMoves),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 16.dp, top = 16.dp)
                )

                GameHud(
                    score = game.score.toLong(),
                    timeMillis = state.elapsedMillis,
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
                game = GameId.GRIDRUSH,
                title = stringResource(Res.string.games_gridrush_title),
                explanation = stringResource(Res.string.games_gridrush_instructions),
                isPaused = state.isPaused,
                isGameOver = game.isOver,
                finalScore = game.score.toLong(),
                finalTimeMillis = state.elapsedMillis,
                playedDifficulty = state.difficulty,
                onExit = onBackClick,
            )
        }
    }
}

private val TILE_COLORS = mapOf(
    GridTileColor.A to Color(0xFFEF5350), // red
    GridTileColor.B to Color(0xFF42A5F5), // blue
    GridTileColor.C to Color(0xFF66BB6A), // green
    GridTileColor.D to Color(0xFFFFCA28), // yellow
    GridTileColor.E to Color(0xFFAB47BC), // purple
)

@Composable
private fun GridRushBoard(
    game: GridRushGame,
    onAction: (GridRushAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Canvas(
        // Largest square board that fits both the available width and height
        modifier = modifier
            .aspectRatio(game.cols.toFloat() / game.rows)
            .fillMaxSize()
            .pointerInput(game.rows, game.cols) {
                detectDragGestures(
                    onDragStart = { offset ->
                        cellAt(offset, size, game.rows, game.cols)?.let {
                            onAction(GridRushAction.OnDragStart(it))
                        }
                    },
                    onDrag = { change, _ ->
                        cellAt(change.position, size, game.rows, game.cols)?.let {
                            onAction(GridRushAction.OnDragMove(it))
                        }
                    },
                    onDragEnd = { onAction(GridRushAction.OnDragEnd) },
                    onDragCancel = { onAction(GridRushAction.OnDragEnd) },
                )
            }
    ) {
        val tilePx = size.width / game.cols
        val gap = tilePx * 0.06f
        val corner = CornerRadius(tilePx * 0.18f, tilePx * 0.18f)
        val pathCells = game.dragPath.toSet()

        game.board.forEachIndexed { row, rowTiles ->
            rowTiles.forEachIndexed { col, tile ->
                if (tile != null) {
                    val inPath = Cell(row, col) in pathCells
                    drawRoundRect(
                        color = TILE_COLORS.getValue(tile),
                        topLeft = Offset(col * tilePx + gap, row * tilePx + gap),
                        size = Size(tilePx - 2 * gap, tilePx - 2 * gap),
                        cornerRadius = corner,
                        alpha = if (inPath) 1f else 0.85f,
                    )
                    if (inPath) {
                        drawRoundRect(
                            color = colors.onBackground,
                            topLeft = Offset(col * tilePx + gap, row * tilePx + gap),
                            size = Size(tilePx - 2 * gap, tilePx - 2 * gap),
                            cornerRadius = corner,
                            style = Stroke(width = tilePx * 0.06f),
                        )
                    }
                }
            }
        }

        // Line through the dragged chain; dimmed while it is still too short to clear
        if (game.dragPath.size >= 2) {
            val lineColor = if (game.dragValid) colors.onBackground else colors.onBackground.copy(alpha = 0.35f)
            game.dragPath.zipWithNext().forEach { (from, to) ->
                drawLine(
                    color = lineColor,
                    start = Offset((from.col + 0.5f) * tilePx, (from.row + 0.5f) * tilePx),
                    end = Offset((to.col + 0.5f) * tilePx, (to.row + 0.5f) * tilePx),
                    strokeWidth = tilePx * 0.12f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

private fun cellAt(offset: Offset, size: IntSize, rows: Int, cols: Int): Cell? {
    val tilePx = size.width.toFloat() / cols
    if (tilePx <= 0f) return null
    val col = (offset.x / tilePx).toInt()
    val row = (offset.y / tilePx).toInt()
    return if (row in 0 until rows && col in 0 until cols) Cell(row, col) else null
}

@Preview(showBackground = true)
@Composable
private fun GridRushScreenPreview() {
    SchneaggchatTheme {
        GridRushScreen(
            state = GridRushState(
                game = GridRushEngine().newGame(epochDay = 20_000L, difficulty = GameDifficulty.MEDIUM),
                difficulty = GameDifficulty.MEDIUM,
                isStarted = true,
            ),
            run = GameRun(showStartOverlay = false, onAction = {}, endForExit = {}),
            onAction = {},
            onBackClick = {},
        )
    }
}
