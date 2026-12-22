package org.lerchenflo.schneaggchatv3mp.games.presentation.oddoneout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.ODDONEOUT_STARTING_LIVES
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddOneOutEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddOneOutGame
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddTileVariant
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.TilePalette
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameHud
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameRun
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameRunOverlays
import org.lerchenflo.schneaggchatv3mp.games.presentation.rememberGameRun
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_instructions
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_lives_remaining
import schneaggchatv3mp.composeapp.generated.resources.games_oddoneout_title
import kotlin.random.Random

@Composable
fun OddOneOutScreenRoot(
    onBackClick: () -> Unit,
) {
    val viewmodel = koinViewModel<OddOneOutViewmodel>()
    val state by viewmodel.state.collectAsStateWithLifecycle()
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
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            if (game != null) {
                RoundCountdown(game)

                OddOneOutBoard(
                    game = game,
                    onAction = onAction,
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

private val TILE_COLORS = mapOf(
    TilePalette.A to Color(0xFFEF5350), // red
    TilePalette.B to Color(0xFF42A5F5), // blue
    TilePalette.C to Color(0xFF66BB6A), // green
    TilePalette.D to Color(0xFFFFCA28), // yellow
    TilePalette.E to Color(0xFFAB47BC), // purple
)

@Composable
private fun OddOneOutBoard(
    game: OddOneOutGame,
    onAction: (OddOneOutAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .fillMaxSize()
            .pointerInput(game.gridSize, game.round) {
                detectTapGestures(
                    onTap = { offset ->
                        cellIndexAt(offset, size, game.gridSize)?.let {
                            onAction(OddOneOutAction.OnTileTapped(it))
                        }
                    }
                )
            }
    ) {
        val gridSize = game.gridSize
        val tilePx = size.width / gridSize
        val gap = tilePx * 0.08f
        val baseCornerPx = tilePx * 0.16f
        val oddCornerPx = (tilePx * (0.16f + 0.65f * game.oddDelta)).coerceAtMost(tilePx / 2f)
        val baseColor = TILE_COLORS.getValue(game.tiles.first().palette)

        game.tiles.forEachIndexed { index, tile ->
            val row = index / gridSize
            val col = index % gridSize

            val tileColor = if (tile.isOdd && game.variant == OddTileVariant.COLOR) {
                lerp(baseColor, if (game.oddLighten) Color.White else Color.Black, game.oddDelta)
            } else {
                baseColor
            }
            val corner = if (tile.isOdd && game.variant == OddTileVariant.SHAPE) oddCornerPx else baseCornerPx

            drawRoundRect(
                color = tileColor,
                topLeft = Offset(col * tilePx + gap, row * tilePx + gap),
                size = Size(tilePx - 2 * gap, tilePx - 2 * gap),
                cornerRadius = CornerRadius(corner, corner),
            )

            if (index == game.wrongIndex) {
                drawRoundRect(
                    color = colors.error,
                    topLeft = Offset(col * tilePx + gap, row * tilePx + gap),
                    size = Size(tilePx - 2 * gap, tilePx - 2 * gap),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = tilePx * 0.08f, cap = StrokeCap.Round),
                )
            }

            if (index == game.correctHighlightIndex) {
                drawRoundRect(
                    color = Color(0xFF4CAF50),
                    topLeft = Offset(col * tilePx + gap, row * tilePx + gap),
                    size = Size(tilePx - 2 * gap, tilePx - 2 * gap),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = tilePx * 0.08f, cap = StrokeCap.Round),
                )
            }
        }
    }
}

private fun cellIndexAt(offset: Offset, size: IntSize, gridSize: Int): Int? {
    val tilePx = size.width.toFloat() / gridSize
    if (tilePx <= 0f) return null
    val col = (offset.x / tilePx).toInt()
    val row = (offset.y / tilePx).toInt()
    if (row !in 0 until gridSize || col !in 0 until gridSize) return null
    return row * gridSize + col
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
