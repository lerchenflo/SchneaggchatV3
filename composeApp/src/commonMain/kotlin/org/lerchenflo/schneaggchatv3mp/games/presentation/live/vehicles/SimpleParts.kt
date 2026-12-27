package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin

/** A box, [base] is in the middle of its bottom. */
internal fun MeshBuilder.solid(base: Point3, width: Float, height: Float, length: Float, skin: Skin) = box(base, width, height, length, skin.color, glow = skin.finish.mark)

internal fun MeshBuilder.pipe(from: Point3, to: Point3, radius: Float, skin: Skin, sides: Int = 6) = tube(from, to, radius, radius, skin.color, sides, skin.finish.mark)

/** Seen from the side it has the four [corners], each how far back and how high, counterclockwise when the front is on the right. [x]: its middle. */
internal fun MeshBuilder.plate(x: Float, width: Float, skin: Skin, vararg corners: Pair<Float, Float>) {
    val right = corners.map { (z, y) -> Point3(x + width / 2, y, z) }
    val left = corners.map { (z, y) -> Point3(x - width / 2, y, z) }
    fun side(a: Point3, b: Point3, c: Point3, d: Point3) = quad(a, b, c, d, skin.color, glow = skin.finish.mark)
    side(right[0], right[1], right[2], right[3])
    side(left[3], left[2], left[1], left[0])
    for (here in corners.indices) {
        val next = (here + 1) % corners.size
        side(right[here], left[here], left[next], right[next])
    }
}
