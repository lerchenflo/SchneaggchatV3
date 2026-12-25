package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import kotlin.math.cos
import kotlin.math.sin

private const val MOST_ASIDE = 0.001f
private const val METERS_PER_CURVE = 150.0
private const val DOWN = -0.0009f
private const val MORE_DOWN = 0.0005f
private const val METERS_PER_HILL = 95.0

/** The road is straight for the rules; in the picture it leads through wide curves, over hilltops and through dips. */
internal class RoadCourse(private val stage: RunnerStage) {
    fun bend(distance: Double) {
        val inCurve = distance / METERS_PER_CURVE
        stage.bend(
            x = MOST_ASIDE * sin(inCurve).toFloat(),
            y = DOWN + MORE_DOWN * sin(distance / METERS_PER_HILL).toFloat(),
            heading = (-2 * MOST_ASIDE * METERS_PER_CURVE * cos(inCurve)).toFloat(),
        )
    }
}
