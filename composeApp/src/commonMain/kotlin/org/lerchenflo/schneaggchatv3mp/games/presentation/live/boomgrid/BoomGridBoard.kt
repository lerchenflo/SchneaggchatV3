package org.lerchenflo.schneaggchatv3mp.games.presentation.live.boomgrid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomChoice
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomReveal
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomStep
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar

/** What the screen shows of a reveal, one after the other. */
internal enum class BoomStage { MOVING, EXPLODING, FALLING, DONE }

private const val MOVE_MILLIS = 600
private const val MOVING_MILLIS = 800L
private const val FUSE_MILLIS = 450
private const val BLAST_MILLIS = 650
private const val EXPLODING_MILLIS = 1_300L
private const val FALL_MILLIS = 700

private val TILE_GAP = 4.dp
private const val AVATAR_SHARE = 0.72f
private const val SPARKS = 8

/** Null while the turn runs. */
@Composable
internal fun rememberBoomStage(reveal: BoomReveal?): BoomStage? = key(reveal) {
    produceState(initialValue = if (reveal == null) null else BoomStage.MOVING) {
        if (reveal == null) return@produceState
        delay(MOVING_MILLIS)
        value = BoomStage.EXPLODING
        delay(EXPLODING_MILLIS)
        if (reveal.isRingFalling) value = BoomStage.FALLING
        delay(FALL_MILLIS.toLong())
        value = BoomStage.DONE
    }.value
}

/** The grid with everybody on it; after the turn the moves, the bombs and the falling ring. */
@Composable
internal fun BoomGridBoard(state: BoomGridState, round: BoomRound, stage: BoomStage?, onTileClick: (Int) -> Unit, modifier: Modifier = Modifier) {
    val reveal = state.match?.reveal
    BoxWithConstraints(modifier = modifier.aspectRatio(1f).fillMaxSize()) {
        val tileSize = maxWidth / round.gridSize
        round.tiles.forEach { tile ->
            // A tile keeps its own fall when others are gone, or are back in the next round
            key(tile) {
                Tile(state = state, round = round, tile = tile, stage = stage, onClick = { onTileClick(tile) }, modifier = Modifier.onTile(tile, round, tileSize))
            }
        }
        val alivePlayers = state.match?.players.orEmpty().filter { it.isAlive }
        alivePlayers.forEach { player ->
            key(player.userId) {
                PlayerOnGrid(
                    round = round,
                    player = player,
                    user = state.users[player.userId],
                    isOwn = player.userId == state.ownUserId,
                    chosenMove = state.choice?.move?.takeIf { player.userId == state.ownUserId },
                    reveal = reveal,
                    stage = stage,
                    tileSize = tileSize,
                )
            }
        }
        state.choice?.takeIf { reveal == null }?.bomb?.let { tile ->
            val isOccupied = tile == state.choice?.move || alivePlayers.any { it.tile == tile }
            OwnBomb(isOccupied = isOccupied, tileSize = tileSize, modifier = Modifier.onTile(tile, round, tileSize))
        }
        if (stage == BoomStage.EXPLODING) {
            // Several bombs on one tile are one big one
            reveal?.bombs.orEmpty().map { it.tile }.distinct().forEach { Explosion(modifier = Modifier.onTile(it, round, tileSize)) }
        }
    }
}

private fun Modifier.onTile(tile: Int, round: BoomRound, tileSize: Dp): Modifier =
    offset(x = tileSize * round.columnOf(tile), y = tileSize * round.rowOf(tile)).size(tileSize)

@Composable
private fun Tile(state: BoomGridState, round: BoomRound, tile: Int, stage: BoomStage?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val isLoose = round.isRingFalling && round.ringOf(tile) == round.rings
    val isGone = state.match?.reveal?.isRingFalling == true && isLoose && (stage == BoomStage.FALLING || stage == BoomStage.DONE)
    val fall by animateFloatAsState(if (isGone) 1f else 0f, tween(FALL_MILLIS))
    val isReachable = tile in state.reachableTiles
    val shape = RoundedCornerShape(10.dp)
    val color = when {
        isLoose -> lerp(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.error, looseTint())
        isReachable -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    Box(
        modifier = modifier
            .padding(TILE_GAP / 2)
            .graphicsLayer {
                scaleX = 1f - 0.7f * fall
                scaleY = 1f - 0.7f * fall
                rotationZ = fall * if (tile % 2 == 0) 40f else -40f
                alpha = 1f - fall
            }
            .clip(shape)
            .background(color)
            .then(if (isReachable) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .clickable(enabled = state.canChoose, onClick = onClick),
    )
}

/** The ring that falls next pulses. */
@Composable
private fun looseTint(): Float {
    val tint by rememberInfiniteTransition().animateFloat(
        initialValue = 0.15f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
    )
    return tint
}

@Composable
private fun PlayerOnGrid(
    round: BoomRound,
    player: BoomPlayer,
    user: UserIdentity?,
    isOwn: Boolean,
    chosenMove: Int?,
    reveal: BoomReveal?,
    stage: BoomStage?,
    tileSize: Dp,
) {
    val step = reveal?.steps?.find { it.userId == player.userId }
    val isOut = when (stage) {
        null, BoomStage.MOVING -> false
        BoomStage.EXPLODING -> player.userId in reveal?.hitUserIds.orEmpty()
        BoomStage.FALLING, BoomStage.DONE -> player.userId in reveal?.outUserIds.orEmpty()
    }
    val fade by animateFloatAsState(if (isOut) 0f else 1f, tween(durationMillis = 400, delayMillis = if (stage == BoomStage.EXPLODING) FUSE_MILLIS else 0))
    val way = rememberWay(step, reveal)
    val avatarSize = tileSize * AVATAR_SHARE
    // Where the own player goes, only for the own eyes
    if (chosenMove != null && reveal == null) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.onTile(chosenMove, round, tileSize)) {
            LiveAvatar(user = user, size = avatarSize, modifier = Modifier.alpha(0.5f))
        }
    }
    val from = step?.from ?: player.tile
    val target = step?.target ?: from
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .onTile(from, round, tileSize)
            .graphicsLayer {
                translationX = (round.columnOf(target) - round.columnOf(from)) * size.width * way.value
                translationY = (round.rowOf(target) - round.rowOf(from)) * size.height * way.value
                scaleX = 0.5f + 0.5f * fade
                scaleY = scaleX
                alpha = fade
            },
    ) {
        LiveAvatar(
            user = user,
            size = avatarSize,
            modifier = if (isOwn) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier,
        )
    }
}

