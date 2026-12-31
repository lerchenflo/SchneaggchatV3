package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import io.github.erkko68.filament.MaterialInstance
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.cow
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.hayBale
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.scenery.hayCart
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.FigurePool
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LitThings
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import kotlin.math.atan2
import kotlin.math.hypot

/** Farther away than this from the followed car nothing of it is shown, and hidden again a bit later. In meters. */
private const val SHOWN_WITHIN = 280f
private const val HIDDEN_FROM = 310f

/** A cow looks so many seconds ahead whether a car comes so close to it, in meters, and walks away from its way. */
private const val SEES_SECONDS = 2.6f
private const val WANTED_ROOM = 4.5f
private const val SLOWEST_THREAT = 2f

/** In meters per second: how fast it runs, and at most when a car turns towards it in the last moment. */
private const val RUNS = 4f
private const val RUNS_FASTEST = 16f

/** Nobody ever gets nearer to it than this. */
private const val NEAREST = 2.6f

private val CowSkins = listOf(Color(0xFF6E5844), Color(0xFF8C7660), Color(0xFF55453A))

internal enum class FieldKind { HAY, HAY_CART, COW }

/**
 * Something on the land that is no part of the ground, because it can burst or walk. [at] is its place in the world of the picture, [riseEast] and [riseSouth] how much the ground
 * rises there in a meter. The [LandShape] works them out, the [FieldThings] show them.
 */
internal class FieldThing(val kind: FieldKind, val id: Int, val at: Point3, val turn: Float, val riseEast: Float = 0f, val riseSouth: Float = 0f)

/** A car near the fields, in the world of the picture: where it is, and how fast it goes to the east ([Point3.x]) and to the south ([Point3.z]). */
internal class Passerby(val at: Point3, val speed: Point3)

/** Hay and cows around the followed car, tile by tile. */
internal class FieldThings(stage: RunnerStage, paint: MaterialInstance) {
    private inner class Shown(val thing: FieldThing) {
        private val pool = if (thing.kind == FieldKind.COW) cows[thing.id.mod(cows.size)] else if (thing.kind == FieldKind.HAY) bales else carts
        private var figure: StageThing? = null
        private var x = thing.at.x
        private var z = thing.at.z
        private var turn = thing.turn

        fun show(here: Point3, passersby: List<Passerby>, seconds: Float, hasCows: Boolean) {
            val distance = hypot(x - here.x, z - here.z)
            val isWanted = distance < (if (figure == null) SHOWN_WITHIN else HIDDEN_FROM) && (hasCows || thing.kind != FieldKind.COW)
            if (!isWanted) return hide()
            val hasMoved = thing.kind == FieldKind.COW && passersby.count { avoid(it, seconds) } > 0
            if (figure != null && !hasMoved) return
            val shown = figure ?: pool.take().also { figure = it }
            shown.stand(x, thing.at.y + (x - thing.at.x) * thing.riseEast + (z - thing.at.z) * thing.riseSouth, z, turn)
        }

        fun hide() {
            figure?.let(pool::giveBack)
            figure = null
        }

        /**
         * The cow gets out of the way of a [car], true if it has moved.
         * Keywords: cow, avoid, flee, run, car, way, animal
         */
        private fun avoid(car: Passerby, seconds: Float): Boolean {
            val fromCar = Point3(x - car.at.x, 0f, z - car.at.z)
            val speed = hypot(car.speed.x, car.speed.z)
            // When the car is closest, and where the cow is then, seen from it
            val until = if (speed < SLOWEST_THREAT) 0f else ((fromCar.x * car.speed.x + fromCar.z * car.speed.z) / (speed * speed)).coerceAtLeast(0f)
            if (until > SEES_SECONDS) return false
            val missed = fromCar - Point3(car.speed.x, 0f, car.speed.z) * until
            val room = missed.length
            if (room >= WANTED_ROOM) return false
            val away = when {
                room > 0.05f -> missed * (1 / room)
                speed > 0f -> Point3(-car.speed.z / speed, 0f, car.speed.x / speed)
                else -> Point3(1f, 0f, 0f)
            }
            val step = ((WANTED_ROOM - room) / until.coerceAtLeast(0.05f)).coerceIn(RUNS, RUNS_FASTEST) * seconds
            // However late it saw the car
            val pushed = if (until == 0f) (NEAREST - room).coerceAtLeast(0f) else 0f
            x += away.x * maxOf(step, pushed)
            z += away.z * maxOf(step, pushed)
            // It is built looking to the left
            turn = atan2(away.z, -away.x)
            return true
        }
    }

    private val bales = FigurePool(stage, stage.mesh(meshShape { hayBale(RacerStyle) }), paint = paint, litAs = LitThings.ROAD)
    private val carts = FigurePool(stage, stage.mesh(meshShape { hayCart(RacerStyle) }), paint = paint, litAs = LitThings.ROAD)
    private val cows = CowSkins.map { skin -> FigurePool(stage, stage.mesh(meshShape { cow(RacerStyle, skin) }), paint = paint, litAs = LitThings.ROAD) }
    private val shown = HashMap<LandTile, List<Shown>>()

    /**
     * The [things] of a tile are there from now on.
     * Keywords: put, tile, hay, cows, field, add
     */
    fun put(tile: LandTile, things: List<FieldThing>) {
        shown[tile] = things.map(::Shown)
    }

    /**
     * The car has left this tile far behind.
     * Keywords: remove, tile, hay, cows, field, hide
     */
    fun remove(tile: LandTile) {
        shown.remove(tile)?.forEach { it.hide() }
    }

    /**
     * Shows what is near [here], and lets the cows step aside from the [passersby]. [hasBurst]: whether the hay with this id is gone. [hasCows]: not on slow devices.
     * Keywords: show, hay, cows, field, near, step aside
     */
    fun show(here: Point3, passersby: List<Passerby>, seconds: Float, hasCows: Boolean, hasBurst: (Int) -> Boolean) = shown.values.forEach { things ->
        for (thing in things) if (thing.thing.kind != FieldKind.COW && hasBurst(thing.thing.id)) thing.hide() else thing.show(here, passersby, seconds, hasCows)
    }
}
