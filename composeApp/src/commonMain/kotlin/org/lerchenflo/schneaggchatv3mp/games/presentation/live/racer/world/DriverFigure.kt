package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.PictureQuality
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LONGEST_WHEELIE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.canWheelie
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.FIRST_MOTORCYCLE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Drive
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Vehicle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Follower
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.CarDamage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleFigure
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.Detail
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private const val BLINK_MILLIS = 110L

/** For somebody who comes back into the race, it just lies there. */
private const val ENDED_LONG_AGO_MILLIS = 2_500L
private const val FRONT_WHEELS_AHEAD = 1.3f

/** In meters. Two of them, or a car that stays there would change all the time. */
private const val NEAR_FROM = 25f
private const val NEAR_UNTIL = 29f

/** Only the car itself is that close. */
private const val FOLLOWED_WITHIN = 0.5f

/** In meters per second, for a car that is out. */
private const val WRECKED_AT = 70f

/** In radians. Whoever turns farther turns around and does not change the lane. */
private const val CHANGES_LANE_WITHIN = 1.0

/** Of the light on the road. */
private const val BEAM_ON_VEHICLES = 0.025f

/** Over a gap and while it falls the nose follows the way of the car: never steeper than this in radians, and so fast in a second. */
private const val TILTS_AT_MOST = 0.6f
private const val TILTS_PER_SECOND = 9f

/** In radians, how far the front wheels turn with the wheel turned fully, and at most in a drift. */
private const val WHEELS_STEER = 0.55
private const val WHEELS_AT_MOST = 0.75

/** How much further a motorcycle leans than a car rolls, and at most, in radians. */
private const val LEAN_PER_ROLL = 8f
private const val LEANS_AT_MOST = 0.7f

private const val WHEELIE_ANGLE = 0.6f
private const val WHEELIE_PER_SECOND = 7f
private const val REAR_WHEEL_BEHIND = 0.7f

/** After a fall a motorcycle lies on its side: its roll in radians, as long as it is slower than this, in meters per second. */
private const val LIES_ROLL = 1.45f
private const val LIES_BELOW_SPEED = 4.0

/** The car of somebody in the race. */
internal class DriverFigure(stage: RunnerStage, private val car: VehicleFigure, model: Int, private val daytime: Daytime, private val lanes: Int, isOwn: Boolean) {
    /** A motorcycle leans into a bend, a car away from it. */
    private val isMotorcycle = model >= FIRST_MOTORCYCLE
    val motion = CarMotion(model)
    private val beams = if (isOwn) HeadBeams(stage, daytime, BEAM_ON_VEHICLES) else null
    private val laneChange = LaneChangeSignal()
    private val brakeLights = BrakeLights()
    private val blinker = Blinker()
    private val skid = Skid()
    private val frontWheels = Follower(seconds = 0.08f)

    private var lastCrash: Crash? = null
    private var ending: CarEnding? = null
    private val damage = CarDamage(CAR_WIDTH.toFloat(), car.length)

    /** From 0 to 1. */
    val smoke: Float get() = damage.smoke

    /** As it was drawn last, so in a crash how it came. */
    var lastState: CarState? = null
        private set
    val isSliding: Boolean get() = (skid.isSliding || lastState?.isSliding == true) && ending == null

    /** Of its roof above the road. */
    val height: Float get() = car.height
    val length: Float get() = car.length
    var x = 0f
        private set
    var y = 0f
        private set
    var z = 0f
        private set

    /** In radians, to the left as in every picture: 0 along the road. */
    var turn = 0f
        private set

    /**
     * A place on the car on the ground, in meters from its middle: [aside] to its right and [ahead] to its nose.
     * Keywords: point, place, car, front, rear, side, rotate
     */
    fun placeOn(aside: Float, ahead: Float): Point3 = Point3(x + cos(turn) * aside - sin(turn) * ahead, ground, z - sin(turn) * aside - cos(turn) * ahead)

