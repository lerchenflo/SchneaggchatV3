package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.PictureQuality
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.FIRST_MOTORCYCLE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Drive
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Trick
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Vehicle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Follower
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.CarDamage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleFigure
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.Detail
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.DriversEye
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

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

/** Lower hops over the edges of the land are no flight, the car stays along the ground there. In meters. */
private const val FLIES_FROM = 0.3f

/** From the middle of a car to its wheels at the side, and how far it is lifted at most to keep them out of the land. In meters. */
private const val WHEELS_ASIDE = 0.75f
private const val LIFTED_AT_MOST = 1.5f

/** Between the land and a road or a way there are steps up to so many meters, the car is over them within about so many seconds. */
private const val HIGHEST_STEP = 1.2f
private const val STEP_WITHIN_SECONDS = 0.1f

/** The body of a car goes over from one slope of the land to the next within about so many seconds. */
private const val SETTLES_WITHIN_SECONDS = 0.07f

private const val HALF_PI = PI.toFloat() / 2

private const val REAR_WHEEL_BEHIND = 0.7f

/** In a flip a motorcycle turns around a point so high above its wheels, in meters. */
private const val TURNS_AROUND_HEIGHT = 0.8f
private const val FULL_TURN = 2 * PI.toFloat()

/** After a fall a motorcycle lies on its side: its roll in radians, as long as it is slower than this, in meters per second. */
private const val LIES_ROLL = 1.45f
private const val LIES_BELOW_SPEED = 4.0

/**
 * How the ground under a car rises for every meter, [ahead] along the road there and [right] of it. [road]: how much the road itself rises there, everything in the
 * picture is tilted with that already. [roadHeight]: of the road above its start, in meters. [landAround]: only on the open land, how high it is above the road so many meters
 * to the right of the car and ahead of it along the road.
 */
internal class SlopeUnder(private val ahead: Float, private val right: Float, val road: Float, val roadHeight: Float, private val landAround: ((Float, Float) -> Float)? = null) {
    /** Neither road nor way. */
    val isLand: Boolean get() = landAround != null

    /**
     * How much the ground rises for every meter in a direction, [angle] in radians to the right of the road.
     * Keywords: slope, rise, direction, ground, angle
     */
    fun towards(angle: Float): Float = ahead * cos(angle) + right * sin(angle)

