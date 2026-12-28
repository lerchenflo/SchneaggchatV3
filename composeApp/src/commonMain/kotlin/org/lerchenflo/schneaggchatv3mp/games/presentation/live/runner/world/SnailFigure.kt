package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import io.github.erkko68.filament.MaterialInstance
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.DIVE_SPEED
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PLATFORM_HEIGHT
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.Run
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerObject
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Follower
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Spring
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StagePicture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.flash
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.mix
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.pictureDisc
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.shareBetween
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.sin

private const val TUMBLE_SECONDS = 1.2f
private const val TUMBLE_UP = 8f
private const val GRAVITY = 18f
private const val TUMBLE_SPIN = 11f

private const val BOARD_TURN_PER_ROLL = 0.8f
private const val PITCH_PER_SPEED = 0.022f

private const val HARDEST_LANDING = 14f

/** Of the race: until then the snail waits behind its board. */
private const val HOPS_ON_AT = -1_000f
private const val STANDS_ON_AT = -550f
private const val WAITS_BEHIND = 1.15f
private const val HOP_ON_HEIGHT = 0.9f
private const val HOP_ON_SQUASH = 8f

/** Two in one lane at the same place stand side by side, for the rules they are in the same one. */
private const val SHARED_LANE_ASIDE = 0.68f
private const val SHARED_LANE_AHEAD = 0.5f

/** The board of a pushed snail stays behind at first. */
private const val BOARD_LATE_SECONDS = 0.11f

/** Small enough to be seen no more, inside of the shell. */
private const val INSIDE_SCALE = 0.3f
private const val INSIDE_HEIGHT = 0.3f

/** Like a landing, in meters per second. */
private const val TUCK_SQUASH = 7f
private const val NOSE_DIP_SPEED = -2.6f
private const val NOSE_DOWN = -0.07f
private const val NOSE_UP_SPEED = 5f

/** Nobody falls like this without diving: so much faster within one picture. */
private const val DIVE_JERK = 5f
private const val DIVES_FROM = -0.8f * DIVE_SPEED.toFloat()

/** Turning as fast as they really do, wheels would only flicker. */
private const val WHEEL_TURN_SHARE = 0.17f

/** While nothing can harm the snail, it shines up again and again. It never disappears. */
private const val PROTECTED_PULSE_MILLIS = 260f
private const val PROTECTED_FLASH = 0.6f
private const val FLASH_SECONDS = 0.07f
private const val ROUGHNESS = 0.6f
private const val AWAY_SECONDS = 0.035f
private const val SMALLEST_SIZE = 0.35f
/** In radians. Faster it would seem to stand still from picture to picture. */
private const val PROPELLER_TURN_PER_SECOND = 19f
private val FlashLight = LightColor(1f, 1f, 1f)

/** What all snails look like, apart from the color of the shell. */
internal class SnailMeshes(stage: RunnerStage) {
    val board = stage.mesh(boardShape())
    val axle = stage.mesh(axleShape())
    val foot = stage.mesh(footShape())
    val head = stage.mesh(headShape())
    val feelers = stage.mesh(feelersShape())
    val propeller = stage.mesh(propellerShape())
    val disc = pictureDisc().let { stage.pictureMesh(it.shape, it.pictureCorners) }
    val pictureFrame = stage.mesh(pictureFrameShape())
}

/** One runner. It only shows, everything that counts is in the [Run]. */
internal class SnailFigure(private val stage: RunnerStage, private val track: RunnerTrack, private val meshes: SnailMeshes, shellMesh: StageMesh) {
    private val paint = stage.createPaint(ROUGHNESS)

    /** Where the board touches the ground; everything else hangs on it. */
    private val root = stage.addJoint()
    private val board = part(meshes.board, root)
    private val axles = List(2) { part(meshes.axle, board, castsShadow = false) }
    private val body = stage.addJoint().also { it.attachTo(root) }
    private val foot = part(meshes.foot, body)
    private val shell = part(shellMesh, body)
    private val head = part(meshes.head, body)
    private val feelers = part(meshes.feelers, head, castsShadow = false)
    private val propeller = part(meshes.propeller, shell)
    private val boardParts = axles + board
    private val snailParts = listOf(foot, shell, head, feelers)
    private var disc: StageThing? = null
    private var pictureFrame: StageThing? = null
    private var picturePaint: MaterialInstance? = null
    private var shownPicture: StagePicture? = null

