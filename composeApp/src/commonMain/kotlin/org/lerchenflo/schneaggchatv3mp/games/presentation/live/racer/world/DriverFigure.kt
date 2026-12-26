package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Drive
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.SPIN_MS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LitThings
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.CarDamage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleFigure
import kotlin.math.PI

private const val SPIN_SECONDS = SPIN_MS / 1000f
private const val BLINK_MILLIS = 110L

/** In meters. Two of them, or a car that stays there would change all the time. */
private const val NEAR_FROM = 25f
private const val NEAR_UNTIL = 29f

/** In meters per second, each second. News of a crash often come after the car got slow, so its speed is remembered for a moment. */
private const val SPEED_FADES = 40f

/** In meters per second, for a car that is out. */
private const val WRECKED_AT = 70f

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

/** The car of somebody in the race. */
internal class DriverFigure(stage: RunnerStage, private val car: VehicleFigure, private val daytime: Daytime, hasBeam: Boolean) {
    val motion = CarMotion()
    private val beams = if (hasBeam && daytime.hasBeams) stage.beams(BEAM_ON_ROAD, BEAM_REACH) else emptyList()
    private val flashBeams = if (hasBeam) stage.beams(FLASH_ON_ROAD, FLASH_REACH) else emptyList()
    private val laneChange = LaneChangeSignal()
    private val brakeLights = BrakeLights()
    private val blinker = Blinker()
    private var wreck: Wreck? = null
    private var spun = SPIN_SECONDS
    private var wasSpinning = false
    private var place: Double? = null
    private val damage = CarDamage(CAR_WIDTH.toFloat(), car.length)

    /** Before a crash that is just being shown. */
    var speedBefore = 0f
        private set

    /** From 0 to 1. */
    val smoke: Float get() = damage.smoke

    var flashedAt: Long? = null
    /** Of its roof above the road. */
    val height: Float get() = car.height
    val length: Float get() = car.length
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

    /** [chosen]: what the driver has switched on. */
    fun show(drive: Drive, now: Long, seconds: Float, chosen: Signal = Signal.NONE) {
        val state = drive.shown
        val driven = (state.place - (place ?: state.place)).toFloat()
        place = state.place
        drive.outAt?.let { outAt -> return showWreck(wreck ?: wreckAt(state, isOver = now - outAt > FLIGHT_SECONDS * 1000), seconds) }
        motion.follow(state, seconds)
        speedBefore = maxOf(state.speed.toFloat(), speedBefore - SPEED_FADES * seconds)
        x = state.x.toFloat()
        z = toWorldZ(state.place)
        val turn = state.turn + spinAngle(drive.isSpinning(now), seconds)
        car.moveTo(x, z, turn = turn, pitch = motion.pitch, roll = motion.roll, driven = driven.coerceAtLeast(0f))
        val isFlashing = isFlashing(now, flashedAt)
        brakeLights.follow(drive, now, seconds)
        val signal = blinker.lit(signalOf(drive, chosen, now), now, isQuick = brakeLights.isBrakingHard)
        car.switch(daytime.lights(brakeLights.isLit, isFlashing, signal))
        // Blinks as long as a second crash is not counted
        car.isShown = !drive.isProtected(now) || now / BLINK_MILLIS % 2 == 0L
        (beams + flashBeams).forEach { it.moveTo(x, BEAM_HEIGHT, z - BEAM_AHEAD, turn = turn) }
        switchBeams(isOn = true, isFlashing)
    }

    /** The hazard lights go over everything, and what the driver chose over what goes on by itself. */
    private fun signalOf(drive: Drive, chosen: Signal, now: Long): Signal {
        val aside = laneChange.follow(drive.shown.sideways, now)
        return when {
            brakeLights.isWarning -> Signal.HAZARDS
            chosen != Signal.NONE -> chosen
            else -> aside
        }
    }

    private fun switchBeams(isOn: Boolean, isFlashing: Boolean = false) {
        beams.forEach { it.isShown = isOn }
        flashBeams.forEach { it.isShown = isFlashing }
    }

    fun hurt(hit: CarDamage.() -> Unit) {
        damage.hit()
        car.show(damage)
    }

    fun showTo(eye: Point3, watchedZ: Float) {
        if (wreck == null) car.showTo(eye, watchedZ)
    }

    private fun wreckAt(state: CarState, isOver: Boolean): Wreck {
        hurt {
            hitFront(WRECKED_AT, aside = 0f)
            crushRoof(car.height)
        }
        return Wreck(state, isOver).also { wreck = it }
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
