package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3

/** What a face is made of. Faces next to each other with the same skin are one area, see [Cage.sink]. */
internal class Skin(val finish: Finish, val color: Color)

/** Only rounded off a little. */
internal const val SOFT = 1

/** Stays an edge. */
internal const val SHARP = 9

/**
 * A coarse body of faces with four corners, the way cars are modelled for games: [divided] makes it smooth, only along a
 * [crease] an edge stays. The corners of a face go counterclockwise, seen from outside.
 */
internal class Cage {
    internal class Face(val corners: IntArray, val skin: Skin)

    private val _points = ArrayList<Point3>()
    private val _faces = ArrayList<Face>()
    private val _seams = ArrayList<IntArray>()
    private val creases = HashMap<Long, Int>()
    private val pins = HashMap<Int, Int>()

    val points: List<Point3> get() = _points
    val faces: List<Face> get() = _faces

    /** Lines on the surface, for the gaps around doors and lids. */
    val seams: List<IntArray> get() = _seams

    fun point(at: Point3): Int {
        _points += at
        return _points.lastIndex
    }

    fun face(a: Int, b: Int, c: Int, d: Int, skin: Skin) {
        _faces += Face(intArrayOf(a, b, c, d), skin)
    }

    fun seam(line: IntArray) {
        _seams += line
    }

    fun crease(line: IntArray, sharpness: Int) {
        for (index in 1..line.lastIndex) crease(line[index - 1], line[index], sharpness)
    }

    fun crease(a: Int, b: Int, sharpness: Int) {
        val edge = edgeOf(a, b)
        if (sharpness > sharpnessOf(edge)) creases[edge] = sharpness
    }

    fun sharpnessOf(edge: Long): Int = creases[edge] ?: 0

    /** Keeps the corner of a line, otherwise it becomes a wide curve. */
    fun pin(point: Int, divisions: Int) {
        if (divisions > pinnedFor(point)) pins[point] = divisions
    }

    fun pinnedFor(point: Int): Int = pins[point] ?: 0

    /** With its mirror image on the other side of x = 0. The points on x = 0 belong to both. */
    fun mirrored(mirroredSkin: (Skin) -> Skin = { it }): Cage {
        val whole = Cage()
        _points.forEach(whole::point)
        val twins = IntArray(_points.size) { index ->
            val point = _points[index]
            if (point.x == 0f) index else whole.point(point.copy(x = -point.x))
        }
        whole._faces += _faces
        _faces.forEach { face -> whole._faces += Face(face.corners.reversedArray().mapInts { twins[it] }, mirroredSkin(face.skin)) }
        creases.forEach { (edge, sharpness) ->
            whole.crease(firstOf(edge), secondOf(edge), sharpness)
            whole.crease(twins[firstOf(edge)], twins[secondOf(edge)], sharpness)
        }
        pins.forEach { (point, divisions) ->
            whole.pin(point, divisions)
            whole.pin(twins[point], divisions)
        }
        _seams.forEach { line ->
            whole.seam(line)
            whole.seam(line.mapInts { twins[it] })
        }
        return whole
    }

    /** The same faces with other places for the points. */
    fun moved(change: (Point3) -> Point3): Cage {
        val other = Cage()
        _points.forEach { other.point(change(it)) }
        other._faces += _faces
        other._seams += _seams
        other.creases += creases
        other.pins += pins
        return other
    }

    /**
     * Lets the area of [skin] sink into the body by [depth], or stand out if that is negative, and leaves a [rim] around it that
     * is [width] wide. The area gets the skin [floor]. [corners]: for how many divisions its corners stay sharp.
     */
    fun sink(skin: Skin, width: Float, depth: Float, rim: Skin, floor: Skin = skin, corners: Int = 0) {
        val area = _faces.filter { it.skin === skin }
        val outline = outlineOf(area)
        val lowered = normalsOf(area).mapValues { (corner, normal) -> point(_points[corner] + outline.inwardsAt(corner, normal, width) - normal * depth) }
        _faces.removeAll(area.toSet())
        area.forEach { face -> _faces += Face(face.corners.mapInts(lowered::getValue), floor) }
        outline.edges.forEach { (from, to) ->
            val lowFrom = lowered.getValue(from)
            val lowTo = lowered.getValue(to)
            face(from, to, lowTo, lowFrom, rim)
            crease(from, to, SHARP)
            crease(lowFrom, lowTo, SHARP)
            if (outline.isCorner(to)) for (corner in listOf(to, lowTo)) pin(corner, corners)
        }
    }