    private val sway = SnailSway()
    private val stunt = StuntPose()
    private val presence = Follower(AWAY_SECONDS, start = 1f)
    private val climb = Follower(seconds = 0.05f)
    private val climbAngle = Follower(seconds = 0.05f)
    private val tuck = SnailTuck()
    private val nose = Spring(swings = 3.4f, damping = 0.45f)
    private val aside = Follower(seconds = 0.12f)
    private val ahead = Follower(seconds = 0.12f)
    private val lateBoardX = Follower(seconds = BOARD_LATE_SECONDS)
    private var isBoardLate = false
    private var flashShare = 0f
    private var hasTakenOff = false
    private var jumpCount = 0

    /** From 0 behind the board to 1 on it. */
    private var onBoardShare = 1f
    private var stumbleSide = 1

    private var lastX: Float? = null
    private var lastY = 0f
    private var upwards = 0f

    var x = 0f
        private set
    var y = 0f
        private set
    var z = 0f
        private set

    var isInAir = false
        private set

    /** With the propeller on its shell. */
    var isFlying = false
        private set

    /** In its shell: it ducks, or dives down to do so. */
    val isTucked: Boolean get() = tuck.isTucked
    private var isDiving = false

    /** Only in the picture in which a dive ends on the ground. */
    var hasSlammed = false
        private set

    /** Of the camera: then it isn't seen. */
    var isInTheWay = false
        private set

    /** Meters per second downwards in the picture in which it lands, otherwise 0. */
    var landingSpeed = 0f
        private set

    /** Meters per second to the right. */
    var sideSpeed = 0f
        private set

    /** Below a snail in the air this is where it left the ground. */
    var groundY = 0f
        private set

    /** Of the ramp under the board, in radians. */
    val slope: Float get() = climbAngle.value

    private fun part(mesh: StageMesh, parent: StageThing, castsShadow: Boolean = true) =
        stage.add(mesh, paint, castsShadow).also { it.attachTo(parent) }

    /** The first one is often only a placeholder. */
    fun showPicture(picture: StagePicture?) {
        if (picture == null || picture === shownPicture) return
        shownPicture = picture
        picturePaint?.let { stage.changePicture(it, picture) } ?: addDisc(picture)
    }

    /**
     * The profile picture with the frame around it.
     * Keywords: picture, profile, disc, frame, shell
     */
    private fun addDisc(picture: StagePicture) {
        val paint = stage.createPicturePaint(picture).also { picturePaint = it }
        disc = stage.add(meshes.disc, paint, castsShadow = false).also(::putOnShell)
        pictureFrame = stage.add(meshes.pictureFrame, castsShadow = false).also(::putOnShell)
    }

    /**
     * To the place of the profile picture, from then on it moves with the shell.
     * Keywords: attach, shell, picture, place
     */
    private fun putOnShell(thing: StageThing) {
        thing.attachTo(shell)
        thing.moveTo(PicturePlace.x, PicturePlace.y, PicturePlace.z, pitch = PICTURE_PITCH)
    }

    // ── What happens to it ──

    fun onCrash(now: Long, isSaved: Boolean) {
        flashShare = 1f
        if (!isSaved) stunt.start(StuntKind.SOMERSAULT, side = 0, now)
    }

    /** [side]: where it is thrown to. */
    fun onPushed(now: Long, side: Int) {
        flashShare = 1f
        isBoardLate = true
        stunt.start(StuntKind.SIDE_ROLL, side, now)
    }

    fun onPush(side: Int) = sway.lunge(side)

    /** Always to the other side than before. */
    fun onStumble() {
        stumbleSide = -stumbleSide
        sway.stumble(stumbleSide)
        nose.push(NOSE_UP_SPEED)
    }

    // ── Every picture ──

