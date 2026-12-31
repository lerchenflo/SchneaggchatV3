package org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3

internal val Snowy = Color(0xFFF7FAFE)
internal val Steel = Color(0xFF8E9BA8)
internal val DarkGlass = Color(0xFF2C3A4A)
private val Carrot = Color(0xFFF07F2E)

/**
 * A snowman with a black hat, 2.4 high. It looks at the viewer.
 * Keywords: snowman, snow, winter, hat, mesh
 */
internal fun MeshBuilder.snowman() {
    ellipsoid(Point3(0f, 0.45f, 0f), Point3(0.6f, 0.52f, 0.6f), Snowy, rings = 7, sides = 11)
    ellipsoid(Point3(0f, 1.15f, 0f), Point3(0.44f, 0.4f, 0.44f), Snowy, rings = 7, sides = 11)
    ellipsoid(Point3(0f, 1.7f, 0f), Point3(0.31f, 0.3f, 0.31f), Snowy, rings = 7, sides = 11)
    tube(Point3(0f, 1.68f, 0.28f), Point3(0f, 1.64f, 0.68f), 0.07f, 0f, Carrot, sides = 6)
    for (side in BothSides) ellipsoid(Point3(side * 0.11f, 1.79f, 0.27f), Point3(0.04f, 0.05f, 0.03f), DarkGlass, rings = 3, sides = 5)
    tube(Point3(0f, 1.94f, 0f), Point3(0f, 1.98f, 0f), 0.36f, 0.36f, DarkGlass, sides = 10)
    tube(Point3(0f, 1.98f, 0f), Point3(0f, 2.36f, 0f), 0.24f, 0.22f, DarkGlass, sides = 10)
}

/**
 * A machine that makes snow beside a piste, 1.8 high.
 * Keywords: snow, cannon, machine, piste, winter, mesh
 */
internal fun MeshBuilder.snowCannon(paint: Color) {
    tube(Point3.Zero, Point3(0f, 1.1f, 0f), 0.09f, 0.09f, Steel, sides = 6)
    for (side in BothSides) box(Point3(side * 0.4f, 0f, 0f), 0.12f, 0.1f, 1.3f, Steel)
    box(Point3(0f, 0.05f, 0f), 0.9f, 0.1f, 0.12f, Steel)
    tube(Point3(0f, 1.2f, -0.6f), Point3(0f, 1.75f, 0.7f), 0.42f, 0.5f, paint, sides = 12)
    tube(Point3(0f, 1.76f, 0.72f), Point3(0f, 1.77f, 0.75f), 0.42f, 0.42f, DarkGlass, sides = 12)
}

/**
 * The cabin of a lift, it hangs 2.9 down from its cable at zero.
 * Keywords: gondola, cabin, lift, cable, winter, mesh
 */
internal fun MeshBuilder.gondola(color: Color) {
    tube(Point3(0f, -1.2f, 0f), Point3(0f, 0.1f, 0f), 0.05f, 0.05f, Steel, sides = 5)
    box(Point3(0f, -2.9f, 0f), 1.5f, 0.7f, 1.7f, color)
    box(Point3(0f, -2.2f, 0f), 1.4f, 0.8f, 1.6f, DarkGlass)
    box(Point3(0f, -1.4f, 0f), 1.55f, 0.22f, 1.75f, color)
}
