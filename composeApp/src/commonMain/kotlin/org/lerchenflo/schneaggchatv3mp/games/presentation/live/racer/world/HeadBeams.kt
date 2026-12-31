package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LitThings
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** Higher than the lamps are, so that more light falls on the road than on the cars ahead. */
private const val BEAM_HEIGHT = 2.4f
private const val BEAM_AHEAD = 1.4f
private const val BEAM_REACH = 80f
private const val BEAM_ON_ROAD = 7000f
private const val FLASH_ON_ROAD = 16000f
private val BeamColor = Color(0xFFFFF0D0)

/** Farther away the light horn throws nothing on the road any more, in meters. */
internal const val FLASH_REACH = 130f

/** What a car throws on the road and on the cars ahead. [onVehicles]: as a share of the light on the road. */
internal class HeadBeams(stage: RunnerStage, daytime: Daytime, onVehicles: Float) {
    private val beams = if (daytime.hasBeams) stage.beams(BEAM_ON_ROAD, BEAM_REACH, onVehicles) else emptyList()
    private val flashBeams = stage.beams(FLASH_ON_ROAD, FLASH_REACH, onVehicles)

    /**
     * To a car whose middle is there, [y] above the road, and that points [turn] to the left, in radians. [pitch]: how far its nose points up from the level, null: along the road.
     * Keywords: headlights, beam, move, turn, car, light, pitch
     */
    fun moveTo(x: Float, z: Float, turn: Float = 0f, y: Float = 0f, pitch: Float? = null) {
        val height = y + BEAM_HEIGHT + tan(pitch ?: 0f) * BEAM_AHEAD
        (beams + flashBeams).forEach { it.moveTo(x - sin(turn) * BEAM_AHEAD, height, z - cos(turn) * BEAM_AHEAD, turn = turn, pitch = pitch ?: 0f, isLevel = pitch != null) }
    }

    fun switch(isOn: Boolean, isFlashing: Boolean = false) {
        beams.forEach { it.isShown = isOn }
        flashBeams.forEach { it.isShown = isFlashing }
    }
}

private fun RunnerStage.beams(strength: Float, reach: Float, onVehicles: Float): List<StageThing> = listOf(
    addBeam(LightColor(BeamColor, strength), reach, LitThings.ROAD),
    addBeam(LightColor(BeamColor, strength * onVehicles), reach, LitThings.VEHICLES),
)
