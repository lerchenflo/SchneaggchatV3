package org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameTrack
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.BlockArea
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.CutPiece
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.SlideAxis
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.SlidingBlock
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.TowerstackGame
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameHud
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameMusicButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameRun
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameRunOverlays
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayGameMusic
import org.lerchenflo.schneaggchatv3mp.games.presentation.rememberGameRun
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_stack_tower
import schneaggchatv3mp.composeapp.generated.resources.games_tower_stack_instructions
import schneaggchatv3mp.composeapp.generated.resources.games_tower_stack_tap_to_place

@Composable
fun TowerstackRoot(
    onBackClick: () -> Unit,
) {
    val viewModel = koinViewModel<TowerstackViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlayGameMusic(GameTrack.BLOCKS)
    val restoreChecked by viewModel.restoreChecked.collectAsStateWithLifecycle()

    TowerstackScreen(
        state = state,
        run = rememberGameRun(
            restoreChecked = restoreChecked,
            isStarted = state.isStarted,
            onAction = { viewModel.onAction(TowerstackAction.Common(it)) },
        ),
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
    )
}

@Composable
fun TowerstackScreen(
    state: TowerstackState,
    run: GameRun,
    onAction: (TowerstackAction) -> Unit,
    onBackClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        ActivityTitle(
            title = stringResource(Res.string.games_stack_tower),
            onBackClick = onBackClick,
            actions = { GameMusicButton() },
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .background(MaterialTheme.colorScheme.background)
                // The bar is placed the moment the finger touches down. A click would only fire on
                // release, and the bar keeps moving during the press, which reads as input lag.
                // Overlays and HUD buttons consume their own presses, so they never place a bar.
                // The ViewModel ignores the action while not started, paused or over.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown().consume()
                        onAction(TowerstackAction.PlacePlatform)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            GameContent(
                state = state,
                run = run,
                onExit = onBackClick,
            )
        }
    }
}

@Composable
private fun GameContent(
    state: TowerstackState,
    run: GameRun,
    onExit: () -> Unit,
) {
    val game = state.game
    val colors = MaterialTheme.colorScheme
    val towerFall = rememberFall(cause = game.isOver.takeIf { it }, millis = COLLAPSE_MILLIS)
    val climbed by animateFloatAsState(
        targetValue = game.blocks.size * TOWER_BLOCK_HEIGHT,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "towerClimbed",
    )

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        TowerCanvas(game = game, fallenSeconds = towerFall.value * COLLAPSE_MILLIS / 1000, climbed = climbed)

        // Unified time/points counter with stop button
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
            game = GameId.TOWERSTACK,
            title = stringResource(Res.string.games_stack_tower),
            explanation = stringResource(Res.string.games_tower_stack_instructions),
            isPaused = state.isPaused,
            // First the tower falls, then the result covers it
            isGameOver = game.isOver && towerFall.value >= 1f,
            finalScore = game.score.toLong(),
            finalTimeMillis = game.elapsedMillis,
            playedDifficulty = game.difficulty,
            onExit = onExit,
        )

        // Instructions for first move
        if (state.isRunning && game.score == 0) {
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = colors.secondaryContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Text(
                    text = stringResource(Res.string.games_tower_stack_tap_to_place),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun TowerCanvas(game: TowerstackGame, fallenSeconds: Float, climbed: Float) {
    val colors = MaterialTheme.colorScheme
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 64.dp)
            // What was cut off falls out of the play area, not over the HUD
            .clipToBounds()
    ) {
        if (game.blocks.isEmpty()) return@Canvas
        val view = towerView(climbed)
        // Their time stands still when the game is over
        val cutPieces = if (game.isOver) emptyList() else game.cutPieces
        val (cutBehind, cutInFront) = cutPieces.partition { isBehind(it.area, game.blocks[it.level], it.axis) }
        val missed = game.moving?.takeIf { game.isOver }
        val isMissedBehind = missed != null && isBehind(missed.area, game.blocks.last(), missed.axis)
        fun drawMissed(bar: SlidingBlock) = drawCutPiece(view, bar.area, game.blocks.last(), bar.axis, game.blocks.size, colors.error, fallenSeconds)
        if (missed != null && isMissedBehind) drawMissed(missed)
        drawTowerPlate(view, colors.surfaceContainerHighest)
        cutBehind.forEach { drawCut(it, game, view) }
        drawCollapsingTower(view, game.blocks, fallenSeconds, colorOf = ::towerColor)
        cutInFront.forEach { drawCut(it, game, view) }
        if (missed != null && !isMissedBehind) drawMissed(missed)
        game.moving?.takeIf { !game.isOver }?.let { drawTowerBlock(view, it.area, game.blocks.size, towerColor(game.blocks.size)) }
    }
}

private fun DrawScope.drawCut(piece: CutPiece, game: TowerstackGame, view: TowerView) = drawCutPiece(
    view = view,
    piece = piece.area,
    placed = game.blocks[piece.level],
    axis = piece.axis,
    level = piece.level,
    color = towerColor(piece.level),
    seconds = (game.elapsedMillis - piece.atElapsedMillis) / 1000f,
)

/** Mid-run state: four placed bars, the fifth coming back along z and a piece that was cut off. */
private fun previewTowerStackState(): TowerstackState {
    val elapsedMillis = 12_400L
    val last = BlockArea(x = 118f, z = 118f, width = 72f, depth = 60f)
    return TowerstackState(
        game = TowerstackGame(
            blocks = listOf(
                BlockArea.GROUND,
                BlockArea(x = 110f, z = 110f, width = 74f, depth = 80f),
                BlockArea(x = 110f, z = 118f, width = 74f, depth = 72f),
                last,
            ),
            moving = SlidingBlock(area = last.with(SlideAxis.Z, 200f), axis = SlideAxis.Z, direction = -1f),
            cutPieces = listOf(CutPiece(area = last.with(SlideAxis.X, 190f, 14f), axis = SlideAxis.X, level = 3, atElapsedMillis = elapsedMillis - 300L)),
            score = 3,
            elapsedMillis = elapsedMillis,
        ),
        isStarted = true,
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun TowerStackMidGamePreview() {
    SchneaggchatTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            GameContent(
                state = previewTowerStackState(),
                run = GameRun(showStartOverlay = false, onAction = {}, endForExit = {}),
                onExit = {},
            )
        }
    }
}
