package org.lerchenflo.schneaggchatv3mp.sharedUi.core

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val PIECE_COUNT = 90
private const val DURATION_MILLIS = 2600
private const val FADE_OUT_FRACTION = 0.3f

/** Where the burst starts, as a fraction of the area's width and height. */
private const val ORIGIN_X = 0.5f
private const val ORIGIN_Y = 0.4f

/** Speeds and gravity in area heights per second (squared), so the burst looks the same on every screen. */
private const val MIN_SPEED = 0.6f
private const val MAX_SPEED = 1.4f
private const val GRAVITY = 1.5f

/** Launch directions: upwards, fanned out between these angles (degrees, 0 = right, -90 = up). */
private const val MIN_ANGLE_DEGREES = -160f
private const val MAX_ANGLE_DEGREES = -20f

private val PIECE_WIDTH = 6.dp
private val PIECE_LENGTH = 11.dp

/**
 * One confetti burst over the area, fading out after [DURATION_MILLIS]; a new [key] fires it
 * again. Purely decorative: it has no semantics and lets every touch through.
 */
@Composable
fun ConfettiBurst(key: Any?, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val colors = remember(scheme) {
        listOf(scheme.primary, scheme.secondary, scheme.tertiary, scheme.error, scheme.inversePrimary)
    }
    val pieces = remember(key) { List(PIECE_COUNT) { randomPiece(colors.size) } }
    val progress = remember(key) { Animatable(0f) }
    val isRunning by remember(key) { derivedStateOf { progress.value < 1f } }

    LaunchedEffect(key) {
        progress.animateTo(1f, tween(DURATION_MILLIS, easing = LinearEasing))
    }

    if (!isRunning) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val seconds = progress.value * DURATION_MILLIS / 1000f
        val alpha = ((1f - progress.value) / FADE_OUT_FRACTION).coerceIn(0f, 1f)
        pieces.forEach { piece -> drawPiece(piece, seconds, alpha, colors[piece.colorIndex]) }
    }
}

private class ConfettiPiece(
    val velocityX: Float,
    val velocityY: Float,
    val spinDegreesPerSecond: Float,
    /** Varies the size a little so the pieces don't look stamped. */
    val scale: Float,
    val colorIndex: Int,
)

private fun randomPiece(colorCount: Int): ConfettiPiece {
    val angle = (MIN_ANGLE_DEGREES + Random.nextFloat() * (MAX_ANGLE_DEGREES - MIN_ANGLE_DEGREES)) * PI.toFloat() / 180f
    val speed = MIN_SPEED + Random.nextFloat() * (MAX_SPEED - MIN_SPEED)
    return ConfettiPiece(
        velocityX = cos(angle) * speed,
        velocityY = sin(angle) * speed,
        spinDegreesPerSecond = Random.nextFloat() * 720f - 360f,
        scale = 0.7f + Random.nextFloat() * 0.6f,
        colorIndex = Random.nextInt(colorCount),
    )
}

private fun DrawScope.drawPiece(piece: ConfettiPiece, seconds: Float, alpha: Float, color: Color) {
    val unit = size.height
    val center = Offset(
        x = size.width * ORIGIN_X + piece.velocityX * unit * seconds,
        y = size.height * ORIGIN_Y + piece.velocityY * unit * seconds + 0.5f * GRAVITY * unit * seconds * seconds,
    )
    val pieceSize = Size(PIECE_WIDTH.toPx() * piece.scale, PIECE_LENGTH.toPx() * piece.scale)
    rotate(degrees = piece.spinDegreesPerSecond * seconds, pivot = center) {
        drawRect(
            color = color,
            topLeft = center - Offset(pieceSize.width / 2, pieceSize.height / 2),
            size = pieceSize,
            alpha = alpha,
        )
    }
}
