package org.lerchenflo.schneaggchatv3mp.utilities.geo

import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong

/** An area on the map: its [border] ring with [holes] cut out of it (e.g. an enclave). */
data class GeoPolygon(
    val border: List<LatLong>,
    val holes: List<List<LatLong>> = emptyList(),
) {
    operator fun contains(point: LatLong): Boolean =
        point.isInsideRing(border) && holes.none { point.isInsideRing(it) }
}

operator fun List<GeoPolygon>.contains(point: LatLong): Boolean = any { point in it }

/**
 * Ray casting on plain lat/long: fine for borders of regions, not for rings crossing the
 * antimeridian or containing a pole.
 */
private fun LatLong.isInsideRing(ring: List<LatLong>): Boolean {
    var inside = false
    var previous = ring.lastOrNull() ?: return false
    for (current in ring) {
        val crossesLatitude = (current.lat > lat) != (previous.lat > lat)
        if (crossesLatitude) {
            val crossingLong = current.long +
                (lat - current.lat) * (previous.long - current.long) / (previous.lat - current.lat)
            if (long < crossingLong) inside = !inside
        }
        previous = current
    }
    return inside
}
