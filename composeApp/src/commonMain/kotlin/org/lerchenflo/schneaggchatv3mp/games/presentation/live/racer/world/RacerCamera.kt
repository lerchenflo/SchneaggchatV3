package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.KMH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.REVERSE_SPEED
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RoomAcross
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.wrapped
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Follower
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Spring
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCourse
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.mix
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.smooth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

private const val BEHIND = 5.7f
private const val ABOVE = 2.4f
private const val OPENING = 48f

/** Upright the width decides how much of the road is seen, so it stands higher and further back. */
private const val BEHIND_UPRIGHT = 7.6f
private const val ABOVE_UPRIGHT = 3.1f
private const val OPENING_UPRIGHT = 76f
private const val UPRIGHT_BELOW_ASPECT = 0.7f
private const val SIDEWAYS_FROM_ASPECT = 1.4f

/** The same for every car, however fast it can go. */
private const val EFFECT_FROM_SPEED = 10 * KMH
private const val FULL_EFFECT_SPEED = 205 * KMH

/** Below 1: most of the effect comes early, or driving slowly around a bend would feel like walking. */
private const val EFFECT_CURVE = 0.6f

/** With the speed the view gets wider, so everything beside the road rushes past. A bit closer the car stays big. */
private const val CLOSER_AT_TOP_SPEED = 1.3f
private const val LOWER_AT_TOP_SPEED = 0.45f
private const val OPENING_AT_TOP_SPEED = 29f
private const val OPENING_IN_BOOST = 12f

private const val LOOKS_AHEAD = 11f
private const val LOOKS_AT_HEIGHT = 0.95f

/** Of its height, so that a car that flies stays in the picture. */
private const val LOOKS_AFTER_FLIGHT = 1.3f

/** In radians, for every meter per second that the car goes faster to the side in a second. */
private const val TILT_PER_FORCE = 0.002f
private const val SHAKE_SECONDS = 0.22f
private const val SHAKE_METERS = 0.22f
private const val PUNCH_SPEED = 9f

/** Behind a high car one would see nothing of the road from the usual place. */
private const val OVER_ROOF = 0.7f
private const val HIGH_ROOF = 1.95f

/** Longer ones it follows from further away. */
private const val NORMAL_LENGTH = 4.5f

/** While it goes around the car before the start and after the end. */
private const val AROUND_DISTANCE = 5.6f
private const val AROUND_HEIGHT = 1.15f

/** Over the roofs of the cars that stand beside it. */
private const val AROUND_LIFT = 2.4f
private const val CAR_MIDDLE = 0.6f

/** Before a hill it looks to where the road is this many meters ahead, by such a share. */
private const val LOOKS_OVER_HILL = 38.0
private const val OVER_HILL_SHARE = 0.5f

/** How fast it turns after the car, and never faster than this in radians per second. */
private const val TURNS_WITHIN_SECONDS = 0.2f
private const val TURNS_AT_MOST = 3.2f

/** In a drift it looks between where the car goes and where its nose points, by this share of the angle, so one sees the car from the side and still the bend. */
private const val LOOKS_WITH_DRIFT = 0.5

/** Further back in a drift, by how far across the car stands: all of it from so many radians on. At once it would look like a jump of the car. */
private const val BEHIND_IN_DRIFT = 0.6f
private const val FAR_ACROSS = 0.6f

/** In meters per second in a second. The nose of a car that breaks loose turns much faster than any bend, the picture must not tip over with it. */
private const val SIDE_FORCE_AT_MOST = 30f

/** In meters per second. Slower a car that slides has no direction it goes to. */
private const val SLIDES_SOMEWHERE_FROM = 5.0

/** So far over the edge of the road it may stand, beside a car that stands across, but never closer to it than that. */
private const val OVER_EDGE = 1.2f
private const val CLOSEST = 3.6f

/** So fast it goes over from one slope of the ground to the next, and by this share it stays below a car that flies. */
private const val SLOPE_WITHIN_SECONDS = 0.15f
private const val HILL_WITHIN_SECONDS = 0.25f
private const val STAYS_BELOW_FLIGHT = 0.5f
private const val FLIGHT_WITHIN_SECONDS = 0.3f

/** Through the eyes of the driver: how wide the view is, what is left of its changes with the speed, and by which share it leans and looks up with a motorcycle. */
private const val INSIDE_OPENING = 58f
private const val INSIDE_OPENING_UPRIGHT = 84f
private const val INSIDE_EFFECT = 0.5f
private const val INSIDE_LEANS = 0.6f

