package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.PictureQuality

/** What there is beside the road, less on slow devices. [RoadView] and [PassView] show it. */
internal enum class Surroundings {
    /** Only the rails. */
    NONE,

    /** Hills with nothing on them. */
    HILLS,
    EVERYTHING,
}

internal val PictureQuality.surroundings: Surroundings
    get() = when (this) {
        PictureQuality.SIMPLE -> Surroundings.NONE
        PictureQuality.VERY_LOW -> Surroundings.HILLS
        else -> Surroundings.EVERYTHING
    }
