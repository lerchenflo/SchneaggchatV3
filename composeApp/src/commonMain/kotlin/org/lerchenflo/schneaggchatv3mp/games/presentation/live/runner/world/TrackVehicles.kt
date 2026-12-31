package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ObjectKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerObject
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.FigurePool
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.switchLights
import kotlin.math.abs

/** Where the track curves, a long vehicle reaches further than its shape. */
private const val BEND_ROOM = 6f
private const val COACH_EVERY = 3
private const val SHORTEST_VAN = 2.5
private const val RAMP_TOUCHES_WITHIN = 0.5

/** Shorter blocks are crates, unless they come towards the runners. */
internal val RunnerObject.isVan: Boolean get() = kind == ObjectKind.BLOCK && (speed != null || (length ?: 0.0) >= SHORTEST_VAN)

/** How much longer or shorter than its shape it has to be drawn. */
internal fun RunnerObject.vanStretch(): Double = maxOf(length ?: 0.0, SHORTEST_VAN) / VAN_LENGTH

internal fun RunnerObject.convoyStretch(): Double = (length ?: 0.0).let { it / (vehiclesFor(it) * VEHICLE_SPACING) }

/** A ramp to the front of a [platform]. */
internal fun RunnerObject.leadsTo(platform: RunnerObject): Boolean = lane == platform.lane && abs(at + (length ?: 0.0) - platform.at) < RAMP_TOUCHES_WITHIN

/** Trucks, coaches, vans and ramp trucks of the track. Those of one shape share it, whatever color they have. */
internal class TrackVehicles(private val stage: RunnerStage) {
    private val meshes = HashMap<Any, StageMesh>()
    private val pools = HashMap<Pair<Any, Color>, FigurePool>()
    private val paints = (WorldColors.parked + WorldColors.oncoming).associateWith { color ->
        stage.createLacquer(LightColor(color)).also { it.switchLights(ConvoyLights) }
    }

    private data class Van(val isOncoming: Boolean)

    private data class Convoy(val kind: ConvoyKind, val vehicles: Int, val front: ConvoyFront)

    fun van(block: RunnerObject): FigurePool = Van(isOncoming = block.speed != null).let { van ->
        poolOf(van, colorOf(block)) { vanShape(van.isOncoming) }
    }

    fun rampTruck(ramp: RunnerObject): FigurePool = poolOf(ObjectKind.RAMP, colorOf(ramp), ::rampTruckShape)

    fun convoy(platform: RunnerObject, hasRamp: Boolean): FigurePool {
        val convoy = Convoy(
            kind = if (platform.look % COACH_EVERY == 0) ConvoyKind.COACH else ConvoyKind.TRUCKS,
            vehicles = vehiclesFor(platform.length ?: 0.0),
            front = if (platform.speed != null) ConvoyFront.ONCOMING else if (hasRamp) ConvoyFront.RAMP else ConvoyFront.WALL,
        )
        return poolOf(convoy, colorOf(platform)) { convoyShape(convoy.kind, convoy.vehicles, convoy.front) }
    }

    private fun colorOf(thing: RunnerObject): Color = (if (thing.speed != null) WorldColors.oncoming else WorldColors.parked).let { it[thing.id % it.size] }

    private fun poolOf(shape: Any, color: Color, build: () -> MeshShape): FigurePool = pools.getOrPut(shape to color) {
        FigurePool(stage, mesh = meshes.getOrPut(shape) { stage.mesh(build(), BEND_ROOM) }, paint = paints.getValue(color))
    }
}
