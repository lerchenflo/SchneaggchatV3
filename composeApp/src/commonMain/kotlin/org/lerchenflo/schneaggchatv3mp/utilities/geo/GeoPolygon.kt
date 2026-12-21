package org.lerchenflo.schneaggchatv3mp.utilities.geo

import kotlin.math.abs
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
 * A point inside the largest part, for a marker or label: the middle of its bounding box when that
 * is inside, else the middle of the widest inside stretch on the line through it (C-shaped borders).
 * Null when no part has a border.
 */
fun List<GeoPolygon>.labelPoint(): LatLong? {
    val largest = filter { it.border.size >= 3 }.maxByOrNull { it.border.ringArea() } ?: return null
    val middle = LatLong(
        lat = (largest.border.minOf { it.lat } + largest.border.maxOf { it.lat }) / 2,
        long = (largest.border.minOf { it.long } + largest.border.maxOf { it.long }) / 2,
    )
    if (middle in largest) return middle
    return largest.widestInsideMiddle(middle.lat) ?: largest.border.first()
}

// Shoelace on plain lat/long: only good for comparing the parts of one region
private fun List<LatLong>.ringArea(): Double =
    abs(indices.sumOf { i -> this[i].long * next(i).lat - next(i).long * this[i].lat }) / 2

// Sorted crossings of the line with border and holes: every second stretch between them is inside
private fun GeoPolygon.widestInsideMiddle(lat: Double): LatLong? =
    (holes + listOf(border)).asSequence().flatMap { it.crossingLongs(lat) }
        .sorted()
        .chunked(2)
        .filter { it.size == 2 }
        .maxByOrNull { (west, east) -> east - west }
        ?.let { (west, east) -> LatLong(lat = lat, long = (west + east) / 2) }

private fun List<LatLong>.crossingLongs(lat: Double): List<Double> = indices.mapNotNull { i ->
    val from = this[i]
    val to = next(i)
    if ((from.lat > lat) == (to.lat > lat)) null
    else from.long + (lat - from.lat) * (to.long - from.long) / (to.lat - from.lat)
}

private fun List<LatLong>.next(i: Int): LatLong = this[(i + 1) % size]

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