/** In meters at [LOOKS_AHEAD]. */
private const val INSIDE_LOOKS_DOWN = 0.7f
private const val INSIDE_LOOKS_UP = 0.5f

/** Never lower above the land, in meters: behind a car that drives down a slope the land is higher. */
private const val ABOVE_LAND = 0.9f

/** Behind the end of the car in a narrow tunnel with tight bends, from further back it would look through the wall. */
private const val BEHIND_IN_TUNNEL = 2.7f

/** So far up and mostly back it begins before the start, and looks so much further ahead. The car is in the picture all the way down. */
private val FromBehind = Point3(0f, 34f, 118f)
private val LooksOverLand = Point3(0f, 5f, -110f)

/** In seconds before the start it is down. */
private const val DOWN_BEFORE_START = 0.6f

/** With less time left it begins lower, and with nearly none at its usual place. */
private const val WHOLE_WAY_DOWN_SECONDS = 2.8f
private const val SHORTEST_WAY_DOWN_SECONDS = 0.7f

/** The first pictures take long. It waits for them, and goes on by no more than this in a late one instead of jumping. */
private const val WAITS_FOR_PICTURE_SECONDS = 0.09f
private const val LONGEST_STEP_DOWN_SECONDS = 0.034f

/**
 * Drives behind the followed car, low above the road, and looks to where the car goes. The road never turns it. [course]: null on a straight road.
 * [RacerShow] first lets it [aim] and then [follow].
 */
internal class RacerCamera(private val course: StageCourse?) {
    private val sideForce = Follower(seconds = 0.2f)
    private var looksBack = false

    /** To the right of the road at the car, in radians, and the direction of the road there in the world. */
    private var turned = 0f
    private var roadHeading = 0f

    /** Where it looks, to the right of the road at the car, in radians. */
    val angle: Float get() = if (looksBack) turned + PI.toFloat() else turned
    val reach: ViewReach get() = ViewReach.of(angle)

    private val speedShare = Follower(seconds = 0.35f)
    private val boost = Follower(seconds = 0.25f)
    private val narrow = Follower(seconds = 0.2f)
    private val drift = Follower(seconds = 0.35f)
    private val held = Follower(HILL_WITHIN_SECONDS, start = 1f)
    private val climbs = Follower(SLOPE_WITHIN_SECONDS)
    private val hill = Follower(HILL_WITHIN_SECONDS)
    private val flight = Follower(FLIGHT_WITHIN_SECONDS)
    private val punch = Spring(swings = 2.4f, damping = 0.5f)
    private var shakeStrength = 0f
    private var passed = 0f
    private var isPlaced = false

    /** It has just begun to follow somebody, there is nothing to go over from. */
    private var isNew = true

    /** Of the way down before the start, and from how high it began. */
    private var cameDown = 0f
    private var beganAt = 0f

    fun hit(strength: Float) {
        shakeStrength = maxOf(shakeStrength, strength)
        punch.push(PUNCH_SPEED * strength)
    }

    /** Somebody else is followed from now on. */
    fun jump() {
        isPlaced = false
    }

    /**
     * Turns to where the car goes. In a slide and in a drift that is not where its nose points, and in the reverse gear it still looks along the nose.
     * Keywords: camera, turn, direction, follow, slide, drift, heading, radians
     */
    fun aim(car: CarState, looksBack: Boolean, seconds: Float) {
        this.looksBack = looksBack
        val slidesSomewhere = car.isSliding && abs(car.pace) > SLIDES_SOMEWHERE_FROM || car.pace < -REVERSE_SPEED
        val fromNose = when {
            slidesSomewhere -> car.offCourse
            car.isDrifting -> car.offCourse * (1 - LOOKS_WITH_DRIFT)
            else -> 0.0
        }
        val goal = (car.turn - fromNose).toFloat()
        val road = course?.headingAt(car.place, car.x.toFloat()) ?: 0f
        isNew = !isPlaced
        if (!isPlaced) {
            roadHeading = road
            turned = goal
        }
        isPlaced = true
        // The road turns away under it
        turned = wrapped(turned - road + roadHeading)
        roadHeading = road
        val step = wrapped(goal - turned) * (1f - exp(-seconds / TURNS_WITHIN_SECONDS))
        turned = wrapped(turned + step.coerceIn(-TURNS_AT_MOST * seconds, TURNS_AT_MOST * seconds))
    }

