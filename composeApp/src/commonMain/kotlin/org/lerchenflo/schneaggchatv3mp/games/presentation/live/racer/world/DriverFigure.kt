package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Drive
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.SPIN_MS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LitThings
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleFigure
import kotlin.math.PI

private const val SPIN_SECONDS = SPIN_MS / 1000f
private const val BLINK_MILLIS = 110L

/** In meters. Two of them, or a car that stays there would change all the time. */
private const val NEAR_FROM = 25f
private const val NEAR_UNTIL = 29f

/** Higher than the lamps are, so that more light falls on the road than on the cars ahead. */
private const val BEAM_HEIGHT = 2.4f
private const val BEAM_AHEAD = 1.4f
private const val BEAM_REACH = 80f
private const val FLASH_REACH = 130f
private const val BEAM_ON_ROAD = 7000f
private const val FLASH_ON_ROAD = 16000f

/** As a share of the light on the road. */
private const val BEAM_ON_VEHICLES = 0.025f
private val BeamColor = Color(0xFFFFF0D0)

/** The car of somebody in the race. [isComputer]: it blinks when it changes the lane, nobody presses a button for that. */
internal class DriverFigure(stage: RunnerStage, private val car: VehicleFigure, private val daytime: Daytime, hasBeam: Boolean, isComputer: Boolean) {
    val motion = CarMotion()
    private val beams = if (hasBeam && daytime.hasBeams) stage.beams(BEAM_ON_ROAD, BEAM_REACH) else emptyList()
    private val flashBeams = if (hasBeam) stage.beams(FLASH_ON_ROAD, FLASH_REACH) else emptyList()
    private val laneChange = if (isComputer) LaneChangeSignal() else null
    private var wreck: Wreck? = null
    private var spun = SPIN_SECONDS
    private var wasSpinning = false
    private var place: Double? = null

    var flashedAt: Long? = null
    var x = 0f
        private set
    var y = 0f
        private set
    var z = 0f
        private set

    /** [distance]: from whoever the camera follows, in meters. */
    fun detailFor(distance: Float) {
        car.isNear = distance < if (car.isNear) NEAR_UNTIL else NEAR_FROM
    }

    fun show(drive: Drive, now: Long, seconds: Float) {
        val state = drive.state
        val driven = (state.place - (place ?: state.place)).toFloat()
        place = state.place
        drive.outAt?.let { outAt -> return showWreck(wreck ?: Wreck(state, isOver = now - outAt > FLIGHT_SECONDS * 1000).also { wreck = it }, seconds) }
        motion.follow(state, seconds)
        x = state.x.toFloat()
        z = toWorldZ(state.place)
        val turn = state.turn + spinAngle(drive.isSpinning(now), seconds)
        car.moveTo(x, z, turn = turn, pitch = motion.pitch, roll = motion.roll, driven = driven.coerceAtLeast(0f))
        val isFlashing = isFlashing(now, flashedAt)
        val litSide = laneChange?.litSide(state.sideways, now) ?: 0
        car.switch(daytime.lights(isBraking = drive.controls.hasBrake, isFlashing = isFlashing, isLeftOn = litSide < 0, isRightOn = litSide > 0))
        // Blinks as long as a second crash is not counted
        car.isShown = !drive.isProtected(now) || now / BLINK_MILLIS % 2 == 0L
        (beams + flashBeams).forEach { it.moveTo(x, BEAM_HEIGHT, z - BEAM_AHEAD, turn = turn) }
        switchBeams(isOn = true, isFlashing)
    }

    private fun switchBeams(isOn: Boolean, isFlashing: Boolean = false) {
        beams.forEach { it.isShown = isOn }
        flashBeams.forEach { it.isShown = isFlashing }
    }

    fun showTo(eye: Point3, watchedZ: Float) {
        if (wreck == null) car.showTo(eye, watchedZ)
    }

    private fun showWreck(wreck: Wreck, seconds: Float) {
        wreck.follow(seconds)
        x = wreck.x
        y = wreck.y
        z = wreck.z
        car.moveTo(x, z, y = y, turn = wreck.turn, roll = wreck.roll)
        car.isShown = true
        switchBeams(isOn = false)
    }

    /** Once around, first fast and then slower. */
    private fun spinAngle(isSpinning: Boolean, seconds: Float): Float {
        if (isSpinning && !wasSpinning) spun = 0f
        wasSpinning = isSpinning
        spun = minOf(spun + seconds, SPIN_SECONDS)
        val share = spun / SPIN_SECONDS
        return share * (2 - share) * 2 * PI.toFloat()
    }

    fun hide() {
        car.isShown = false
        switchBeams(isOn = false)
    }
}

private fun RunnerStage.beams(strength: Float, reach: Float): List<StageThing> = listOf(
    addBeam(LightColor(BeamColor, strength), reach, LitThings.ROAD),
    addBeam(LightColor(BeamColor, strength * BEAM_ON_VEHICLES), reach, LitThings.VEHICLES),
)
