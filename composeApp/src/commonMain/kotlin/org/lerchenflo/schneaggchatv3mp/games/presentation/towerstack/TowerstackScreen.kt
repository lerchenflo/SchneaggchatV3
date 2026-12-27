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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.BlockArea
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.CutPiece
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.SNAIL_JUMP_MS
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.SlideAxis
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.SlidingBlock
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.SnailJump
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.TowerstackGame
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameHud
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameRun
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameRunOverlays
import org.lerchenflo.schneaggchatv3mp.games.presentation.rememberGameRun
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_stack_tower
import schneaggchatv3mp.composeapp.generated.resources.games_tower_stack_instructions
import schneaggchatv3mp.composeapp.generated.resources.games_tower_stack_tap_to_place
import schneaggchatv3mp.composeapp.generated.resources.icon_schneagg_alternative

/** Jump-off trajectory in game units per second: forward in driving direction, up, then gravity. */
private const val JUMP_SPEED_ALONG = 90f
private const val JUMP_SPEED_UP = 230f
private const val JUMP_GRAVITY = 900f
/** Nose tilt over the jump: slightly up at take-off, nose down while falling. */
private const val JUMP_TILT_START_DEG = -15f
private const val JUMP_TILT_END_DEG = 40f
/** Fraction of the jump after which the falling schneagg fades out. */
private const val JUMP_FADE_START = 0.6f

@Composable
fun TowerstackRoot(
    onBackClick: () -> Unit,
) {
    val viewModel = koinViewModel<TowerstackViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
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
            onBackClick = onBackClick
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
    val towerFall = rememberFall(cause = game.isOver.takeIf { it })
    val climbed by animateFloatAsState(
        targetValue = game.blocks.size * TOWER_BLOCK_HEIGHT,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "towerClimbed",
    )

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        TowerCanvas(game = game, fallenSeconds = towerFall.value * FALL_MILLIS / 1000, climbed = climbed)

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
    val snail = imageResource(Res.drawable.icon_schneagg_alternative)
    val colors = MaterialTheme.colorScheme
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 64.dp)
            // A schneagg that jumped off falls out of the play area, not over the HUD
            .clipToBounds()
    ) {
        if (game.blocks.isEmpty()) return@Canvas
        val view = towerView(climbed)
        // Their time stands still when the game is over
        val cutPieces = if (game.isOver) emptyList() else game.cutPieces
        val (cutBehind, cutInFront) = cutPieces.partition { isBehind(it.area, game.blocks[it.level], it.axis) }
        drawTowerPlate(view, colors.surfaceContainerHighest)
        cutBehind.forEach { drawCut(it, game, view) }
        game.blocks.forEachIndexed { level, area ->
            // The lowest one stands on the ground
            drawTumblingBlock(view, area, level, towerColor(level), seconds = if (level > 0) fallenSeconds else 0f)
        }
        cutInFront.forEach { drawCut(it, game, view) }
        game.moving?.let { bar ->
            val level = game.blocks.size
            drawTumblingBlock(view, bar.area, level, if (game.isOver) colors.error else towerColor(level), fallenSeconds)
            // Without its bar it would hang in the air
            if (!game.isOver) {
                drawRidingSnail(view, snail, bar.area, level, bar.axis, isHeadingBack = bar.direction < 0f, color = towerColor(level), outline = colors.background)
            }
        }
        if (!game.isOver) game.snailJumps.forEach { drawJump(it, elapsedMillis = game.elapsedMillis, view = view, snail = snail, outline = colors.background) }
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

/** A schneagg that hopped off its placed bar flies on in the direction of the bar and falls. */
private fun DrawScope.drawJump(jump: SnailJump, elapsedMillis: Long, view: TowerView, snail: ImageBitmap, outline: Color) {
    val share = (elapsedMillis - jump.atElapsedMillis) / SNAIL_JUMP_MS.toFloat()
    if (share < 0f || share >= 1f) return
    val seconds = share * SNAIL_JUMP_MS / 1000f
    val alpha = ((1f - share) / (1f - JUMP_FADE_START)).coerceIn(0f, 1f)
    val direction = jump.from.direction
    // The nose goes down toward the side it looks at in the picture
    val screenDirection = if (jump.from.axis == SlideAxis.X) direction else -direction
    drawRidingSnail(
        view = view,
        image = snail,
        area = jump.from.area,
        level = jump.level,
        axis = jump.from.axis,
        isHeadingBack = direction < 0f,
        color = towerColor(jump.level).copy(alpha = alpha),
        outline = outline.copy(alpha = alpha),
        along = direction * JUMP_SPEED_ALONG * seconds,
        up = JUMP_SPEED_UP * seconds - 0.5f * JUMP_GRAVITY * seconds * seconds,
        tiltDeg = screenDirection * (JUMP_TILT_START_DEG + (JUMP_TILT_END_DEG - JUMP_TILT_START_DEG) * share),
    )
}

/** Mid-run state: four placed bars, the fifth coming back along z with its schneagg, one schneagg mid-jump and a piece that was cut off. */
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
            snailJumps = listOf(SnailJump(from = SlidingBlock(last, SlideAxis.X), level = 3, atElapsedMillis = elapsedMillis - 300L)),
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