    /**
     * The nearer and the better the [quality], the finer the car is drawn. [distance]: from whoever the camera follows, in meters.
     * Keywords: detail, distance, quality, mesh, near, simple
     */
    fun detailFor(distance: Float, quality: PictureQuality) {
        val isNear = distance < if (car.detail == Detail.FULL) NEAR_UNTIL else NEAR_FROM
        val isFollowed = distance < FOLLOWED_WITHIN
        car.detail = when (quality) {
            PictureQuality.BEST, PictureQuality.HIGH -> if (isNear) Detail.FULL else Detail.MEDIUM
            PictureQuality.MEDIUM -> if (isFollowed) Detail.FULL else Detail.MEDIUM
            PictureQuality.LOW -> if (isFollowed) Detail.MEDIUM else Detail.SIMPLE
            PictureQuality.VERY_LOW, PictureQuality.SIMPLE -> Detail.SIMPLE
        }
    }

    fun crash(crash: Crash) {
        lastCrash = crash
        if (crash.isAlongSide) return motion.kick(sideOf(crash.turns), strength = 0.3f + crash.strength)
        motion.dive(strength = 0.5f + 2.2f * crash.strength)
        skid.start(crash)
    }

    /**
     * [pictureSeconds]: with slow motion. [chosen]: what the driver has switched on. [wreck]: what the car has become in the traffic. [lift]: see [Drive.liftAt].
     * [landAt]: how high the land is above the road, at an x and a z of the picture.
     * Keywords: show, driver, car, picture, move, lights, ground
     */
    fun show(drive: Drive, now: Long, lift: Float, seconds: Float, pictureSeconds: Float = seconds, chosen: Signal = Signal.NONE, wreck: Vehicle? = null, landAt: (Float, Float) -> Float = { _, _ -> 0f }) {
        val state = drive.shown
        ground = landAt(state.x.toFloat(), toWorldZ(state.place)) + drive.airHeight.toFloat()
        tiltWith(lift + ground, state.pace.toFloat(), seconds)
        drive.outAt?.takeIf { drive.fellAt == null }?.let { outAt ->
            val ending = ending ?: endingFrom(state, drive.isCaught, isOver = now - outAt > ENDED_LONG_AGO_MILLIS).also { ending = it }
            return showEnding(ending, wreck, now, pictureSeconds, landAt)
        }
        lastState = state
        motion.follow(state, seconds)
        skid.follow(pictureSeconds)
        val points = -state.turn.toFloat()
        x = state.x.toFloat() + sin(points) * skid.back
        z = toWorldZ(state.place) + cos(points) * skid.back
        turn = points + skid.angle
        // On its nose the front wheels would be in the road
        val wheelie = wheelieOf(drive, seconds)
        y = ground + lift + abs(motion.pitch) * FRONT_WHEELS_AHEAD + wheelie * REAR_WHEEL_BEHIND
        frontWheels.follow(frontWheelsOf(drive), seconds)
        car.moveTo(x, z, y = y, turn = turn, pitch = motion.pitch + tilt + wheelie, roll = if (isMotorcycle && drive.isSpinning(now) && abs(state.speed) < LIES_BELOW_SPEED) LIES_ROLL else if (isMotorcycle) (-motion.roll * LEAN_PER_ROLL).coerceIn(-LEANS_AT_MOST, LEANS_AT_MOST) else motion.roll, driven = (state.forward * seconds).toFloat(), steered = -frontWheels.value)
        val isFlashing = drive.isFlashing(now)
        brakeLights.follow(drive, now, seconds)
        val signal = blinker.lit(signalOf(drive, chosen, now), now, isQuick = brakeLights.isBrakingHard)
        car.switch(daytime.lights(brakeLights.isLit, isFlashing, signal))
        // Blinks as long as a second crash is not counted
        car.isShown = !drive.isProtected(now) || now / BLINK_MILLIS % 2 == 0L
        beams?.moveTo(x, z, turn, y = ground)
        beams?.switch(isOn = true, isFlashing)
    }

