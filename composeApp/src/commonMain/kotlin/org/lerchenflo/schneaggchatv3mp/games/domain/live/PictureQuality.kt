package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlinx.serialization.Serializable

/** How beautiful a 3D picture is, from the fastest one to the best. [SIMPLE] shows only what is needed to play. Kept in a [RacerPicture]. */
@Serializable
enum class PictureQuality { SIMPLE, VERY_LOW, LOW, MEDIUM, HIGH, BEST }
