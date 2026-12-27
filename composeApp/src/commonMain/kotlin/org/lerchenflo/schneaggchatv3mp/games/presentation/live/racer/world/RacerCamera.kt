package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.KMH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.START_SPEED
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Follower
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Spring
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCourse
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.mix
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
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
private const val FULL_EFFECT_SPEED = 240 * KMH

/** With the speed the view gets wider, so everything beside the road rushes past. A bit closer the car stays big. */
private const val CLOSER_AT_TOP_SPEED = 1.3f
private const val LOWER_AT_TOP_SPEED = 0.45f
private const val OPENING_AT_TOP_SPEED = 24f
private const val OPENING_IN_BOOST = 12f

private const val LOOKS_AHEAD = 11f
private const val LOOKS_AT_HEIGHT = 0.95f
/** Of its height, so that a car that flies stays in the picture. */
private const val LOOKS_AFTER_FLIGHT = 1.3f
private const val TILT_PER_SPEED = 0.0045f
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

/** In a bend and before a hill it looks to where the road is this many meters ahead, by such a share. */
private const val LOOKS_INTO_BEND = 38.0
private const val INTO_BEND_SHARE = 0.55f
private const val OVER_HILL_SHARE = 0.5f

/** Drives behind the followed car, low above the road. [course]: null on a straight road. */
internal class RacerCamera(private val course: StageCourse?) {
    private val x = Follower(seconds = 0.09f)
    private val sideSpeed = Follower(seconds = 0.12f)
    private val speedShare = Follower(seconds = 0.35f)
    private val boost = Follower(seconds = 0.25f)
    private val punch = Spring(swings = 2.4f, damping = 0.5f)
    private var shakeStrength = 0f
    private var passed = 0f
    private var isPlaced = false

    fun hit(strength: Float) {
        shakeStrength = maxOf(shakeStrength, strength)
        punch.push(PUNCH_SPEED * strength)
    }

    /** Somebody else is followed from now on. */
    fun jump() {
        isPlaced = false
    }

    /** [around]: 0 behind the car, 1 once around it; in between it looks at the car from there. [looksBack]: from as far in front of it. */
    fun follow(car: DriverFigure, speed: Double, isBoosting: Boolean, around: Float, looksBack: Boolean, seconds: Float, camera: StageCamera) {
        if (!isPlaced) x.jumpTo(car.x)
        isPlaced = true
        passed += seconds
        val before = x.value
        x.follow(car.x, seconds)
        sideSpeed.follow(if (seconds > 0f) (x.value - before) / seconds else 0f, seconds)
        speedShare.follow(shareBetween(speed.toFloat(), START_SPEED.toFloat(), FULL_EFFECT_SPEED.toFloat()), seconds)
        boost.follow(if (isBoosting) 1f else 0f, seconds)
        punch.follow(0f, seconds)
        shakeStrength *= exp(-seconds / SHAKE_SECONDS)

        val fast = speedShare.value * speedShare.value
        val upright = 1f - shareBetween(camera.aspect, UPRIGHT_BELOW_ASPECT, SIDEWAYS_FROM_ASPECT)
        val behind = mix(BEHIND, BEHIND_UPRIGHT, upright) - CLOSER_AT_TOP_SPEED * fast - punch.value + (car.length - NORMAL_LENGTH).coerceAtLeast(0f) / 2
        val overRoof = if (car.height > HIGH_ROOF) car.height + OVER_ROOF else 0f
        val above = maxOf(mix(ABOVE, ABOVE_UPRIGHT, upright) - LOWER_AT_TOP_SPEED * fast, overRoof)
        val direction = if (looksBack) -1 else 1
        val chase = Point3(x.value, above, car.z + behind * direction)
        val ahead = Point3(mix(x.value, car.x, 0.35f), LOOKS_AT_HEIGHT + car.y * LOOKS_AFTER_FLIGHT, car.z - LOOKS_AHEAD * direction) + intoBend(chase, direction)
        val angle = around * 2 * PI.toFloat()
        val beside = Point3(car.x + sin(angle) * AROUND_DISTANCE, AROUND_HEIGHT + AROUND_LIFT * sin(angle) * sin(angle), car.z + cos(angle) * AROUND_DISTANCE)
        // Fully beside the car except right at both ends of the way around it
        val share = shareBetween(minOf(around, 1f - around), 0f, 0.12f)
        camera.lookFrom(
            eye = chase * (1f - share) + beside * share + shake(),
            target = ahead * (1f - share) + Point3(car.x, CAR_MIDDLE, car.z) * share,
            opening = mix(OPENING, OPENING_UPRIGHT, upright) + (OPENING_AT_TOP_SPEED * fast + OPENING_IN_BOOST * boost.value) * (1f - share),
            tilt = sideSpeed.value * TILT_PER_SPEED * direction,
        )
    }

    /** How far it looks aside and up for that, where it looks at. */
    private fun intoBend(eye: Point3, direction: Int): Point3 {
        val far = course?.leadsTo(along = -eye.z.toDouble(), distance = LOOKS_INTO_BEND * direction) ?: return Point3.Zero
        val share = (BEHIND + LOOKS_AHEAD) / LOOKS_INTO_BEND.toFloat()
        return Point3(far.x * share * INTO_BEND_SHARE, far.y * share * OVER_HILL_SHARE, 0f)
    }

    /** Only from hits. A picture that trembles all the time looks like one that stutters. */
    private fun shake() = Point3(sin(passed * 61f), sin(passed * 79f + 1f), 0f) * (shakeStrength * SHAKE_METERS)
}
