package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.MaterialInstance

/** How a surface with a lacquer shines. The material (runner_lacquer.mat) knows them by their number. */
internal enum class Finish {
    /** Rubber, plastic, dark gaps. */
    DULL,

    /** In the color of the car. */
    PAINT,
    GLASS,
    CHROME,
    HEADLIGHT,
    REAR_LIGHT,
    LEFT_INDICATOR,
    RIGHT_INDICATOR,

    /** With grain, on the lanes of the race also with what many cars leave behind. */
    ASPHALT,
    GRASS,
    LEAVES,
    ;

    /** Kept in the alpha of a corner. */
    val mark: Float get() = ordinal / 10f
}

/** How strongly the lights of a vehicle shine, 1 is as bright as white paper in the sun. */
internal data class VehicleLights(val front: Float, val rear: Float, val left: Float, val right: Float) {
    /** Where an indicator is on: -1 left, 1 right, 0 nowhere. */
    val indicatorSide: Int get() = if (right > 1f) 1 else if (left > 1f) -1 else 0

    companion object {
        val Off = VehicleLights(front = 0.5f, rear = 0.25f, left = 0.3f, right = 0.3f)
    }
}

internal fun MaterialInstance.switchLights(lights: VehicleLights) = setParameter("lights", lights.front, lights.rear, lights.left, lights.right)
