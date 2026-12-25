package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3

/** The faces of a [cage] as triangles, soft everywhere but along its creases. [light]: how much of it gets to a place. */
internal fun MeshBuilder.cageSkin(cage: Cage, isDrawn: (Skin) -> Boolean = { true }, light: (Point3) -> Float = { 1f }) {
    val fans = NormalFans(cage)
    val drawn = HashMap<Triple<Int, Int, Skin>, Int>()
    cage.faces.forEachIndexed { index, face ->
        if (!isDrawn(face.skin)) return@forEachIndexed
        val corners = IntArray(face.corners.size) { corner ->
            val point = face.corners[corner]
            val fan = fans.at(index, corner)
            drawn.getOrPut(Triple(point, fan, face.skin)) {
                val place = cage.points[point]
                corner(place, fans.normalOf(fan), face.skin.color.dimmed(light(place)), face.skin.finish.mark)
            }
        }
        for (corner in 1 until corners.lastIndex) triangle(corners[0], corners[corner], corners[corner + 1])
    }
}

private fun Color.dimmed(light: Float) = Color(red * light, green * light, blue * light)

/** Faces that meet in a point without a crease between them are a fan and share their normal there. */
private class NormalFans(private val cage: Cage) {
    private val starts = cage.faces.runningFold(0) { start, face -> start + face.corners.size }
    private val leaders = IntArray(starts.last()) { it }
    private val normals = Array(starts.last()) { Point3.Zero }

    init {
        joinOverSoftEdges()
        cage.faces.forEachIndexed { index, face ->
            val normal = cage.normalOf(face)
            for (corner in face.corners.indices) at(index, corner).let { normals[it] = normals[it] + normal }
        }
    }

    fun at(face: Int, corner: Int): Int = leaderOf(starts[face] + corner)

    fun normalOf(fan: Int): Point3 = normals[fan].normalized()

    private fun joinOverSoftEdges() {
        val open = HashMap<Long, Pair<Int, Int>>()
        cage.faces.forEachIndexed { index, face ->
            for (corner in face.corners.indices) {
                val next = (corner + 1) % face.corners.size
                val edge = edgeOf(face.corners[corner], face.corners[next])
                if (cage.sharpnessOf(edge) > 0) continue
                val here = starts[index] + corner to starts[index] + next
                val neighbor = open.remove(edge)
                if (neighbor == null) {
                    open[edge] = here
                } else {
                    // The neighbor goes along the edge in the other direction
                    join(neighbor.first, here.second)
                    join(neighbor.second, here.first)
                }
            }
        }
    }

    private fun join(one: Int, other: Int) {
        leaders[leaderOf(one)] = leaderOf(other)
    }

    private fun leaderOf(corner: Int): Int {
        var leader = corner
        while (leaders[leader] != leader) leader = leaders[leader]
        leaders[corner] = leader
        return leader
    }
}
