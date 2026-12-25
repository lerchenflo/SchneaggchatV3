package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageCamera
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tan

private const val BEHIND = 6.6f
private const val ABOVE = 4.7f

/** Upright there is much room below the snail, nearer and higher it comes further down and more of the track is seen. */
private const val BEHIND_UPRIGHT = 5.4f
private const val ABOVE_UPRIGHT = 5f

/** Where the horizon is between the middle (0) and the top (1) of the picture. */
private const val HORIZON = 0.5f
private const val LOOKS_AHEAD = 10f

/** The camera stays nearer to the middle than the runner, so the whole track stays in sight. */
private const val SIDE_SHARE = 0.86f

/** Of a jump, a platform is followed completely. */
private const val JUMP_SHARE = 0.3f

/** Degrees. Upright this many are needed to see the lanes to both sides, sideways the height decides. */
private const val WIDTH_OPENING = 43f
private const val HEIGHT_OPENING = 50f
private const val MOST_OPENING = 80f
private const val OPENING_AT_TOP_SPEED = 7f

private const val TILT_PER_SPEED = 0.006f
private const val SHAKE_SECONDS = 0.16f
private const val SHAKE_METERS = 0.22f

/** Runs behind the followed snail. */
internal class ChaseCamera {
    private val x = Follower(seconds = 0.085f)
    private val groundHeight = Follower(seconds = 0.12f)
    private val sideSpeed = Follower(seconds = 0.08f)
    private var shakeStrength = 0f
    private var seconds = 0f
    private var isPlaced = false

    fun shake(strength: Float) {
        shakeStrength = maxOf(shakeStrength, strength)
    }

    /** [speedShare]: from 0 at the start to 1 at the top speed. */
    fun follow(snailX: Float, height: Float, isInAir: Boolean, z: Float, speedShare: Float, passedSeconds: Float, camera: StageCamera) {
        if (!isPlaced) x.jumpTo(snailX * SIDE_SHARE)
        isPlaced = true
        seconds += passedSeconds
        val before = x.value
        x.follow(snailX * SIDE_SHARE, passedSeconds)
        sideSpeed.follow(if (passedSeconds > 0f) (x.value - before) / passedSeconds else 0f, passedSeconds)
        if (!isInAir) groundHeight.follow(height, passedSeconds)
        val rise = groundHeight.value + (height - groundHeight.value) * JUMP_SHARE

        shakeStrength *= exp(-passedSeconds / SHAKE_SECONDS)
        val shake = Point3(sin(seconds * 71f), sin(seconds * 83f + 1f), 0f) * (shakeStrength * SHAKE_METERS)
        val opening = openingFor(camera.aspect)
        val uprightShare = shareBetween(opening, HEIGHT_OPENING, MOST_OPENING)
        val above = mix(ABOVE, ABOVE_UPRIGHT, uprightShare)
        val behind = mix(BEHIND, BEHIND_UPRIGHT, uprightShare)
        val lookDown = HORIZON * tan(opening.toRadians() / 2) * (behind + LOOKS_AHEAD)
        camera.lookFrom(
            eye = Point3(x.value, rise + above, z + behind) + shake,
            target = Point3(mix(x.value, snailX, 0.4f), rise + above - lookDown, z - LOOKS_AHEAD) + shake,
            opening = opening + OPENING_AT_TOP_SPEED * speedShare,
            tilt = sideSpeed.value * TILT_PER_SPEED,
        )
    }

    /** From the bottom to the top. */
    private fun openingFor(aspect: Float): Float {
        val halfWidth = tan(WIDTH_OPENING.toRadians() / 2)
        val heightForWidth = 2 * atan(halfWidth / aspect) * 180 / PI.toFloat()
        return heightForWidth.coerceIn(HEIGHT_OPENING, MOST_OPENING)
    }
}

private fun Float.toRadians(): Float = this * PI.toFloat() / 180
