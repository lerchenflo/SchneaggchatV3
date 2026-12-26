package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import kotlin.math.abs

/** A place on the outside of a body and where outwards is. */
internal class Spot(val place: Point3, val out: Point3) {
    fun lifted(by: Float): Point3 = place + out * by
}

/** Finds places on a finished body, so that parts can be put onto it. */
internal class CageSurface(private val cage: Cage) {
    private val outAt = Array(cage.points.size) { Point3.Zero }.also { sums ->
        cage.faces.forEach { face ->
            val normal = cage.normalOf(face)
            face.corners.forEach { sums[it] = sums[it] + normal }
        }
    }

    private val bySkin = cage.faces.groupBy { it.skin }

    /** What somebody sees who looks at the body against [out], at [across] and [up] from there. Null: past it. */
    private fun seen(out: Point3, across: Point3, up: Point3, at: Pair<Float, Float>, skin: Skin?): Spot? {
        var nearest: Spot? = null
        (if (skin == null) cage.faces else bySkin[skin].orEmpty()).forEach { face ->
            for (corner in 1 until face.corners.lastIndex) {
                val a = cage.points[face.corners[0]]
                val b = cage.points[face.corners[corner]]
                val c = cage.points[face.corners[corner + 1]]
                val place = placeIn(a, b, c, across, up, at) ?: continue
                if ((nearest == null) || (place.dot(out) > nearest.place.dot(out))) nearest = Spot(place, (b - a).cross(c - a).normalized())
            }
        }
        return nearest
    }

    private fun placeIn(a: Point3, b: Point3, c: Point3, across: Point3, up: Point3, at: Pair<Float, Float>): Point3? {
        val (x, y) = at
        val ax = a.dot(across) - x
        val ay = a.dot(up) - y
        val bx = b.dot(across) - x
        val by = b.dot(up) - y
        val cx = c.dot(across) - x
        val cy = c.dot(up) - y
        val whole = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay)
        if (abs(whole) < 1e-9f) return null
        val shareA = (bx * cy - cx * by) / whole
        val shareB = (cx * ay - ax * cy) / whole
        val shareC = 1f - shareA - shareB
        return if (shareA < 0f || shareB < 0f || shareC < 0f) null else a * shareA + b * shareB + c * shareC
    }

    fun fromFront(x: Float, y: Float): Spot? = fromFront(x, y, skin = null)

    fun fromBehind(x: Float, y: Float): Spot? = fromBehind(x, y, skin = null)

    fun fromFront(x: Float, y: Float, skin: Skin?): Spot? = seen(Point3(0f, 0f, -1f), Right, Point3.Up, x to y, skin)

    fun fromBehind(x: Float, y: Float, skin: Skin?): Spot? = seen(Point3(0f, 0f, 1f), Right, Point3.Up, x to y, skin)

    fun fromRight(z: Float, y: Float, skin: Skin? = null): Spot? = seen(Right, Along, Point3.Up, z to y, skin)

    fun fromAbove(x: Float, z: Float, skin: Skin? = null): Spot? = seen(Point3.Up, Right, Along, x to z, skin)

    fun spotsOn(line: IntArray): List<Spot> = line.map { Spot(cage.points[it], outAt[it].normalized()) }

    /** All corners of the faces with a skin. */
    fun placesOf(skin: Skin): List<Point3> = bySkin[skin].orEmpty().flatMap { face -> face.corners.map { cage.points[it] } }

    private companion object {
        val Right = Point3(1f, 0f, 0f)
        val Along = Point3(0f, 0f, 1f)
    }
}

/** A flat band along some places on a body, [lift] above it. */
internal fun MeshBuilder.band(line: List<Spot>, width: Float, lift: Float, skin: Skin) {
    if (line.size < 2) return
    val corners = line.mapIndexed { index, spot ->
        val ahead = line[minOf(index + 1, line.lastIndex)].place - line[maxOf(index - 1, 0)].place
        val aside = spot.out.cross(ahead).normalized() * (width / 2)
        val middle = spot.lifted(lift)
        corner(middle - aside, spot.out, skin.color, skin.finish.mark) to corner(middle + aside, spot.out, skin.color, skin.finish.mark)
    }
    corners.zipWithNext { (right, left), (nextRight, nextLeft) ->
        triangle(right, nextRight, nextLeft)
        triangle(right, nextLeft, left)
    }
}
