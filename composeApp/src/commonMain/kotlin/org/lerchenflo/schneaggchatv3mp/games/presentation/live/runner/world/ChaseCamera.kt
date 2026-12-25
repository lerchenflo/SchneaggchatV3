package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Follower
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Spring
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.mix
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tan

private const val BEHIND = 4.7f
private const val ABOVE = 3f

/** Upright there is much room below the snail, nearer and higher it comes further down and more of the track is seen. */
private const val BEHIND_UPRIGHT = 3.8f
private const val ABOVE_UPRIGHT = 3.2f

/** At top speed it hangs back a bit, higher and with a wider view: one sees more of what comes. */
private const val BEHIND_AT_TOP_SPEED = 0.9f
private const val ABOVE_AT_TOP_SPEED = 0.55f
private const val OPENING_AT_TOP_SPEED = 13f

/** In the air and in the shell everything rushes past even more. */
private const val RUSH_OPENING = 6f

/** Where the horizon is between the middle (0) and the top (1) of the picture. Sideways the snail would touch the lower edge otherwise. */
private const val HORIZON = 0.6f
private const val HORIZON_UPRIGHT = 0.46f
private const val LOOKS_AHEAD = 10f

/** The camera stays nearer to the middle than the runner, so the whole track stays in sight. */
private const val SIDE_SHARE = 0.9f

/** Of a jump, a platform is followed completely. */
private const val JUMP_SHARE = 0.42f

/** Degrees. Upright this many are needed to see the lanes to both sides, sideways the height decides. */
private const val WIDTH_OPENING = 43f
private const val HEIGHT_OPENING = 50f
private const val MOST_OPENING = 80f

private const val TILT_PER_SPEED = 0.015f

/** It looks a bit to where the snail goes. */
private const val LOOKS_ASIDE_PER_SPEED = 0.1f

/** A hit throws the camera to the side and towards the snail. */
private const val KICK_TILT = 0.9f
private const val KICK_SPEED = 3.2f
private const val PUNCH_SPEED = 14f
private const val SHAKE_SECONDS = 0.16f
private const val SHAKE_METERS = 0.2f

/** While it looks into the face of the snail. */
private const val IN_FRONT = 7.6f
private const val ABOVE_IN_FRONT = 1.5f
private const val FACE_HEIGHT = 1.1f
private const val FACES_WITHIN = 4f

private const val DUCK_DIP = -1.1f
private const val DIP_PER_LANDING_SPEED = 0.32f

/** Runs behind the followed snail. */
internal class ChaseCamera {
    private val x = Follower(seconds = 0.06f)
    private val groundHeight = Follower(seconds = 0.12f)
    private val sideSpeed = Follower(seconds = 0.08f)
    private val dip = Spring(swings = 3f, damping = 0.55f)
    private val speed = Follower(seconds = 0.8f)
    private val rush = Follower(seconds = 0.1f)
    private val kick = Spring(swings = 2.8f, damping = 0.32f)
    private val punch = Spring(swings = 2.6f, damping = 0.5f)
    private var shakeStrength = 0f
    private var seconds = 0f
    private var isPlaced = false

    fun shake(strength: Float) {
        shakeStrength = maxOf(shakeStrength, strength)
    }

    /** [side]: where the hit goes to, 0 for one from ahead. */
    fun hit(side: Int, strength: Float) {
        shake(strength)
        kick.push(side * KICK_SPEED * strength)
        punch.push(PUNCH_SPEED * strength)
    }

    /**
     * [speedShare]: from 0 at the start to 1 at the top speed. [frontShare]: from 0 behind the snail to 1, where it looks
     * into its face; between them it flies around it.
     */
    fun follow(snail: SnailFigure, speedShare: Float, frontShare: Float, passedSeconds: Float, camera: StageCamera) {
        if (!isPlaced) x.jumpTo(snail.x * SIDE_SHARE)
        isPlaced = true
        seconds += passedSeconds
        val before = x.value
        x.follow(snail.x * SIDE_SHARE, passedSeconds)
        sideSpeed.follow(if (passedSeconds > 0f) (x.value - before) / passedSeconds else 0f, passedSeconds)
        if (!snail.isInAir) groundHeight.follow(snail.y, passedSeconds)
        // Goes along with the knees: down with a duck and deep at a hard landing
        dip.push(-snail.landingSpeed * DIP_PER_LANDING_SPEED)
        dip.follow(if (snail.isTucked) DUCK_DIP else 0f, passedSeconds)
        kick.follow(0f, passedSeconds)
        punch.follow(0f, passedSeconds)
        rush.follow(if (snail.isInAir || snail.isTucked) 1f else 0f, passedSeconds)
        val rise = groundHeight.value + (snail.y - groundHeight.value) * JUMP_SHARE + dip.value

        shakeStrength *= exp(-passedSeconds / SHAKE_SECONDS)
        val shake = Point3(sin(seconds * 71f), sin(seconds * 83f + 1f), 0f) * (shakeStrength * SHAKE_METERS)
        val opening = openingFor(camera.aspect)
        val uprightShare = shareBetween(opening, HEIGHT_OPENING, MOST_OPENING)
        speed.follow(speedShare, passedSeconds)
        val above = mix(ABOVE, ABOVE_UPRIGHT, uprightShare) + ABOVE_AT_TOP_SPEED * speed.value
        val behind = mix(BEHIND, BEHIND_UPRIGHT, uprightShare) + BEHIND_AT_TOP_SPEED * speed.value - punch.value
        val lookDown = mix(HORIZON, HORIZON_UPRIGHT, uprightShare) * tan(opening.toRadians() / 2) * (behind + LOOKS_AHEAD)
        val around = frontShare * PI.toFloat()
        val away = mix(behind, IN_FRONT, frontShare)
        val eye = Point3(x.value + kick.value + sin(around) * away, rise + mix(above, ABOVE_IN_FRONT, frontShare), snail.z + cos(around) * away)
        val ahead = Point3(mix(x.value, snail.x, 0.4f) + sideSpeed.value * LOOKS_ASIDE_PER_SPEED, rise + above - lookDown, snail.z - LOOKS_AHEAD)
        // Looks at the snail right from the beginning, otherwise it flies out of the picture on the way
        val faceShare = (frontShare * FACES_WITHIN).coerceAtMost(1f)
        val face = Point3(snail.x, rise + FACE_HEIGHT, snail.z)
        camera.lookFrom(
            eye = eye + shake,
            target = ahead * (1f - faceShare) + face * faceShare + shake,
            opening = opening + OPENING_AT_TOP_SPEED * speed.value + RUSH_OPENING * rush.value * (1f - frontShare),
            tilt = sideSpeed.value * TILT_PER_SPEED + kick.value * KICK_TILT,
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
