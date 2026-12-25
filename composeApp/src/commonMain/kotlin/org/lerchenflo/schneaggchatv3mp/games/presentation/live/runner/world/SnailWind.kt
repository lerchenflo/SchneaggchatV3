package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.WindZone

/** Seen from the camera. */
internal val EdgeWind = WindZone(lines = 26, metersPerSecond = 75f, farthestAhead = 70f, nearestAside = 2.6f, farthestAside = 8f, lowest = -2.6f, highest = 4f)

/** Seen from behind a snail in its shell. */
internal val GroundWind = WindZone(lines = 12, metersPerSecond = 48f, farthestAhead = 17f, nearestAside = 0.8f, farthestAside = 2.4f, lowest = 0.12f, highest = 0.8f)
