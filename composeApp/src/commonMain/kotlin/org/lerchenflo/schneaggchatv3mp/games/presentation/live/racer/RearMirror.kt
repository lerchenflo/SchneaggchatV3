package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LANE_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.HudColors

private val MirrorSize = DpSize(190.dp, 46.dp)
private val SmallMirrorSize = DpSize(130.dp, 32.dp)

/** Where the road ends, as a part of the height. */
private const val HORIZON = 0.24f

/** A car this many meters behind is drawn half as big as one right behind. */
private const val HALF_SIZE_AT = 30.0

/** Of the height of the mirror, for a car right behind. */
private const val BIGGEST_CAR = 1.0f
private val SMALLEST_CAR = 6.dp

private const val TRAFFIC_LIGHT_ALPHA = 0.55f

/** The light horn shines far beyond the edge of the mirror. */
private val FLARE_FAR = 26.dp
private val FLARE_NEAR = 64.dp

/** Nothing but the lights of whoever is behind, on the side where they drive. No second picture of the world. [isSmall]: where the screen is low. */
@Composable
internal fun RearMirror(rearView: RearView, modifier: Modifier = Modifier, isSmall: Boolean = false) {
    Canvas(modifier = modifier.size(if (isSmall) SmallMirrorSize else MirrorSize)) {
        val cars = rearView.mirrored
        val glass = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(size.height * 0.4f))) }
        clipPath(glass) {
            drawRoad()
            cars.forEach { drawCar(it) }
        }
        drawPath(glass, HudColors.mirrorFrame, style = Stroke(2.dp.toPx()))
        cars.forEach { if (it.flare > 0f) drawFlare(it) }
    }
}

private fun DrawScope.drawRoad() {
    val horizon = size.height * HORIZON
    drawRect(HudColors.mirrorSky)
    drawRect(HudColors.mirrorRoad, topLeft = Offset(0f, horizon))
    for (lane in -1..1 step 2) {
        val begin = Offset(center.x + lane * size.width * 0.02f, horizon)
        drawLine(HudColors.mirrorFrame, begin, Offset(center.x + lane * size.width * 0.3f, size.height), strokeWidth = 1.dp.toPx(), alpha = 0.5f)
    }
}

/** 1 right behind, towards 0 far away. */
private val MirroredCar.nearness: Float get() = (HALF_SIZE_AT / (HALF_SIZE_AT + gap)).toFloat()

private fun DrawScope.widthOf(car: MirroredCar): Float =
    (size.height * BIGGEST_CAR * car.nearness * (car.width / CAR_WIDTH).toFloat()).coerceAtLeast(SMALLEST_CAR.toPx())

/** Where the car stands on the road. */
private fun DrawScope.footOf(car: MirroredCar): Offset {
    val laneStep = widthOf(car) / car.width.toFloat() * LANE_WIDTH.toFloat()
    val x = center.x + (car.sideways / LANE_WIDTH).toFloat() * laneStep
    val horizon = size.height * HORIZON
    return Offset(x, horizon + (size.height - horizon) * (0.25f + 0.75f * car.nearness))
}

private fun DrawScope.lampsOf(car: MirroredCar): List<Offset> {
    val foot = footOf(car)
    val width = widthOf(car)
    return listOf(-1, 1).map { Offset(foot.x + it * width * 0.36f, foot.y - width * 0.28f) }
}

private fun DrawScope.drawCar(car: MirroredCar) {
    val foot = footOf(car)
    val width = widthOf(car)
    val height = width * (car.height / car.width).toFloat()
    val color = car.color ?: HudColors.mirroredTraffic
    val corner = CornerRadius(width * 0.16f)
    drawRoundRect(color, Offset(foot.x - width * 0.4f, foot.y - height), Size(width * 0.8f, height), corner)
    drawRoundRect(HudColors.mirrorRoad, Offset(foot.x - width * 0.32f, foot.y - height * 0.9f), Size(width * 0.64f, height * 0.35f), corner)
    drawRoundRect(color, Offset(foot.x - width / 2, foot.y - width * 0.45f), Size(width, width * 0.4f), corner)
    val alpha = if (car.color == null) TRAFFIC_LIGHT_ALPHA else 1f
    lampsOf(car).forEach { drawLight(it, radius = maxOf(width * 0.3f, 3.dp.toPx()), alpha) }
}

private fun DrawScope.drawFlare(car: MirroredCar) {
    val radius = FLARE_FAR.toPx() + (FLARE_NEAR - FLARE_FAR).toPx() * car.nearness
    lampsOf(car).forEach { drawLight(it, radius, car.flare) }
}

private fun DrawScope.drawLight(place: Offset, radius: Float, alpha: Float) {
    val light = HudColors.headlight
    drawCircle(Brush.radialGradient(0f to light, 0.25f to light.copy(alpha = 0.75f), 1f to Color.Transparent, center = place, radius = radius), radius, place, alpha = alpha)
}