    /**
     * How many meters a car has to be lifted so that none of its wheels is in the land, 0 where they all are on it: where the slope changes, its middle alone is not enough.
     * It stands [height] above the road and [angle] to the right of it, and rises by [nose] to the front and by [side] to its right for every meter.
     * Keywords: wheels, lift, sink, ground, land, kink, slope
     */
    fun liftFor(height: Float, angle: Float, nose: Float, side: Float, halfWidth: Float): Float {
        val land = landAround ?: return 0f
        val long = FRONT_WHEELS_AHEAD / sqrt(1f + nose * nose)
        val wide = halfWidth / sqrt(1f + side * side)
        var lift = 0f
        for (onwards in floatArrayOf(-long, long)) for (aside in floatArrayOf(-wide, wide)) {
            val there = land(sin(angle) * onwards + cos(angle) * aside, cos(angle) * onwards - sin(angle) * aside)
            lift = maxOf(lift, there - height - nose * onwards - side * aside)
        }
        return lift.coerceAtMost(LIFTED_AT_MOST)
    }
}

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
    val driversEye: DriversEye get() = car.driversEye

    /** How far the driver of a motorcycle leans to the right and looks up in a wheelie, in radians. 0 in a car. */
    val leansBy: Float get() = if (isMotorcycle) motion.intoTurn else 0f
    val looksUpBy: Float get() = wheelie.value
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
     * [landAt]: how high the land is above the road, at an x and a z of the picture. [slope]: of the ground under the car.
     * Keywords: show, driver, car, picture, move, lights, ground
     */
    fun show(drive: Drive, now: Long, lift: Float, seconds: Float, pictureSeconds: Float = seconds, chosen: Signal = Signal.NONE, wreck: Vehicle? = null, slope: SlopeUnder, landAt: (Float, Float) -> Float = { _, _ -> 0f }) {
        val state = drive.shown
        airHeight = drive.airHeight.toFloat()
        val land = landAt(state.x.toFloat(), toWorldZ(state.place))
        ground = land + airHeight
        ground += evenedStep(slope, height = slope.roadHeight + ground, seconds)
        val ramp = drive.rampHeight.toFloat()
        this.lift = lift
        isInAir = airHeight > ramp + FLIES_FROM || lift != 0f
        settle(slope, state, height = slope.roadHeight + ground + lift, isInAir, seconds)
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
        val wheelie = this.wheelie.follow(state.wheelie.toFloat(), seconds)
        val onWheels = slope.liftFor(ground, state.turn.toFloat(), noseRise.value, sideRise.value, halfWidth = if (isMotorcycle) 0f else WHEELS_ASIDE)
        y = ground + lift + onWheels + abs(motion.pitch) * FRONT_WHEELS_AHEAD + sin(wheelie) * REAR_WHEEL_BEHIND
        frontWheels.follow(frontWheelsOf(drive), seconds)
        val angle = -turn
        val lean = if (!isMotorcycle) motion.roll else if (drive.isSpinning(now) && abs(state.speed) < LIES_BELOW_SPEED) LIES_ROLL else -motion.intoTurn
        val round = FULL_TURN * drive.trickShare.toFloat().let { it * it * (3 - 2 * it) }
        val flip = if (state.trick == Trick.BACKFLIP) round else if (state.trick == Trick.FRONT_FLIP) -round else 0f
        val spin = if (state.trick == Trick.SPIN_LEFT) round else if (state.trick == Trick.SPIN_RIGHT) -round else 0f
        // It turns around its middle and not around its wheels
        val further = sin(flip) * TURNS_AROUND_HEIGHT
        car.moveTo(
            x - sin(turn) * further, z - cos(turn) * further, y = y + (1 - cos(flip)) * TURNS_AROUND_HEIGHT, turn = turn + spin, pitch = tiltFor(noseRise.value, angle, slope.road) + motion.pitch + wheelie + flip, roll = tiltFor(sideRise.value, angle + HALF_PI, slope.road) + lean,
            driven = (state.forward * seconds).toFloat(), steered = -frontWheels.value,
            ground = land + ramp + if (isInAir) 0f else onWheels, groundPitch = tiltFor(slope.towards(angle), angle, slope.road), groundRoll = tiltFor(slope.towards(angle + HALF_PI), angle + HALF_PI, slope.road),
        )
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

    /** How far the front wheel of a motorcycle is up in the picture, in radians: for others the news of it come in steps. */
    private val wheelie = Follower(seconds = 0.05f)

    /** How high above the road the car is on the land or over it, in meters. */
    var ground = 0f
        private set

    /** How high above the ground it flies or stands on a ramp truck, in meters. */
    var airHeight = 0f
        private set

    /** How high it is above a gap in a way, below 0 while it falls into it, in meters. */
    var lift = 0f
        private set

    /** It flies: off the land, off a ramp truck or over a gap. */
    var isInAir = false
        private set

    /** How much the car rises to its nose and to its right side for every meter, in the world. Not measured from the road: another leg of a pass can be the nearest one at any time. */
    private val noseRise = Follower(SETTLES_WITHIN_SECONDS)
    private val sideRise = Follower(SETTLES_WITHIN_SECONDS)
    private var lastHeight: Float? = null

    private val step = Follower(STEP_WITHIN_SECONDS)
    private var wasOnLand = false
    private var heightBefore: Float? = null

    /**
     * How much higher the car still is drawn after it got from the land onto a road or a way or back, in meters, below 0: lower. There is a little step between them, the car goes over
     * it softly. [height] of the car above the start of the road, without that.
     * Keywords: step, edge, height, smooth, land, way, road, jump
     */
    private fun evenedStep(slope: SlopeUnder, height: Float, seconds: Float): Float {
        step.follow(0f, seconds)
        val before = heightBefore
        if (before != null && slope.isLand != wasOnLand) (step.value + before - height).takeIf { abs(it) < HIGHEST_STEP }?.let(step::jumpTo)
        wasOnLand = slope.isLand
        heightBefore = height
        return step.value
    }

    /**
     * Lays the car onto the [slope] under it. In the air the nose follows its way: up on a ramp, down while it comes down. A motorcycle stands upright on a slope to the side.
     * [height] of the car above the start of the road, in meters.
     * Keywords: slope, tilt, pitch, roll, land, jump, nose, mountain
     */
    private fun settle(slope: SlopeUnder, state: CarState, height: Float, isInAir: Boolean, seconds: Float) {
        if (seconds <= 0f) return
        val climbed = height - (lastHeight ?: height)
        lastHeight = height
        val angle = state.turn.toFloat()
        val onWay = climbed / (abs(state.pace).toFloat().coerceAtLeast(1f) * seconds)
        if (isInAir) {
            val rise = (if (state.pace < 0) -onWay else onWay).coerceIn(-TILTS_AT_MOST, TILTS_AT_MOST)
            noseRise.jumpTo(noseRise.value + (rise - noseRise.value) * (TILTS_PER_SECOND * seconds).coerceAtMost(1f))
        } else {
            noseRise.follow(slope.towards(angle), seconds)
        }
        if (!isInAir || isMotorcycle) sideRise.follow(if (isMotorcycle) 0f else slope.towards(angle + HALF_PI), seconds)
    }

    /**
     * The angle in the picture, in radians, of something that rises by [rise] for every meter in a direction, [angle] to the right of the road. The picture is tilted with the
     * slope of the [road] already.
     * Keywords: tilt, angle, slope, road, picture, convert
     */
    private fun tiltFor(rise: Float, angle: Float, road: Float): Float {
        val along = cos(angle)
        val flat = 1f / sqrt(1f + road * road)
        return atan2((rise - road * along) * flat, hypot((along + road * rise) * flat, sin(angle)))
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
        car.moveTo(x, z, y = y, turn = turn, pitch = ending.pitch, roll = ending.roll, ground = ground)
        car.switch(daytime.lights(isBraking = false, isFlashing = false, signal = blinker.lit(Signal.HAZARDS, now)))
        car.isShown = true
        beams?.switch(isOn = false)
    }

    fun hide() {
        car.isShown = false
        beams?.switch(isOn = false)
    }
}
