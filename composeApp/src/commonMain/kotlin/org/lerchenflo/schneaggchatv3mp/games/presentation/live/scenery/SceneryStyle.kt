package org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Finish
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshBuilder

/**
 * How a game paints the houses, plants, animals and farm things of this folder: every game builds the same shapes with its own style. Colors that only one kind of
 * thing has, like the skin of a cow, are given to that thing.
 */
internal class SceneryStyle(
    val trunk: Color,
    val darkWood: Color,
    val lightWood: Color,
    val plaster: Color,
    val iron: Color,
    val stone: Color,
    val tire: Color,
    val hay: Color,
    val hayEnd: Color,
    val brass: Color,
    val pane: Color,
    val lamp: Color,
    val marks: SceneryMarks,
)

/**
 * What a game writes into the corners of these surfaces, see `glow` in [MeshBuilder]. For the material of the
 * stage it is how much they glow, for a lacquer the number of a [Finish]. So a shape never writes such a number itself.
 */
internal class SceneryMarks(val leaves: Float, val petals: Float, val brass: Float, val water: Float, val pane: Float, val lamp: Float)

internal val BothSides = listOf(-1f, 1f)