    /** [ramp]: the one it is on. [lanePlace]: how many others already stand at the same place. */
    fun show(run: Run, exactNow: Double, seconds: Float, ramp: RunnerObject?, lanePlace: Int, isInTheWay: Boolean, podium: PodiumStep?) {
        val now = exactNow.toLong()
        this.isInTheWay = isInTheWay
        val size = presence.follow(if (isInTheWay) 0f else 1f, seconds).takeIf { it > SMALLEST_SIZE } ?: 0f
        val side = if (lanePlace % 2 == 1) 1 else -1
        val row = (lanePlace + 1) / 2
        x = track.toWorldX(exactlyAt(exactNow, run::xAt)) + aside.follow(side * row * SHARED_LANE_ASIDE, seconds)
        y = heightOf(run, exactNow, ramp)
        z = toWorldZ(exactlyAt(exactNow, run::distanceAt)) - ahead.follow(row * SHARED_LANE_AHEAD, seconds)
        podium?.let(::climbOn)
        followHeight(run, now, seconds)
        if (now >= 0) tuckIn(podium == null && (isDiving || run.body.isDucking(now)), now, seconds)
        climbAngle.follow(slopeOf(ramp), seconds)
        hopOn(shareBetween(now.toFloat(), HOPS_ON_AT, STANDS_ON_AT))
        val outAt = run.outAt
        shine(run, now, seconds)
        if (outAt == null || podium != null) roll(now, seconds, size) else tumble((now - outAt) / 1000f, size)
        lastX = x
        lastY = y
    }

    private fun hopOn(share: Float) {
        if (onBoardShare == 0f && share > 0f) sway.takeOff()
        if (onBoardShare < 1f && share == 1f) {
            sway.land(HOP_ON_SQUASH)
            nose.push(NOSE_DIP_SPEED)
        }
        onBoardShare = share
    }

    private fun climbOn(podium: PodiumStep) {
        x = mix(x, podium.x, podium.share)
        y = mix(y, podium.y, podium.share)
        z = mix(z, podium.z, podium.share)
    }

    private fun followHeight(run: Run, now: Long, seconds: Float) {
        val wasInAir = isInAir
        val upwardsBefore = upwards
        isInAir = run.body.isInAir()
        isFlying = run.body.isFlying()
        landingSpeed = if (wasInAir && !isInAir) (-upwards).coerceIn(0f, HARDEST_LANDING) else 0f
        upwards = if (isInAir && seconds > 0f) (y - lastY) / seconds else 0f
        groundY = if (isInAir) minOf(groundY, y) else y
        hasSlammed = isDiving && !isInAir
        isDiving = isInAir && (isDiving || upwards < DIVES_FROM && upwards < upwardsBefore - DIVE_JERK)
        // The first picture of a jump may still show it on the ground
        if (isInAir && !hasTakenOff && upwards > 0f) takeOff(isHigh = run.jumpsHigh(now), now)
        if (wasInAir && !isInAir) stunt.land()
        hasTakenOff = isInAir && (hasTakenOff || upwards > 0f)
    }

    private fun takeOff(isHigh: Boolean, now: Long) {
        sway.takeOff()
        nose.push(NOSE_UP_SPEED)
        jumpCount++
        val trick = if (isHigh) StuntKind.BIG_SPIN else if (jumpCount % 2 == 0) StuntKind.SHOVE_IT else StuntKind.KICK_FLIP
        stunt.start(trick, side = 0, now)
    }

    private fun tuckIn(isWanted: Boolean, now: Long, seconds: Float) {
        if (isWanted && !isTucked) {
            nose.push(NOSE_DIP_SPEED)
            sway.land(TUCK_SQUASH)
        }
        if (!isWanted && isTucked) sway.whipFeelers()
        tuck.follow(isWanted, isOnGround = !isInAir, now, seconds)
        nose.follow(if (isWanted) NOSE_DOWN else 0f, seconds)
    }

    /** The body only knows its height in steps, on a [ramp] one would see them. */
    private fun heightOf(run: Run, exactNow: Double, ramp: RunnerObject?): Float {
        if (ramp == null) return exactlyAt(exactNow, run::heightAt).toFloat().coerceAtLeast(0f)
        return (PLATFORM_HEIGHT * (exactlyAt(exactNow, run::distanceAt) - ramp.at) / (ramp.length ?: 1.0)).toFloat()
    }

    private fun slopeOf(ramp: RunnerObject?): Float = if (ramp == null) 0f else atan(PLATFORM_HEIGHT / (ramp.length ?: 1.0)).toFloat()

    private fun shine(run: Run, now: Long, seconds: Float) {
        flashShare *= exp(-seconds / FLASH_SECONDS)
        val pulse = if (run.isRunning && !isFlying && run.isProtected(now)) PROTECTED_FLASH * (0.5f + 0.5f * sin(now / PROTECTED_PULSE_MILLIS * 2 * PI.toFloat())) else 0f
        val share = maxOf(flashShare, pulse)
        paint.flash(FlashLight, share)
        picturePaint?.flash(FlashLight, share)
    }

