package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LAND_ENDS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LAND_TILE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.MapSpot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerCourse
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerLand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRoad
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Shortcut
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LitThings
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot

/** From the followed car, in meters: tiles whose middle is nearer are shown. On a pass there are legs on all sides. */
private const val SHOWN_WITHIN = 520.0
private const val SHOWN_WITHIN_ON_PASS = 430.0

/** What is so much farther away again is given back. */
private const val KEPT_WITHIN = 120.0

/** Along the road there is land beside every so many meters of it. */
private const val ROAD_STEP = 60
private const val LOOKED_FOR_ALONG = 1_500

/** What is seen changes only after the car has moved so far. */
private const val LOOKED_AGAIN_AFTER = 20.0

/** The land around the followed car, see [LandShape]. It is worked out beside the pictures, one tile after the other. */
internal class LandView(private val stage: RunnerStage, private val road: RacerRoad, ways: List<Shortcut>, lanes: Int, workshop: CoroutineScope, hasLot: Boolean = false, hasFence: Boolean = false) {
    private class Finished(val tile: LandTile, val shapes: LandShape.Shapes?)

    /** Used again for another tile when the car has left this one behind. */
    private class Slot(val ground: StageThing, val trees: StageThing) {
        var meshes: List<StageMesh> = emptyList()
    }

    private val paint = stage.createLacquer(LightColor(1f, 1f, 1f))
    // With the ways: x of somebody on one is not measured from the road
    private val course = RacerCourse(road, ways)
    private val ordered = Channel<LandTile>(Channel.CONFLATED)
    private val finished = Channel<Finished>(Channel.UNLIMITED)
    private val shown = HashMap<LandTile, Slot>()
    private val free = ArrayDeque<Slot>()
    private val fields = FieldThings(stage, paint)

    /** Beside the road, but nothing of it is within the land. */
    private val empty = HashSet<LandTile>()
    private var isWorking = false
    private var lookedFrom: MapSpot? = null
    private var missing = ArrayDeque<LandTile>()

    init {
        workshop.launch(Dispatchers.Default) {
            val shape = LandShape(road, ways, lanes, hasLot, hasFence)
            for (tile in ordered) finished.send(Finished(tile, shape.shapesOf(tile)))
        }
    }

    /**
     * Shows the land around a car at this [place] and [x], and gives back what it has left behind.
     * Keywords: land, show, tiles, near, place
     */
    fun show(place: Double, x: Double) {
        val here = course.toMap(place, x)
        if (lookedFrom.let { it == null || hypot(it.east - here.east, it.north - here.north) > LOOKED_AGAIN_AFTER }) lookAround(here, place)
        finished.tryReceive().getOrNull()?.let(::put)
        if (isWorking) return
        val next = missing.removeFirstOrNull() ?: return
        isWorking = true
        ordered.trySend(next)
    }

    /**
     * Moves what stands on the fields. The cows step aside from the [cars], hay that is gone in the [ground] of the race is hidden.
     * Keywords: fields, hay, cows, cars, move, step aside
     */
    fun showFields(place: Double, x: Double, cars: List<CarState>, ground: RacerLand?, seconds: Float) {
        val here = course.toMap(place, x).let { Point3(it.east.toFloat(), 0f, -it.north.toFloat()) }
        fields.show(here, cars.map(::passerby), seconds, hasCows = stage.quality.surroundings == Surroundings.EVERYTHING) { ground?.hasBurst(it) == true }
    }

    private fun passerby(car: CarState): Passerby {
        val at = course.toMap(car.place, car.x)
        val toEast = course.aheadEast * car.speed + course.aheadNorth * car.sideways
        val toNorth = course.aheadNorth * car.speed - course.aheadEast * car.sideways
        return Passerby(Point3(at.east.toFloat(), 0f, -at.north.toFloat()), speed = Point3(toEast.toFloat(), 0f, -toNorth.toFloat()))
    }

    private fun lookAround(here: MapSpot, place: Double) {
        lookedFrom = here
        val within = if (road.hairpins.isEmpty()) SHOWN_WITHIN else SHOWN_WITHIN_ON_PASS
        shown.filter { (tile, _) -> tile.distanceTo(here) > within + KEPT_WITHIN }.forEach { (tile, slot) -> giveBack(tile, slot) }
        missing = ArrayDeque(tilesBeside(place, here).filter { it !in shown && it !in empty && it.distanceTo(here) < within }.sortedBy { it.distanceTo(here) })
    }

    private fun LandTile.distanceTo(spot: MapSpot): Double = hypot((east + 0.5) * LAND_TILE - spot.east, (north + 0.5) * LAND_TILE - spot.north)

    private fun tilesBeside(place: Double, here: MapSpot): Set<LandTile> {
        val tiles = HashSet<LandTile>()
        for (step in -LOOKED_FOR_ALONG..LOOKED_FOR_ALONG step ROAD_STEP) {
            course.goTo(place + step, x = 0.0)
            if (abs(course.east - here.east) > SHOWN_WITHIN + LAND_ENDS || abs(course.north - here.north) > SHOWN_WITHIN + LAND_ENDS) continue
            for (east in tileAt(course.east - LAND_ENDS)..tileAt(course.east + LAND_ENDS)) for (north in tileAt(course.north - LAND_ENDS)..tileAt(course.north + LAND_ENDS)) tiles += LandTile(east, north)
        }
        return tiles
    }

    private fun tileAt(meters: Double): Int = floor(meters / LAND_TILE).toInt()

    private fun put(made: Finished) {
        isWorking = false
        if (made.tile in shown) return
        val shapes = made.shapes ?: return empty.plusAssign(made.tile)
        val ground = stage.mesh(shapes.ground)
        val trees = if (shapes.trees.cornerCount > 0) stage.mesh(shapes.trees) else null
        val slot = free.removeFirstOrNull() ?: Slot(addThing(ground), addThing(trees ?: ground))
        slot.meshes = listOfNotNull(ground, trees)
        slot.ground.showMesh(ground, made.tile)
        trees?.let { slot.trees.showMesh(it, made.tile) }
        shown[made.tile] = slot
        fields.put(made.tile, shapes.things)
    }

    private fun addThing(mesh: StageMesh): StageThing = stage.add(mesh, paint, litAs = LitThings.ROAD)

    private fun StageThing.showMesh(mesh: StageMesh, tile: LandTile) {
        changeMesh(mesh)
        stand(tile.origin)
        isShown = true
    }

    private fun giveBack(tile: LandTile, slot: Slot) {
        shown -= tile
        fields.remove(tile)
        slot.ground.isShown = false
        slot.trees.isShown = false
        slot.meshes.forEach(stage::release)
        slot.meshes = emptyList()
        free += slot
    }
}
