package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.cage.Skin

/** A box, [base] is in the middle of its bottom. */
internal fun MeshBuilder.solid(base: Point3, width: Float, height: Float, length: Float, skin: Skin) = box(base, width, height, length, skin.color, glow = skin.finish.mark)

internal fun MeshBuilder.pipe(from: Point3, to: Point3, radius: Float, skin: Skin, sides: Int = 6) = tube(from, to, radius, radius, skin.color, sides, skin.finish.mark)
