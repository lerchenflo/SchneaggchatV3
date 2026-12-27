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

    /** In a tunnel: as bright as its color, whatever the sun does. */
    INSIDE,
    ;

    /** Kept in the alpha of a corner. */
    val mark: Float get() = ordinal / 15f
}

/** How strongly the lights of a vehicle shine, 1 is as bright as white paper in the sun. */
internal data class VehicleLights(val front: Float, val rear: Float, val left: Float, val right: Float, val isBraking: Boolean = false) {
    val isLeftOn: Boolean get() = left > 1f
    val isRightOn: Boolean get() = right > 1f

    companion object {
        val Off = VehicleLights(front = 0.5f, rear = 0.25f, left = 0.3f, right = 0.3f)
    }
}

internal fun MaterialInstance.switchLights(lights: VehicleLights) = setParameter("lights", lights.front, lights.rear, lights.left, lights.right)
