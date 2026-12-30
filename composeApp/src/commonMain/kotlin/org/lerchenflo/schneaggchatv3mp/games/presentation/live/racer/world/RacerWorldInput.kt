package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Controls
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StagePicture

/** What the screen tells the world, asked anew with every picture. */
internal class RacerWorldInput(
    val race: RacerRace,
    /** Time of the server in milliseconds for the picture that is shown at these nanoseconds. */
    val serverTimeAt: (nanos: Long) -> Double,
    /** What the own driver does. */
    val controls: () -> Controls,
    /** The own driver wants to see what is behind. */
    val looksBack: () -> Boolean,
    /** Through the eyes of the driver. */
    val isFromInside: () -> Boolean,
    /** Whom the camera drives after. */
    val followedId: () -> String?,
    /** Null as long as it is not loaded. */
    val pictureOf: (userId: String) -> StagePicture?,
)
