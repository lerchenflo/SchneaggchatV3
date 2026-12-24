package org.lerchenflo.schneaggchatv3mp.games.data.live

import org.lerchenflo.schneaggchatv3mp.games.domain.live.CardSpot

/** Null for a card nobody dropped. */
internal fun cardSpotOf(dropX: Float?, dropY: Float?): CardSpot? =
    if (dropX == null || dropY == null) null else CardSpot(x = dropX, y = dropY)
