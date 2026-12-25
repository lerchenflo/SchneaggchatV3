package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.scenery

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerScene
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.MeshBuilder
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageMood

/** What a part of the world looks like. Everything that is different from one to the next is in here. */
internal class SceneLook(
    val mood: StageMood,
    val ground: GroundColors,
    /** How high the hills are, 1 is usual. Null where walls stand beside the road. */
    val hills: Float?,
    /** Both sides of the road, as long as a piece of ground. Drawn several times, always a bit different. */
    val scenery: MeshBuilder.(Roadside) -> Unit,
    /** Everybody runs through it where the scene begins. */
    val gate: MeshBuilder.() -> Unit,
)

internal class GroundColors(
    val surface: RoadSurface,
    val land: Color,
    val darkLand: Color,
    val road: Color,
    val darkRoad: Color,
    val joint: Color,
    val line: Color,
    /** From 0 to 1, for lines that are seen in the dark. */
    val lineGlow: Float = 0f,
    val curb: Color,
    val darkCurb: Color,
    val stone: Color,
    /** Null where nothing grows. */
    val tuft: Color?,
)

internal val RunnerScene.look: SceneLook
    get() = when (this) {
        RunnerScene.MEADOW -> Meadow
        RunnerScene.VILLAGE -> Village
        RunnerScene.TUNNEL -> Tunnel
        RunnerScene.FOREST -> Forest
        RunnerScene.SNOW -> Snow
    }
