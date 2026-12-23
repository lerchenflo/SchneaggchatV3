package org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import org.lerchenflo.schneaggchatv3mp.games.domain.towerstack.Platform

// Bars and schneagg of the tower, for the game alone and online

/** The silhouette sits vertically centered in its square image; its underside is this far down. */
private const val SNAIL_FOOT_FRACTION = 0.785f
/** The background-colored halo that separates the schneagg from the same-colored bar under it. */
private const val SNAIL_OUTLINE_SCALE = 1.1f

private const val FALL_GRAVITY = 550f
private const val FALL_MILLIS = 1_800

/** How far the bars of a falling tower fly to the side, the upper ones further. */
private const val FALL_SPREAD = 26f
private const val FALL_SPIN_DEGREES = 25f

/** Runs from 0 to 1 once for every new [cause], for [drawFallingPlatform]. */
@Composable
internal fun rememberFall(cause: Any?): Animatable<Float, *> {
    val fall = remember(cause) { Animatable(0f) }
    LaunchedEffect(cause) { if (cause != null) fall.animateTo(1f, tween(FALL_MILLIS, easing = LinearEasing)) }
    return fall
}

/** [fall] 0: at its place, 1: gone. [index]: how high in the tower. */
internal fun DrawScope.drawFallingPlatform(
    platform: Platform,
    index: Int,
    fall: Float,
    color: Color,
    scaleX: Float,
    scaleY: Float,
    cameraOffsetY: Float = 0f,
) {
    val seconds = fall * FALL_MILLIS / 1000
    val side = if (index % 2 == 0) 1 else -1
    val fallen = platform.copy(
        x = platform.x + side * FALL_SPREAD * seconds * (1 + index % 5),
        y = platform.y + 0.5f * FALL_GRAVITY * seconds * seconds,
    )
    val pivot = Offset((fallen.x + fallen.width / 2) * scaleX, (fallen.y + cameraOffsetY) * scaleY)
    rotate(degrees = side * FALL_SPIN_DEGREES * fall * (1 + index % 3), pivot = pivot) {
        drawRoundedPlatform(fallen, color, scaleX, scaleY, cameraOffsetY)
    }
}

internal fun DrawScope.drawRoundedPlatform(
    platform: Platform,
    color: Color,
    scaleX: Float,
    scaleY: Float,
    cameraOffsetY: Float = 0f
) {
    val scaledX = platform.x * scaleX
    val scaledY = (platform.y + cameraOffsetY) * scaleY
    val scaledWidth = platform.width * scaleX
    val scaledHeight = maxOf(platform.height * scaleY, 4f) // Minimum thickness for visibility
    
    drawRoundRect(
        color = color,
        topLeft = Offset(scaledX, scaledY),
        size = Size(scaledWidth, scaledHeight),
        cornerRadius = CornerRadius(scaledHeight / 2f) // Rounded corners based on thickness
    )
}

/**
 * Draws the schneagg sprite (which faces right) with its underside at [footY], centered on
 * [centerX]. [facingLeft] mirrors it so it always looks in driving direction; [tiltDeg] is
 * the nose tilt in that direction (positive = nose down).
 */
internal fun DrawScope.drawSnail(
    image: ImageBitmap,
    centerX: Float,
    footY: Float,
    size: Float,
    facingLeft: Boolean,
    tiltDeg: Float,
    color: Color,
    outline: Color,
) {
    val pivot = Offset(size / 2f, size * SNAIL_FOOT_FRACTION)
    val outlineSize = size * SNAIL_OUTLINE_SCALE
    val outlineInset = ((size - outlineSize) / 2f).roundToInt()
    withTransform({
        translate(centerX - size / 2f, footY - size * SNAIL_FOOT_FRACTION)
        rotate(tiltDeg, pivot = pivot)
        if (facingLeft) scale(-1f, 1f, pivot = pivot)
    }) {
        drawImage(
            image = image,
            dstOffset = IntOffset(outlineInset, outlineInset),
            dstSize = IntSize(outlineSize.roundToInt(), outlineSize.roundToInt()),
            colorFilter = ColorFilter.tint(outline),
            filterQuality = FilterQuality.Medium,
        )
        drawImage(
            image = image,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.roundToInt(), size.roundToInt()),
            colorFilter = ColorFilter.tint(color),
            filterQuality = FilterQuality.Medium,
        )
    }
}

internal fun getRainbowColor(index: Int): Color {
    val colors = listOf(
        Color(0xFFFF0000), // Red
        Color(0xFFFF7F00), // Orange
        Color(0xFF00FF00), // Green
        Color(0xFF0000FF)  // Blue
    )
    return colors[index % colors.size]
}