    /**
     * How far the front wheels are turned to the right, in radians. In a drift they point to where the car goes, as those of a real one.
     * Keywords: wheels, front, steer, drift, counter steer, angle
     */
    private fun frontWheelsOf(drive: Drive): Float {
        val state = drive.shown
        val angle = if (state.isDrifting) -state.offCourse else drive.controls.steer * WHEELS_STEER
        return angle.coerceIn(-WHEELS_AT_MOST, WHEELS_AT_MOST).toFloat()
    }

    private var wheelieFor = 0f
    private var wheelieAngle = 0f

    /**
     * How far the front wheel of a motorcycle is up, in radians.
     * Keywords: wheelie, pitch, motorcycle, front wheel, picture
     */
    private fun wheelieOf(drive: Drive, seconds: Float): Float {
        val isUp = isMotorcycle && canWheelie(drive.shown, drive.controls)
        wheelieFor = if (isUp) wheelieFor + seconds else 0f
        val goal = if (isUp && wheelieFor <= LONGEST_WHEELIE) WHEELIE_ANGLE else 0f
        wheelieAngle += (goal - wheelieAngle) * (WHEELIE_PER_SECOND * seconds).coerceAtMost(1f)
        return wheelieAngle
    }

    /** How high above the road the car is on the land or over it, in meters. */
    var ground = 0f
        private set

    private var lastLift = 0f
    private var tilt = 0f

    /**
     * Nose up on a ramp, nose down while the car comes down. [pace] in meters per second.
     * Keywords: tilt, pitch, jump, fall, ramp, nose
     */
    private fun tiltWith(lift: Float, pace: Float, seconds: Float) {
        if (seconds <= 0f) return
        val goal = atan2((lift - lastLift) / seconds, abs(pace).coerceAtLeast(1f)).coerceIn(-TILTS_AT_MOST, TILTS_AT_MOST)
        lastLift = lift
        tilt += (goal - tilt) * (TILTS_PER_SECOND * seconds).coerceAtMost(1f)
    }

    /** The hazard lights go over everything, and what the driver chose over what goes on by itself. */
    private fun signalOf(drive: Drive, chosen: Signal, now: Long): Signal {
        val aside = laneChange.follow(drive.shown.sideways.takeIf { !drive.shown.isSliding && abs(drive.shown.turn) < CHANGES_LANE_WITHIN } ?: 0.0, now)
        return when {
            brakeLights.isWarning -> Signal.HAZARDS
            chosen != Signal.NONE -> chosen
            else -> aside
        }
    }

    fun hurt(hit: CarDamage.() -> Unit) {
        damage.hit()
        car.show(damage)
    }

    fun showTo(eye: Point3, watched: Point3) {
        if (ending == null) car.showTo(eye, watched)
    }

    /**
     * What happens to the car now that its driver is out: it flies after a head-on crash, else it rolls out.
     * Keywords: end, crash, flight, breakdown, out, caught
     */
    private fun endingFrom(state: CarState, isCaught: Boolean, isOver: Boolean): CarEnding {
        val crash = lastCrash ?: Crash(HitKind.HEAD_ON, strength = 1f, turns = 0.5f)
        if (isCaught || crash.kind != HitKind.HEAD_ON) return Breakdown(state, lanes, isOver)
        hurt {
            hitFront(WRECKED_AT, aside = -crash.turns)
            crushRoof(car.height)
        }
        return CrashFlight(state, crash, lanes, length = car.length, height = car.height, isOver)
    }

    private fun showEnding(ending: CarEnding, wreck: Vehicle?, now: Long, seconds: Float, landAt: (Float, Float) -> Float) {
        ending.follow(seconds, goal = wreck?.let { RestingPlace(it.xAt(now).toFloat(), toWorldZ(it.placeAt(now))) })
        x = ending.x
        z = ending.z
        ground = landAt(x, z)
        y = ground + ending.y
        turn = ending.turn
        car.moveTo(x, z, y = y, turn = turn, pitch = ending.pitch, roll = ending.roll)
        car.switch(daytime.lights(isBraking = false, isFlashing = false, signal = blinker.lit(Signal.HAZARDS, now)))
        car.isShown = true
        beams?.switch(isOn = false)
    }

    fun hide() {
        car.isShown = false
        beams?.switch(isOn = false)
    }
}
