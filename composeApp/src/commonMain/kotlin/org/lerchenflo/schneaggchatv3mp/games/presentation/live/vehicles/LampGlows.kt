package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.VehicleLights
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape

/** Redder and darker than the lens: bright light turns yellow or pink in the picture. */
private val IndicatorGlow = Color(0xFFFF5A00)
private val BrakeGlow = Color(0xFFC00000)

/** Radius of a glow for each meter to who sees it. */
private const val INDICATOR_PER_METER = 0.018f
private const val SMALLEST_INDICATOR = 0.24f
private const val BIGGEST_INDICATOR = 2f
private const val BRAKE_PER_METER = 0.013f
private const val SMALLEST_BRAKE = 0.24f
private const val BIGGEST_BRAKE = 1.4f

/** Of the lamps on the right side, the left ones are opposite. Null where the vehicle has no such lamp: a motorcycle has no indicators, and its brake light is in the middle. */
internal class LampPlaces(body: MeshShape) {
    private val indicators = body.cornersWith(Finish.RIGHT_INDICATOR)

    /** A trailer has none. */
    val frontIndicator: Point3? = indicators.minByOrNull { it.z }?.takeIf { it.z < 0f }
    val rearIndicator: Point3? = indicators.maxByOrNull { it.z }

    val brakeLight: Point3? = body.cornersWith(Finish.REAR_LIGHT).filter { rearIndicator == null || it.x > rearIndicator.x / 2 && it.z > rearIndicator.z - 1f }.middle()

    /**
     * Null when there are none.
     * Keywords: middle, center, average, points, lamp
     */
    private fun List<Point3>.middle(): Point3? = if (isEmpty()) null else fold(Point3.Zero, Point3::plus) * (1f / size)
}

/** Balls of light, thick in the middle and nothing at their edge. */
internal fun indicatorGlowShape(): MeshShape = glowShape(IndicatorGlow)
internal fun brakeGlowShape(): MeshShape = glowShape(BrakeGlow)

private fun glowShape(color: Color): MeshShape = meshShape {
    ellipsoid(Point3.Zero, Point3(1f, 1f, 1f), color, rings = 8, sides = 14, glow = Finish.LEFT_INDICATOR.mark)
}

/** The light around the lit indicators and brake lights of a vehicle, so that one sees them by day and from far away. */
internal class LampGlows(private val stage: RunnerStage, private val model: VehicleModel, private val body: StageThing) {
    private inner class Pair(val left: StageThing, val right: StageThing) {
        fun show(isLeftLit: Boolean, isRightLit: Boolean, lamp: Point3?, radius: Float) {
            if (lamp == null) return hide()
            val isLeftOn = isLeftLit && !dents.breakLampAt(lamp.copy(x = -lamp.x))
            val isRightOn = isRightLit && !dents.breakLampAt(lamp)
            left.isShown = isLeftOn
            right.isShown = isRightOn
            if (isLeftOn) left.moveTo(-lamp.x, lamp.y, lamp.z, scaleX = radius)
            if (isRightOn) right.moveTo(lamp.x, lamp.y, lamp.z, scaleX = radius)
        }

        private fun hide() {
            left.isShown = false
            right.isShown = false
        }
    }

    private var dents = emptyList<Dent>()
    private val indicators = pairOf(model.indicatorGlow)
    private val brakeLights = pairOf(model.brakeGlow)

    private fun pairOf(mesh: StageMesh) = Pair(glow(mesh), glow(mesh))

    private fun glow(mesh: StageMesh) = stage.add(mesh, stage.glass, castsShadow = false).also { it.attachTo(body) }

    /** Lamps inside of these [dents] stay dark. */
    fun breakLamps(dents: List<Dent>) {
        this.dents = dents
    }

    /** As big in the picture from [distance] as from nearby, and at the end of the vehicle that is seen. */
    fun show(lights: VehicleLights, distance: Float, isSeenFromBehind: Boolean) {
        val places = model.lamps
        indicators.show(
            lights.isLeftOn, lights.isRightOn,
            lamp = if (isSeenFromBehind) places.rearIndicator else places.frontIndicator,
            radius = (distance * INDICATOR_PER_METER).coerceIn(SMALLEST_INDICATOR, BIGGEST_INDICATOR),
        )
        val isBrakeSeen = lights.isBraking && isSeenFromBehind
        brakeLights.show(isBrakeSeen, isBrakeSeen, places.brakeLight, radius = (distance * BRAKE_PER_METER).coerceIn(SMALLEST_BRAKE, BIGGEST_BRAKE))
    }

    fun hide() = show(VehicleLights.Off, distance = 0f, isSeenFromBehind = false)
}
