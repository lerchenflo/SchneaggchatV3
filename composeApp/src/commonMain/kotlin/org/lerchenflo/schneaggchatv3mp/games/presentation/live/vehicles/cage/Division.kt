package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3

/** Four faces out of each one, and all of them closer to a smooth body (the way of Catmull and Clark). */
internal fun Cage.divided(times: Int): Cage = if (times == 0) this else Division(this).result().divided(times - 1)

private class Division(private val cage: Cage) {
    private class Edge(val a: Int, val b: Int, val sharpness: Int) {
        val faces = ArrayList<Int>(2)
        val isSharp: Boolean get() = sharpness > 0 || faces.size != 2

        /** The number of its new point. */
        var middle = 0
    }

    private val points = cage.points
    private val edges = LinkedHashMap<Long, Edge>()
    private val edgesAt = Array(points.size) { ArrayList<Edge>(4) }
    private val facesAt = Array(points.size) { ArrayList<Int>(4) }
    private val centers = cage.faces.map { face -> face.corners.fold(Point3.Zero) { sum, corner -> sum + points[corner] } * (1f / face.corners.size) }

    init {
        cage.faces.forEachIndexed { index, face ->
            for (corner in face.corners.indices) {
                edges.getOrPut(face.edgeAfter(corner)) { newEdge(face.corners[corner], face.cornerAfter(corner)) }.faces += index
                facesAt[face.corners[corner]] += index
            }
        }
    }

    private fun Cage.Face.cornerAfter(corner: Int): Int = corners[(corner + 1) % corners.size]

    private fun Cage.Face.edgeAfter(corner: Int): Long = edgeOf(corners[corner], cornerAfter(corner))

    private fun newEdge(a: Int, b: Int) = Edge(a, b, cage.sharpnessOf(edgeOf(a, b))).also {
        edgesAt[a] += it
        edgesAt[b] += it
    }

    fun result(): Cage {
        val smooth = Cage()
        points.indices.forEach { smooth.point(movedCorner(it)) }
        edges.values.forEach { it.middle = smooth.point(newMiddle(it)) }
        cage.faces.forEachIndexed { index, face ->
            val center = smooth.point(centers[index])
            val middles = IntArray(face.corners.size) { edges.getValue(face.edgeAfter(it)).middle }
            face.corners.forEachIndexed { corner, point -> smooth.face(point, middles[corner], center, middles[(corner + middles.lastIndex) % middles.size], face.skin) }
        }
        edges.values.filter { it.sharpness > 1 }.forEach { edge -> smooth.crease(intArrayOf(edge.a, edge.middle, edge.b), edge.sharpness - 1) }
        points.indices.forEach { smooth.pin(it, cage.pinnedFor(it) - 1) }
        cage.seams.forEach { smooth.seam(withMiddles(it)) }
        return smooth
    }

    private fun newMiddle(edge: Edge): Point3 {
        val ends = points[edge.a] + points[edge.b]
        return if (edge.isSharp) ends * 0.5f else (ends + centers[edge.faces[0]] + centers[edge.faces[1]]) * 0.25f
    }

    private fun movedCorner(corner: Int): Point3 {
        val here = points[corner]
        val around = edgesAt[corner]
        val sharp = around.filter { it.isSharp }
        if (around.isEmpty() || sharp.size > 2 || cage.pinnedFor(corner) > 0) return here
        if (sharp.size == 2) return here * 0.75f + (otherEnd(sharp[0], corner) + otherEnd(sharp[1], corner)) * 0.125f
        val count = around.size.toFloat()
        val center = facesAt[corner].fold(Point3.Zero) { sum, face -> sum + centers[face] } * (1f / count)
        val middle = around.fold(here) { sum, edge -> sum + otherEnd(edge, corner) * (1f / count) } * 0.5f
        return (center + middle * 2f + here * (count - 3f)) * (1f / count)
    }

    private fun otherEnd(edge: Edge, corner: Int): Point3 = points[if (edge.a == corner) edge.b else edge.a]

    private fun withMiddles(line: IntArray) = IntArray(line.size * 2 - 1) { index ->
        if (index % 2 == 0) line[index / 2] else edges.getValue(edgeOf(line[index / 2], line[index / 2 + 1])).middle
    }
}
