package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.laneX
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StagePicture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery.SceneWorkshop

/** What the screen tells the world, asked anew with every picture. */
internal class RunnerWorldInput(
    val race: RunnerRace,
    /** Time of the server for the picture that is shown at these nanoseconds. */
    val serverTimeAt: (nanos: Long) -> Long,
    /** Whom the camera runs after. */
    val followedId: () -> String?,
    /** Null until it is loaded. */
    val pictureOf: (userId: String) -> StagePicture?,
    val workshop: SceneWorkshop,
)

private val TrackMiddle = laneX(2)

/** From the first lane on to the right -> from the middle of the track on. */
internal fun toWorldX(x: Double): Float = (x - TrackMiddle).toFloat()

/** The track runs away from the viewer. */
internal fun toWorldZ(distance: Double): Float = -distance.toFloat()
