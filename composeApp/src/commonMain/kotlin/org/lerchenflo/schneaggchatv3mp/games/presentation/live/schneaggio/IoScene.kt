package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.exp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPose
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSnail
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTile
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OwnSnailPrediction
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SnailPlayback
import org.lerchenflo.schneaggchatv3mp.games.domain.live.pose

/** Tiles across the shorter side of the view. Hidden in the forest one sees less, from a hill more. */
private const val NORMAL_VIEW_TILES = 20.0
private const val FOREST_VIEW_TILES = 15.0
private const val HIGH_VIEW_TILES = 26.0
private const val LANTERN_VIEW_TILES = 30.0

/** How fast the camera follows a new target, per second. */
private const val CAMERA_FOLLOW_RATE = 6.0
private const val ZOOM_RATE = 1.5
private const val MIN_ZOOM_STEP = 0.05

/**
 * What moves between two ticks of the server: the own snail is predicted, the others are shown a
 * moment late so they glide, and the camera follows. Read [frame] while drawing to draw anew with
 * every frame.
 */
internal class IoScene(round: IoRound, private val ownSlot: Int?) {

    val effects = IoEffects(ownSlot, round.map.size)

    var frame by mutableLongStateOf(0L)
        private set

    /** Middle of the view, in tile units. */
    var cameraX = round.map.center
        private set
    var cameraY = round.map.center
        private set
    var viewTiles = NORMAL_VIEW_TILES
        private set

    private val map = round.map
    private val prediction = OwnSnailPrediction(round.map, round.tuning)
    private val playback = SnailPlayback(tickMillis = round.tuning.tickMillis.coerceAtLeast(1).toDouble())

    val trails = IoTrailLines(round.map.size, round.slots)

    private var latest: IoMatch? = null
    private var isCameraPlaced = false

    /** Takes over what the server sent since the last frame. */
    fun onMatch(match: IoMatch) {
        if (match.tick == latest?.tick) return
        val before = snails.associate { it.slot to shownPose(it) }
        effects.onMatch(match, poseOf = before::get)
        latest = match
        playback.add(match.tick, match.snails)
        if (ownSlot != null) prediction.correct(match.snail(ownSlot))
    }

    /**
     * One frame further.
     *
     * @param isDriving false in the countdown, when the snails stand still.
     * @param hasLantern true while the own snail sees further, also out of a forest.
     * @param watchedSlot whom the camera follows while the own snail is gone, once its cubes have flown away; null shows the middle.
     * Keywords: frame, animate, camera, follow, predict, snail, cut, watch
     */
    fun advance(frameMillis: Double, steerAngle: Double?, isDriving: Boolean, hasLantern: Boolean, watchedSlot: Int?) {
        effects.advance(frameMillis)
        playback.advance()
        if (isDriving) {
            prediction.advance(steerAngle, frameMillis)
            prediction.hitTile?.let(effects::onRockHit)
        }
        latest?.let { trails.follow(it, ::shownPose) }
        moveCamera(
            target = ownPose ?: effects.ownCutPose ?: snails.find { it.slot == watchedSlot }?.let(::shownPose),
            hasLantern = hasLantern,
            frameMillis = frameMillis,
        )
        frame++
    }

    /** Null while the own snail is not alive. */
    val ownPose: IoPose? get() = prediction.pose

    val snails: List<IoSnail> get() = latest?.snails.orEmpty()

    fun shownPose(snail: IoSnail): IoPose {
        if (snail.slot == ownSlot) ownPose?.let { return it }
        return playback.poseOf(snail.slot) ?: snail.pose
    }

    private fun moveCamera(target: IoPose?, hasLantern: Boolean, frameMillis: Double) {
        val x = target?.x ?: map.center
        val y = target?.y ?: map.center
        val share = if (isCameraPlaced) followShare(CAMERA_FOLLOW_RATE, frameMillis) else 1.0
        cameraX += (x - cameraX) * share
        cameraY += (y - cameraY) * share
        val zoomLeft = (if (hasLantern) LANTERN_VIEW_TILES else viewTilesOn(map.tileAt(x, y))) - viewTiles
        // The last bit at once, so the zoom really comes to rest
        viewTiles += if (abs(zoomLeft) < MIN_ZOOM_STEP) zoomLeft else zoomLeft * followShare(ZOOM_RATE, frameMillis)
        isCameraPlaced = isCameraPlaced || target != null
    }

    /** The same speed at every frame rate. */
    private fun followShare(rate: Double, frameMillis: Double) = 1 - exp(-rate * frameMillis / 1000)

    private fun viewTilesOn(tile: IoTile): Double = when (tile) {
        IoTile.FOREST -> FOREST_VIEW_TILES
        IoTile.HILL, IoTile.LANDMARK -> HIGH_VIEW_TILES
        else -> NORMAL_VIEW_TILES
    }
}
