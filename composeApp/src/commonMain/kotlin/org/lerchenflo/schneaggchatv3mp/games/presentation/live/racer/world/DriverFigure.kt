package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Drive
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.SPIN_MS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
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
private val BeamColor = Color(0xFFFFF0D0)

/** The car of somebody in the race. */
internal class DriverFigure(stage: RunnerStage, private val car: VehicleFigure, private val daytime: Daytime, hasBeam: Boolean) {
    val motion = CarMotion()
    private val beam = if (hasBeam && daytime.hasBeams) stage.addBeam(LightColor(BeamColor, 7000f), BEAM_REACH) else null
    private val flashBeam = if (hasBeam) stage.addBeam(LightColor(BeamColor, 16000f), FLASH_REACH) else null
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
        if (drive.outAt != null) return showWreck(wreck ?: Wreck(state).also { wreck = it }, seconds)
        motion.follow(state, seconds)
        x = state.x.toFloat()
        z = toWorldZ(state.place)
        val turn = state.turn + spinAngle(drive.isSpinning(now), seconds)
        car.moveTo(x, z, turn = turn, pitch = motion.pitch, roll = motion.roll, driven = driven.coerceAtLeast(0f))
        val isFlashing = isFlashing(now, flashedAt)
        car.switch(daytime.lights(isBraking = drive.controls.hasBrake, isFlashing = isFlashing))
        // Blinks as long as a second crash is not counted
        car.isShown = !drive.isProtected(now) || now / BLINK_MILLIS % 2 == 0L
        beam?.apply {
            moveTo(x, BEAM_HEIGHT, z - BEAM_AHEAD, turn = turn)
            isShown = true
        }
        flashBeam?.apply {
            moveTo(x, BEAM_HEIGHT, z - BEAM_AHEAD, turn = turn)
            isShown = isFlashing
        }
    }

    private fun showWreck(wreck: Wreck, seconds: Float) {
        wreck.follow(seconds)
        x = wreck.x
        y = wreck.y
        z = wreck.z
        car.moveTo(x, z, y = y, turn = wreck.turn, roll = wreck.roll)
        car.isShown = true
        beam?.isShown = false
        flashBeam?.isShown = false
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
        beam?.isShown = false
        flashBeam?.isShown = false
    }
}