/** How far a player is on the way to the target: 1 is there. Who bounces turns around halfway. */
@Composable
private fun rememberWay(step: BoomStep?, reveal: BoomReveal?): Animatable<Float, *> {
    val way = remember(reveal) { Animatable(0f) }
    LaunchedEffect(step) {
        if (step == null) return@LaunchedEffect
        if (step.isBounced) {
            way.animateTo(0.5f, tween(MOVE_MILLIS / 2, easing = LinearEasing))
            way.animateTo(0f, tween(MOVE_MILLIS / 2, easing = FastOutSlowInEasing))
        } else {
            way.animateTo(1f, tween(MOVE_MILLIS, easing = FastOutSlowInEasing))
        }
    }
    return way
}

/** The bomb swells, then the blast fills the tile and is gone. */
@Composable
private fun Explosion(modifier: Modifier = Modifier) {
    val fuse = remember { Animatable(0f) }
    val blast = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        fuse.animateTo(1f, tween(FUSE_MILLIS))
        blast.animateTo(1f, tween(BLAST_MILLIS))
    }
    val hot = MaterialTheme.colorScheme.error
    val bright = MaterialTheme.colorScheme.errorContainer
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        if (blast.value == 0f) {
            BombPicture(
                modifier = Modifier.fillMaxSize(0.6f).graphicsLayer {
                    scaleX = 0.4f + 0.8f * fuse.value
                    scaleY = scaleX
                },
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val progress = blast.value
            if (progress == 0f) return@Canvas
            val radius = size.minDimension * 0.75f * progress
            drawCircle(hot.copy(alpha = 1f - progress), radius)
            drawCircle(bright.copy(alpha = 1f - progress), radius * 0.6f)
            repeat(SPARKS) { index ->
                drawSpark(angle = index * 2 * PI.toFloat() / SPARKS, from = radius * 0.8f, to = radius * 1.15f, color = hot.copy(alpha = 1f - progress))
            }
        }
    }
}

private fun DrawScope.drawSpark(angle: Float, from: Float, to: Float, color: Color) {
    val direction = Offset(cos(angle), sin(angle))
    drawLine(color, center + direction * from, center + direction * to, strokeWidth = size.minDimension * 0.06f, cap = StrokeCap.Round)
}

/** Where the own bomb goes. [isOccupied]: small in the corner, so the player on the tile can still be recognized. */
@Composable
private fun OwnBomb(isOccupied: Boolean, tileSize: Dp, modifier: Modifier = Modifier) {
    if (!isOccupied) {
        BombPicture(modifier = modifier.padding(tileSize * 0.2f))
        return
    }
    Box(contentAlignment = Alignment.BottomEnd, modifier = modifier) {
        BombPicture(
            modifier = Modifier
                .size(tileSize * 0.5f)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .padding(tileSize * 0.07f),
        )
    }
}

/** A round bomb with a burning fuse. */
@Composable
internal fun BombPicture(modifier: Modifier = Modifier) {
    val body = MaterialTheme.colorScheme.onSurface
    val shine = MaterialTheme.colorScheme.surface
    val spark = MaterialTheme.colorScheme.error
    Canvas(modifier = modifier) {
        val unit = size.minDimension
        val middle = Offset(size.width * 0.44f, size.height * 0.6f)
        val fuseEnd = Offset(size.width * 0.84f, size.height * 0.16f)
        drawLine(body, middle, fuseEnd, strokeWidth = unit * 0.09f, cap = StrokeCap.Round)
        drawCircle(body, unit * 0.36f, middle)
        drawCircle(shine.copy(alpha = 0.6f), unit * 0.08f, middle - Offset(unit * 0.13f, unit * 0.13f))
        drawCircle(spark, unit * 0.12f, fuseEnd)
    }
}

@Preview
@Composable
private fun BoomGridBoardPreview() {
    val state = previewBoomGridState()
    SchneaggchatTheme { state.match?.round?.let { BoomGridBoard(state = state, round = it, stage = null, onTileClick = {}) } }
}

@Preview
@Composable
private fun OwnBombOnPlayerPreview() {
    val state = previewBoomGridState()
    SchneaggchatTheme {
        state.match?.round?.let {
            BoomGridBoard(state = state.copy(sentChoice = BoomChoice(round = it.number, turn = it.turn, bomb = 21)), round = it, stage = null, onTileClick = {})
        }
    }
}

@Preview
@Composable
private fun BombPicturePreview() {
    SchneaggchatTheme { BombPicture(modifier = Modifier.size(48.dp)) }
}
