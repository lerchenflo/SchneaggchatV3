package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.INDICATOR_MS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Vehicle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.VehicleLights
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleFigure
import kotlin.math.PI
import kotlin.math.atan2

private const val SHOWN_BEHIND = 40.0
private const val SHOWN_AHEAD = 340.0
private const val LONGEST_STEP = 5f

/** An oncoming driver needs a moment to flash back. */
private const val FLASHES_BACK_AFTER_MILLIS = 380L
private const val FLASHES_BACK_WITHIN = 140.0

/** However often somebody flashes: as with those who make room, once in a while is enough. */
private const val ANSWERS_AGAIN_AFTER_MILLIS = 4_000L

private const val SHOWN_TURN = 1.6f

/** The other cars on both sides of the road. */
internal class TrafficView(private val garage: Garage, private val daytime: Daytime) {
    private class Shown(val look: Garage.TrafficLook, val figure: VehicleFigure) {
        var x: Float? = null
        var place: Double? = null
        var flashedAt: Long? = null
        var isSeen = true
    }

    private val shown = HashMap<Int, Shown>()

    fun show(race: RacerRace, place: Double, seconds: Float) {
        shown.values.forEach { it.isSeen = false }
        for (vehicle in race.traffic.vehicles) {
            val at = race.traffic.shownPlace(vehicle, race.now)
            if (at - place !in -SHOWN_BEHIND..SHOWN_AHEAD) continue
            val car = shown.getOrPut(vehicle.id) { garage.lookOf(vehicle).let { Shown(it, garage.fetch(it)) } }
            car.isSeen = true
            car.move(vehicle, at, race.now, seconds)
        }
        parkUnseen()
    }

    fun clear() {
        shown.values.forEach { it.isSeen = false }
        parkUnseen()
    }

    private fun parkUnseen() = shown.values.removeAll { car ->
        if (!car.isSeen) garage.park(car.look, car.figure)
        !car.isSeen
    }

    fun showTo(eye: Point3, watchedZ: Float) = shown.values.forEach { it.figure.showTo(eye, watchedZ) }

    /** Those who come towards somebody with flashing lights answer. */
    fun answer(race: RacerRace, flasherPlace: Double) {
        race.traffic.vehicles
            .filter { it.isOncoming && it.placeAt(race.now) - flasherPlace in 0.0..FLASHES_BACK_WITHIN }
            .mapNotNull { shown[it.id] }
            .filter { figure -> figure.flashedAt.let { it == null || race.now - it > ANSWERS_AGAIN_AFTER_MILLIS } }
            .forEach { it.flashedAt = race.now + FLASHES_BACK_AFTER_MILLIS }
    }

    private fun Shown.move(vehicle: Vehicle, at: Double, now: Long, seconds: Float) {
        val nextX = vehicle.xAt(now).toFloat()
        val sideSpeed = if (seconds > 0f) (nextX - (x ?: nextX)) / seconds else 0f
        val driven = (at - (place ?: at)).toFloat().let { if (vehicle.isOncoming) -it else it }
        x = nextX
        place = at
        figure.moveTo(nextX, toWorldZ(at), turn = headingOf(vehicle, sideSpeed), driven = driven.coerceIn(0f, LONGEST_STEP))
        figure.switch(lightsOf(vehicle, now))
        figure.isShown = true
    }

    private fun headingOf(vehicle: Vehicle, sideSpeed: Float): Float {
        val aside = atan2(sideSpeed, vehicle.speed.toFloat()) * SHOWN_TURN
        return if (vehicle.isOncoming) PI.toFloat() + aside else -aside
    }

    private fun Shown.lightsOf(vehicle: Vehicle, now: Long): VehicleLights {
        val change = vehicle.change?.takeIf { vehicle.isIndicating(now) && isBlinkOn(now - (it.at - INDICATOR_MS)) }
        // Lanes are counted from the middle of the road, so a higher one is always to the right of the driver
        return daytime.lights(
            isFlashing = isFlashing(now, flashedAt),
            isLeftOn = change != null && change.to < vehicle.lane,
            isRightOn = change != null && change.to > vehicle.lane,
        )
    }
}
