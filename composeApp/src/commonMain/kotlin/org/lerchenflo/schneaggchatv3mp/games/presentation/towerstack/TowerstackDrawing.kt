package org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

// Schneagg, colors and falling of the tower, for the game alone and online. The blocks are in TowerView

/** The silhouette sits vertically centered in its square image; its underside is this far down. */
private const val SNAIL_FOOT_FRACTION = 0.785f
/** The background-colored halo that separates the schneagg from the same-colored bar under it. */
private const val SNAIL_OUTLINE_SCALE = 1.1f

internal const val FALL_MILLIS = 1_800

private const val FIRST_HUE = 195f
private const val HUE_STEP = 17f

/** Runs from 0 to 1 once for every new [cause] in [FALL_MILLIS]. */
@Composable
internal fun rememberFall(cause: Any?): Animatable<Float, *> {
    val fall = remember(cause) { Animatable(0f) }
    LaunchedEffect(cause) { if (cause != null) fall.animateTo(1f, tween(FALL_MILLIS, easing = LinearEasing)) }
    return fall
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

/** Goes around the color circle in small steps the higher the tower gets. */
internal fun towerColor(level: Int): Color = Color.hsl((FIRST_HUE + level * HUE_STEP) % 360f, saturation = 0.68f, lightness = 0.56f)