    private fun wrapped(angle: Float): Float = wrapped(angle.toDouble()).toFloat()

    /**
     * [around]: 0 behind the car, 1 once around it; in between it looks at the car from there. [state]: of the car. [room]: between the edges of its way, [isInTunnel]: in a narrow one.
     * [isFromInside]: through the eyes of the driver, but only while they drive forwards and nothing is shown around the car.
     * [untilStart]: in seconds, before the start it comes down from high above the land. [slope]: of the ground under the car, the picture goes up and down with it but never tilts to a side.
     * [landBelow]: how high the land is above the road at the car, so many meters to the right of the car and ahead of it along the road.
     * Keywords: camera, chase, behind, eye, target, picture, follow
     */
    fun follow(car: DriverFigure, state: CarState, room: RoomAcross, isInTunnel: Boolean, isBoosting: Boolean, around: Float, untilStart: Float, isFromInside: Boolean, seconds: Float, camera: StageCamera, slope: SlopeUnder, landBelow: (Float, Float) -> Float) {
        passed += seconds
        sideForce.follow(if (state.isSliding) 0f else (state.forward * state.turnSpeed).toFloat().coerceIn(-SIDE_FORCE_AT_MOST, SIDE_FORCE_AT_MOST), seconds)
        speedShare.follow(shareBetween(abs(state.pace).toFloat(), EFFECT_FROM_SPEED.toFloat(), FULL_EFFECT_SPEED.toFloat()), seconds)
        boost.follow(if (isBoosting) 1f else 0f, seconds)
        narrow.follow(if (isInTunnel) 1f else 0f, seconds)
        drift.follow(if (state.isDrifting) shareBetween(abs(state.offCourse).toFloat(), 0f, FAR_ACROSS) else 0f, seconds)
        punch.follow(0f, seconds)
        val climb = slope.towards(turned)
        val overHill = if (slope.isLand) 0f else overHill(car)
        if (isNew) {
            climbs.jumpTo(climb)
            hill.jumpTo(overHill)
        }
        climbs.follow(climb, seconds)
        hill.follow(overHill, seconds)
        flight.follow(car.airHeight * STAYS_BELOW_FLIGHT, seconds)
        shakeStrength *= exp(-seconds / SHAKE_SECONDS)

        val fast = speedShare.value.coerceAtLeast(0f).pow(EFFECT_CURVE)
        val upright = 1f - shareBetween(camera.aspect, UPRIGHT_BELOW_ASPECT, SIDEWAYS_FROM_ASPECT)
        val usual = mix(BEHIND, BEHIND_UPRIGHT, upright) - CLOSER_AT_TOP_SPEED * fast + BEHIND_IN_DRIFT * drift.value - punch.value + (car.length - NORMAL_LENGTH).coerceAtLeast(0f) / 2
        val wider = OPENING_AT_TOP_SPEED * fast + OPENING_IN_BOOST * boost.value
        if (isFromInside && !looksBack && around == 0f && untilStart <= 0f) return lookFromInside(car, mix(INSIDE_OPENING, INSIDE_OPENING_UPRIGHT, upright) + wider * INSIDE_EFFECT, camera)
        val behind = mix(usual, minOf(usual, car.length / 2 + BEHIND_IN_TUNNEL), narrow.value)
        val overRoof = if (car.height > HIGH_ROOF) car.height + OVER_ROOF else 0f
        val above = maxOf(mix(ABOVE, ABOVE_UPRIGHT, upright) - LOWER_AT_TOP_SPEED * fast, overRoof)
        // At once closer before a wall, but slowly back
        val free = behindWithin(room, car.x, behind) / behind
        if (isNew || free < held.value) held.jumpTo(free) else held.follow(free, seconds)
        val away = behind * held.value
        val rises = if (looksBack) -climbs.value else climbs.value
        val chase = Point3(car.x - sin(angle) * away, above - rises * away, car.z + cos(angle) * away)
        val ahead = Point3(car.x + sin(angle) * LOOKS_AHEAD, LOOKS_AT_HEIGHT + (car.y - car.ground) * LOOKS_AFTER_FLIGHT + hill.value + rises * LOOKS_AHEAD, car.z - cos(angle) * LOOKS_AHEAD)
        val way = around * 2 * PI.toFloat()
        val beside = Point3(car.x + sin(way) * AROUND_DISTANCE, AROUND_HEIGHT + AROUND_LIFT * sin(way) * sin(way), car.z + cos(way) * AROUND_DISTANCE)
        // Fully beside the car except right at both ends of the way around it
        val share = shareBetween(minOf(around, 1f - around), 0f, 0.12f)
        val high = comeDown(untilStart, seconds)
        // In the land beside the road everything goes up and down with the car
        val onLand = Point3(0f, car.ground - flight.value, 0f)
        val eye = chase * (1f - share) + beside * share + shake() + FromBehind * high + onLand
        camera.lookFrom(
            eye = eye.copy(y = maxOf(eye.y, landBelow(eye.x - car.x, car.z - eye.z) + ABOVE_LAND)),
            target = ahead * (1f - share) + Point3(car.x, CAR_MIDDLE, car.z) * share + LooksOverLand * high + onLand,
            opening = mix(OPENING, OPENING_UPRIGHT, upright) + wider * (1f - share),
            tilt = sideForce.value * TILT_PER_FORCE * if (looksBack) -1 else 1,
            watched = Point3(car.x, car.ground, car.z),
            isLevel = true,
        )
    }

