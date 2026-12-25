package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3

/**
 * Something small with rounded edges. [corners]: the lower four counterclockwise seen from above, then the four above them.
 */
internal fun roundedBlock(corners: List<Point3>, skin: Skin, rear: Skin = skin): Cage = Cage().apply {
    corners.forEach(::point)
    face(3, 2, 1, 0, skin)
    face(4, 5, 6, 7, skin)
    // Seen from the rear, the first two corners are the near ones
    face(0, 1, 5, 4, rear)
    face(1, 2, 6, 5, skin)
    face(2, 3, 7, 6, skin)
    face(3, 0, 4, 7, skin)
    for (side in 0 until 4) {
        val next = (side + 1) % 4
        crease(side, next, SOFT)
        crease(side + 4, next + 4, SOFT)
        crease(side, side + 4, SOFT)
    }
}

/** The corners of a box around [middle], rear left, rear right, front right, front left. */
internal fun boxCorners(middle: Point3, width: Float, height: Float, length: Float): List<Point3> {
    val x = width / 2
    val y = height / 2
    val z = length / 2
    val ground = listOf(Point3(-x, -y, z), Point3(x, -y, z), Point3(x, -y, -z), Point3(-x, -y, -z))
    return (ground + ground.map { it.copy(y = y) }).map { middle + it }
}

internal fun MeshBuilder.block(middle: Point3, width: Float, height: Float, length: Float, skin: Skin, divisions: Int = 2) =
    cageSkin(roundedBlock(boxCorners(middle, width, height, length), skin).divided(divisions))
