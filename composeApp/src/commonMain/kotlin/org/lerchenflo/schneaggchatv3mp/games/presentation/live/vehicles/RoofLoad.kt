package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3

/** The colors of a [roofLoad], every game has its own. */
internal class RoofLoadLook(val rack: Color, val crate: Color, val crateTop: Color, val band: Color)

/**
 * Crates on the [roof] of a van up to [top], tied down on a rack. It is [length] long around [middle], all in meters.
 * Keywords: crates, load, roof, rack, van, cargo, mesh
 */
internal fun MeshBuilder.roofLoad(look: RoofLoadLook, roof: Float, top: Float, middle: Float, length: Float) {
    val rack = roof + 0.04f
    for (side in Sides) box(Point3(side * 0.72f, roof - 0.06f, middle), 0.07f, 0.13f, length, look.rack)
    val height = top - rack
    val front = length * 0.56f
    box(Point3(0f, rack, middle - (length - front) / 2), 1.5f, height * 0.78f, front - 0.05f, look.crate, topColor = look.crateTop)
    box(Point3(0f, rack, middle + front / 2), 1.42f, height, length - front - 0.05f, look.crate, topColor = look.crateTop)
    for (z in listOf(middle - (length - front) / 2, middle + front / 2)) {
        val bandTop = if (z < middle) height * 0.78f else height
        box(Point3(0f, rack, z), 1.54f, bandTop + 0.02f, 0.12f, look.band)
    }
}
