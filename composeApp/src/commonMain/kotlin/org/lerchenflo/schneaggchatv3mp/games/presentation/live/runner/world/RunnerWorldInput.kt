package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.laneX
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.SceneWorkshop
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StagePicture
import kotlin.math.floor

/** What the screen tells the world, asked anew with every picture. */
internal class RunnerWorldInput(
    val race: RunnerRace,
    /** Time of the server for the picture that is shown at these nanoseconds. */
    val serverTimeAt: (nanos: Long) -> Double,
    /** Whom the camera runs after. */
    val followedId: () -> String?,
    /** Null until it is loaded. */
    val pictureOf: (userId: String) -> StagePicture?,
    val workshop: SceneWorkshop,
) {
    val track = RunnerTrack(race.lanes)
}

/** Where everything on a track with so many [lanes] stands in the picture: its middle is at 0. */
internal class RunnerTrack(val lanes: Int) {
    private val middle = laneX(lanes - 1) / 2

    /** From the first lane on to the right -> from the middle of the track on. */
    fun toWorldX(x: Double): Float = (x - middle).toFloat()

    fun middleOf(lane: Int): Float = toWorldX(laneX(lane))
}

/** The rules only know whole milliseconds, at top speed that is 3 cm of road too much or too little in every picture. */
internal inline fun exactlyAt(time: Double, valueAt: (Long) -> Double): Double {
    val before = floor(time)
    val value = valueAt(before.toLong())
    return value + (valueAt(before.toLong() + 1) - value) * (time - before)
}

/** The track runs away from the viewer. */
internal fun toWorldZ(distance: Double): Float = -distance.toFloat()