    /** Only the area of [skin] with [rings] faces around it, enough to divide it the same way as in the whole body. */
    fun around(skin: Skin, rings: Int): Cage {
        var near = _faces.filter { it.skin === skin }
        repeat(rings) {
            val touched = near.flatMap { it.corners.asList() }.toHashSet()
            near = _faces.filter { face -> face.corners.any(touched::contains) }
        }
        val part = moved { it }
        part._faces.retainAll(near.toSet())
        part._seams.clear()
        return part
    }

    /** The other side of some faces, [by] further in, the way the inside of a car follows its body. */
    fun lining(by: Float, skin: Skin, isLined: (Face) -> Boolean): Cage {
        val lined = _faces.filter(isLined)
        val inwards = normalsOf(lined).mapValues { it.value * -by }
        val lining = Cage()
        _points.forEachIndexed { index, point -> lining.point(point + (inwards[index] ?: Point3.Zero)) }
        lined.forEach { lining._faces += Face(it.corners.reversedArray(), skin) }
        return lining
    }

    /** As long as the face is large. */
    fun normalOf(face: Face): Point3 = face.corners.let { (_points[it[2]] - _points[it[0]]).cross(_points[it[3]] - _points[it[1]]) }

    private fun normalsOf(area: List<Face>): Map<Int, Point3> {
        val sums = HashMap<Int, Point3>()
        area.forEach { face ->
            val normal = normalOf(face)
            face.corners.forEach { sums[it] = (sums[it] ?: Point3.Zero) + normal }
        }
        return sums.mapValues { it.value.normalized() }
    }

    private fun outlineOf(area: List<Face>): Outline {
        val ways = area.flatMap { face -> face.corners.indices.map { face.corners[it] to face.corners[(it + 1) % face.corners.size] } }
        val both = ways.toHashSet()
        return Outline(ways.filter { (from, to) -> (to to from) !in both })
    }

    /** The edges around an area, counterclockwise. */
    private inner class Outline(val edges: List<Pair<Int, Int>>) {
        private val nextOf = edges.toMap()
        private val previousOf = edges.associate { (from, to) -> to to from }

        fun isCorner(point: Int): Boolean {
            val arrives = (_points[point] - _points[previousOf.getValue(point)]).normalized()
            val leaves = (_points[nextOf.getValue(point)] - _points[point]).normalized()
            return arrives.dot(leaves) < CORNER_FROM
        }

        /** The way from a corner of the outline to the inside, so that the rim is equally wide everywhere. */
        fun inwardsAt(corner: Int, normal: Point3, width: Float): Point3 {
            val next = nextOf[corner] ?: return Point3.Zero
            val previous = previousOf.getValue(corner)
            val one = normal.cross(_points[corner] - _points[previous]).normalized()
            val other = normal.cross(_points[next] - _points[corner]).normalized()
            return (one + other) * (width / (1f + one.dot(other)).coerceAtLeast(SHARPEST_CORNER))
        }
    }

    private companion object {
        const val SHARPEST_CORNER = 0.4f

        /** Cosine of the angle from which on a turn of an outline is a corner. */
        const val CORNER_FROM = 0.75f
    }
}

private fun IntArray.mapInts(change: (Int) -> Int) = IntArray(size) { change(this[it]) }

internal fun edgeOf(a: Int, b: Int): Long = (minOf(a, b).toLong() shl 32) or maxOf(a, b).toLong()

private fun firstOf(edge: Long): Int = (edge shr 32).toInt()

private fun secondOf(edge: Long): Int = edge.toInt()
