package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarBehind
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.HudColors
import kotlin.math.exp

/** Half a lane beside the own car, and the slack that keeps the glow from jumping to and fro at this border. */
private const val ASIDE_FROM = 1.75
private const val ASIDE_SLACK = 0.3

private const val GLOWS_MILLIS = 700L
private const val FADES_MILLIS = 700L

/** After this many seconds two thirds of a change are seen. */
private const val RISES_SECONDS = 0.05f
private const val SINKS_SECONDS = 0.15f

private const val GLOW_ALPHA = 0.95f

/** Of the height of the picture, and of its width for the glow in a corner. The road ahead stays free. */
private const val GLOW_HEIGHT = 0.45f
private const val CORNER_WIDTH = 0.5f
private const val CORNER_HEIGHT = 0.75f

private val PICTURE_SIZE = 52.dp

internal enum class GlowSide { LEFT, MIDDLE, RIGHT }

/** How the lights from behind shine on the lower edge of the picture: on the side where the other car is. Further flashes only prolong it. */
@Stable
internal class HornGlow {
    private class Flasher(val userId: String, var flashedAt: Long) {
        var side: GlowSide? = null
    }

    private val flashers = ArrayList<Flasher>()

    var left by mutableFloatStateOf(0f)
        private set
    var middle by mutableFloatStateOf(0f)
        private set
    var right by mutableFloatStateOf(0f)
        private set

    /** Whoever flashed last. Null: nobody any more. */
    var flasherId by mutableStateOf<String?>(null)
        private set
    var flasherSide by mutableStateOf(GlowSide.MIDDLE)
        private set

    /** True when this one didn't glow yet. */
    fun flash(userId: String, now: Long): Boolean {
        val known = flashers.find { it.userId == userId }
        if (known != null) known.flashedAt = now else flashers.add(Flasher(userId, now))
        return known == null
    }

    fun advance(cars: List<CarBehind>, now: Long, seconds: Float) {
        flashers.removeAll { flasher ->
            val car = cars.find { it.driver?.userId == flasher.userId }
            if (car != null) flasher.side = sideOf(car.sideways, before = flasher.side)
            car == null || now - flasher.flashedAt > GLOWS_MILLIS + FADES_MILLIS
        }
        left = left.towards(levelOf(GlowSide.LEFT, now), seconds)
        middle = middle.towards(levelOf(GlowSide.MIDDLE, now), seconds)
        right = right.towards(levelOf(GlowSide.RIGHT, now), seconds)
        val last = flashers.maxByOrNull { it.flashedAt }
        flasherId = last?.userId
        last?.side?.let { flasherSide = it }
    }

    private fun levelOf(side: GlowSide, now: Long): Float = flashers.filter { it.side == side }.maxOfOrNull { flasher ->
        1f - ((now - flasher.flashedAt - GLOWS_MILLIS) / FADES_MILLIS.toFloat()).coerceIn(0f, 1f)
    } ?: 0f

    private fun sideOf(sideways: Double, before: GlowSide?): GlowSide = when {
        sideways < -ASIDE_FROM + slack(before == GlowSide.LEFT) -> GlowSide.LEFT
        sideways > ASIDE_FROM - slack(before == GlowSide.RIGHT) -> GlowSide.RIGHT
        else -> GlowSide.MIDDLE
    }

    private fun slack(isAlreadyThere: Boolean): Double = if (isAlreadyThere) ASIDE_SLACK else -ASIDE_SLACK
}

private fun Float.towards(level: Float, seconds: Float): Float =
    level + (this - level) * exp(-seconds / if (level > this) RISES_SECONDS else SINKS_SECONDS)

/** Lies between the race and the buttons and takes no touch. */
@Composable
internal fun HornGlowPicture(glow: HornGlow, users: Map<String, UserIdentity>, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth > maxHeight
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLowerEdge(glow.middle)
            drawCorner(x = 0f, glow.left)
            drawCorner(x = size.width, glow.right)
        }
        GlowSide.entries.forEach { side ->
            AnimatedVisibility(
                visible = glow.flasherId != null && glow.flasherSide == side,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut(),
                modifier = Modifier.align(side.picturePlace(isWide)),
            ) {
                LiveAvatar(user = users[glow.flasherId], size = PICTURE_SIZE, modifier = Modifier.border(3.dp, HudColors.headlight, CircleShape).padding(3.dp))
            }
        }
    }
}

/** Beside the pedals and buttons, the own car and the road ahead. Straight behind and held upright only the sky is left, below the mirror. */
private fun GlowSide.picturePlace(isWide: Boolean): BiasAlignment = when (this) {
    GlowSide.LEFT -> if (isWide) BiasAlignment(-0.5f, 0f) else BiasAlignment(-0.94f, 0.12f)
    GlowSide.MIDDLE -> if (isWide) BiasAlignment(0f, 0.9f) else BiasAlignment(0f, -0.68f)
    GlowSide.RIGHT -> if (isWide) BiasAlignment(0.5f, 0f) else BiasAlignment(0.94f, 0.12f)
}

private fun DrawScope.drawLowerEdge(level: Float) {
    if (level <= 0f) return
    val top = size.height * (1 - GLOW_HEIGHT)
    drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.5f to glowColor(level * 0.4f), 1f to glowColor(level), startY = top, endY = size.height), topLeft = Offset(0f, top))
}

/** Brightest in the corner at [x], and further up along the side than along the lower edge. */
private fun DrawScope.drawCorner(x: Float, level: Float) {
    if (level <= 0f) return
    val corner = Offset(x, size.height)
    val radius = size.width * CORNER_WIDTH
    scale(scaleX = 1f, scaleY = size.height * CORNER_HEIGHT / radius, pivot = corner) {
        drawCircle(Brush.radialGradient(0f to glowColor(level), 0.5f to glowColor(level * 0.5f), 1f to Color.Transparent, center = corner, radius = radius), radius, corner)
    }
}

private fun glowColor(level: Float): Color = HudColors.headlight.copy(alpha = GLOW_ALPHA * level)