    private fun roll(now: Long, seconds: Float, size: Float) {
        sideSpeed = if (seconds > 0f) (x - (lastX ?: x)) / seconds else 0f
        sway.land(landingSpeed)
        sway.follow(sideSpeed, upwards, seconds)
        stunt.update(now)
        root.moveTo(x, y, z, pitch = slope, scaleX = size)
        poseBoard(now, rising = climb.follow(upwards, seconds), seconds)
        poseSnail()
        propeller.moveTo(0f, ShellHalf.y - 0.04f, 0f, turn = (now % 100_000L) / 1000f * PROPELLER_TURN_PER_SECOND)
        setShown(size > 0f)
    }

    private fun poseBoard(now: Long, rising: Float, seconds: Float) {
        if (isBoardLate) lateBoardX.follow(x, seconds) else lateBoardX.jumpTo(x)
        if (abs(lateBoardX.value - x) < 0.02f && now > 0) isBoardLate = false
        board.moveTo(
            x = lateBoardX.value - x,
            y = stunt.boardY,
            z = 0f,
            turn = sway.boardRoll * BOARD_TURN_PER_ROLL + stunt.boardTurn,
            pitch = rising * PITCH_PER_SPEED + nose.value + stunt.boardPitch,
            roll = sway.boardRoll + stunt.boardRoll,
        )
        val turned = z / WHEEL_RADIUS * WHEEL_TURN_SHARE
        axles.forEachIndexed { index, axle -> axle.moveTo(0f, WHEEL_RADIUS, if (index == 0) -AXLE_AT else AXLE_AT, pitch = turned) }
    }

    private fun poseSnail() {
        val tall = sway.tallness
        val wide = 1f + (1f - tall) * 0.5f
        body.moveTo(
            x = stunt.snailX + sway.aside,
            y = BOARD_TOP * onBoardShare + 4 * HOP_ON_HEIGHT * onBoardShare * (1f - onBoardShare) + stunt.snailY,
            z = stunt.snailZ + WAITS_BEHIND * (1f - onBoardShare),
            turn = sway.headTurn * 0.4f + stunt.snailTurn,
            pitch = nose.value + stunt.snailPitch,
            roll = sway.footRoll + stunt.snailRoll,
            scaleX = wide,
            scaleY = tall,
        )
        poseShell()
        val inside = tuck.headInside
        val headScale = mix(1f, INSIDE_SCALE, inside)
        foot.moveTo(0f, INSIDE_HEIGHT * inside, 0f, scaleX = headScale)
        head.moveTo(
            x = HeadPlace.x,
            y = mix(HeadPlace.y, INSIDE_HEIGHT, inside),
            z = HeadPlace.z * (1f - inside),
            turn = sway.headTurn,
            roll = sway.headRoll,
            scaleX = headScale,
        )
        feelers.moveTo(
            FeelersPlace.x, FeelersPlace.y, FeelersPlace.z,
            pitch = sway.feelersPitch,
            roll = sway.feelersRoll,
            // They hang on the head, but only become small after it
            scaleX = mix(1f, INSIDE_SCALE, tuck.feelersInside) / headScale,
        )
    }

    /** On the foot it leans over its lower edge, on the board it spins like a top. */
    private fun poseShell() {
        val onFoot = 1f - tuck.shellDown
        shell.moveTo(
            x = -ShellHalf.y * sin(sway.shellRoll) * onFoot,
            y = mix(ShellHalf.y, ShellPlace.y, onFoot) + tuck.hop,
            z = ShellPlace.z * onFoot,
            turn = tuck.turned,
            roll = sway.shellRoll * onFoot,
        )
    }

    /** Off the track for good. */
    private fun tumble(seconds: Float, size: Float) {
        val isStillSeen = seconds < TUMBLE_SECONDS && size > 0f
        setShown(isStillSeen)
        if (!isStillSeen) return
        root.moveTo(
            x, y + TUMBLE_UP * seconds - GRAVITY / 2 * seconds * seconds, z,
            pitch = -TUMBLE_SPIN * seconds,
            roll = TUMBLE_SPIN / 3 * seconds,
            scaleX = size,
        )
    }

    fun hide() {
        setShown(false)
        lastX = null
    }

    private fun setShown(isShown: Boolean) {
        boardParts.forEach { it.isShown = isShown }
        snailParts.forEach { it.isShown = isShown }
        propeller.isShown = isShown && isFlying
        disc?.isShown = isShown
        pictureFrame?.isShown = isShown
    }
}
