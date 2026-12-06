package org.lerchenflo.schneaggchatv3mp.settings.domain

import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

/** The server refuses a shape at or below this area (shoelace on the raw degrees, contract 2026-12-03). */
private const val MIN_AREA_SQUARE_DEGREES = 1e-10

/** Each retry of the simplification widens the tolerance by this factor. */
private const val TOLERANCE_STEP = 1.5

/**
 * Turns a finger-drawn outline into an area shape: Douglas-Peucker with a rising tolerance until
 * at most [maxPoints] points are left. Null when too little is left to make an area (under
 * [NotificationAreaLimits.MIN_POINTS] points or no area): the caller asks for a bigger shape.
 */
fun simplifyOutline(points: List<LatLong>, maxPoints: Int = NotificationAreaLimits.DRAWN_MAX_POINTS): List<LatLong>? {
    if (points.size < NotificationAreaLimits.MIN_POINTS) return null
    // The outline is closed: simplify it as a line back to its start, then drop that last copy
    val closed = points + points.first()
    var tolerance = startTolerance(points)
    var simplified = douglasPeucker(closed, tolerance).dropLast(1)
    while (simplified.size > maxPoints) {
        tolerance *= TOLERANCE_STEP
        simplified = douglasPeucker(closed, tolerance).dropLast(1)
    }
    return simplified.takeIf { it.size >= NotificationAreaLimits.MIN_POINTS && it.hasArea() }
}

/** True when the closed shape has an area the server accepts. */
fun List<LatLong>.hasArea(): Boolean = abs(shoelaceSum()) / 2 > MIN_AREA_SQUARE_DEGREES

private fun List<LatLong>.shoelaceSum(): Double = indices.sumOf { i ->
    val a = this[i]
    val b = this[(i + 1) % size]
    a.long * b.lat - b.long * a.lat
}

/** A small share of the outline's size, so the first pass only drops the finger's jitter. */
private fun startTolerance(points: List<LatLong>): Double {
    val scale = longitudeScale(points)
    val width = (points.maxOf { it.long } - points.minOf { it.long }) * scale
    val height = points.maxOf { it.lat } - points.minOf { it.lat }
    return hypot(width, height) * 0.002
}

/** Longitude degrees shrink towards the poles: scaled by cos(latitude) the shape keeps its look. */
private fun longitudeScale(points: List<LatLong>): Double =
    cos(points.sumOf { it.lat } / points.size * PI / 180.0)

/** Iterative Douglas-Peucker (a long stroke must not run deep recursion); keeps first and last. */
private fun douglasPeucker(points: List<LatLong>, tolerance: Double): List<LatLong> {
    if (points.size < 3) return points
    val scale = longitudeScale(points)
    val keep = BooleanArray(points.size).also { it[0] = true; it[points.lastIndex] = true }
    val ranges = ArrayDeque<Pair<Int, Int>>().apply { add(0 to points.lastIndex) }
    while (ranges.isNotEmpty()) {
        val (start, end) = ranges.removeLast()
        var farthest = -1
        var farthestDistance = tolerance
        for (i in start + 1 until end) {
            val distance = distanceToSegment(points[i], points[start], points[end], scale)
            if (distance > farthestDistance) {
                farthest = i
                farthestDistance = distance
            }
        }
        if (farthest >= 0) {
            keep[farthest] = true
            ranges.add(start to farthest)
            ranges.add(farthest to end)
        }
    }
    return points.filterIndexed { index, _ -> keep[index] }
}

private fun distanceToSegment(p: LatLong, a: LatLong, b: LatLong, scale: Double): Double {
    val px = p.long * scale; val py = p.lat
    val ax = a.long * scale; val ay = a.lat
    val bx = b.long * scale; val by = b.lat
    val dx = bx - ax; val dy = by - ay
    val lengthSquared = dx * dx + dy * dy
    if (lengthSquared == 0.0) return hypot(px - ax, py - ay)
    val t = (((px - ax) * dx + (py - ay) * dy) / lengthSquared).coerceIn(0.0, 1.0)
    return hypot(px - (ax + t * dx), py - (ay + t * dy))
}