    /**
     * The picture that the driver of the [car] has: it turns with the nose at once. [opening] in degrees.
     * Keywords: first person, driver, eye, inside, cockpit, view
     */
    private fun lookFromInside(car: DriverFigure, opening: Float, camera: StageCamera) {
        val right = -sin(car.turn)
        val back = -cos(car.turn)
        val rises = climbs.value + sin(car.looksUpBy) * INSIDE_LOOKS_UP
        val height = car.y + car.driversEye.height
        val eye = Point3(car.x + right * car.driversEye.ahead, height + climbs.value * car.driversEye.ahead, car.z + back * car.driversEye.ahead) + shake()
        camera.lookFrom(
            eye = eye,
            target = eye + Point3(right * LOOKS_AHEAD, rises * LOOKS_AHEAD - INSIDE_LOOKS_DOWN, back * LOOKS_AHEAD),
            opening = opening,
            tilt = sideForce.value * TILT_PER_FORCE + car.leansBy * INSIDE_LEANS,
            watched = Point3(car.x, car.ground, car.z),
            isLevel = true,
        )
    }

    /** One single way from high above to its usual place, 1 to 0. What a late picture missed is spread over the rest of it. */
    private fun comeDown(untilStart: Float, seconds: Float): Float {
        val left = untilStart - DOWN_BEFORE_START
        if (left <= 0f) return 0f
        if (cameDown == 0f) beganAt = shareBetween(left, SHORTEST_WAY_DOWN_SECONDS, WHOLE_WAY_DOWN_SECONDS)
        val isWaiting = cameDown == 0f && seconds > WAITS_FOR_PICTURE_SECONDS
        if (!isWaiting) cameDown += (1f - cameDown) * minOf(seconds, LONGEST_STEP_DOWN_SECONDS) / (left + seconds)
        return beganAt * (1f - smooth(cameDown))
    }

    /**
     * How far behind the car it stands: closer when it would be in the land beside the road otherwise. In meters.
     * Keywords: camera, distance, edge, rail, wall, closer
     */
    private fun behindWithin(room: RoomAcross, x: Float, behind: Float): Float {
        val aside = -sin(angle) * behind
        val free = if (aside > 0f) room.right.toFloat() + OVER_EDGE - x else x - room.left.toFloat() + OVER_EDGE
        return if (abs(aside) <= free) behind else (behind * free / abs(aside)).coerceIn(minOf(CLOSEST, behind), behind)
    }

    /**
     * How much further up it looks for a hill in front of it, in meters.
     * Keywords: hill, height, look, up, road, slope
     */
    private fun overHill(car: DriverFigure): Float {
        val along = cos(angle)
        val far = course?.leadsTo(along = -car.z.toDouble(), car.x, distance = LOOKS_OVER_HILL * along) ?: return 0f
        return far.y * (BEHIND + LOOKS_AHEAD) / LOOKS_OVER_HILL.toFloat() * OVER_HILL_SHARE * abs(along)
    }

    /** Only from hits. A picture that trembles all the time looks like one that stutters. */
    private fun shake() = Point3(sin(passed * 61f), sin(passed * 79f + 1f), 0f) * (shakeStrength * SHAKE_METERS)
}
