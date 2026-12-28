package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Vehicle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.VehicleLights
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.VehicleFigure
import kotlin.math.PI
import kotlin.math.atan2

/** In meters, in the direction one looks and the other way. */
private const val SHOWN_AHEAD = 340.0
private const val SHOWN_BEHIND = 40.0
private const val LONGEST_STEP = 5f

/** In radians, about 3 degrees: when changing lanes a car only turns a little, also a slow one. */
private const val MOST_TURN = 0.055
private const val MEASURED_MILLIS = 50L

/** In meters per second, less is not braking. */
private const val SLOWER_BY = 0.5
private const val BRAKE_LIGHT_MILLIS = 1_000L

/** In meters. Longer ones hardly move when somebody runs into them. */
private const val HEAVY_FROM_LENGTH = 7.0
private const val HEAVY = 5f

/** An oncoming driver needs a moment to flash back. */
private const val FLASHES_BACK_AFTER_MILLIS = 380L
private const val FLASHES_BACK_WITHIN = 140.0

/** However often somebody flashes: as with those who make room, once in a while is enough. */
private const val ANSWERS_AGAIN_AFTER_MILLIS = 4_000L

/** The other cars on both sides of the road. */
internal class TrafficView(private val garage: Garage, private val daytime: Daytime) {
    private class Shown(val look: Garage.TrafficLook, val figure: VehicleFigure) {
        var x: Float? = null
        var place: Double? = null
        var speed: Double? = null
        var brakedAt: Long? = null
        var flashedAt: Long? = null
        val blinker = Blinker()
        var shove: Shove? = null
        var trailerSwing: TrailerSwing? = null
        var isSeen = true
    }

    private val shown = HashMap<Int, Shown>()

    /**
     * Moves everybody who is seen from [place] and parks the others. [pictureSeconds]: with slow motion.
     * Keywords: traffic, vehicles, show, move, visible, picture
     */
    fun show(race: RacerRace, place: Double, pictureSeconds: Float, reach: ViewReach) {
        val seen = reach.around(place, far = SHOWN_AHEAD, near = SHOWN_BEHIND)
        shown.values.forEach { it.isSeen = false }
        for (vehicle in race.traffic.vehicles) {
            // The wreck of a driver is still their own car, see DriverFigure
            if (vehicle.driverId?.let(race::find) != null) continue
            val at = race.shownPlaceOf(vehicle)
            if (at !in seen) continue
            val car = shown.getOrPut(vehicle.id) { garage.lookOf(vehicle).let { Shown(it, garage.fetch(it)) } }
            car.isSeen = true
            car.move(vehicle, at, race.now, pictureSeconds)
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

    fun showTo(eye: Point3, watched: Point3) = shown.values.forEach { it.figure.showTo(eye, watched) }

    /** Those who come towards somebody with flashing lights answer. */
    fun answer(race: RacerRace, flasherPlace: Double) {
        race.traffic.vehicles
            .filter { it.isOncoming && it.placeAt(race.now) - flasherPlace in 0.0..FLASHES_BACK_WITHIN }
            .mapNotNull { shown[it.id] }
            .filter { figure -> figure.flashedAt.let { it == null || race.now - it > ANSWERS_AGAIN_AFTER_MILLIS } }
            .forEach { it.flashedAt = race.now + FLASHES_BACK_AFTER_MILLIS }
    }

    /** [draw]: with the middle of every car that slides over the road right now. */
    fun forEachSliding(race: RacerRace, draw: (x: Float, z: Float, speed: Float) -> Unit) = race.traffic.vehicles.forEach { vehicle ->
        val slide = vehicle.slide?.takeIf { race.now < it.endsAt } ?: return@forEach
        val car = shown[vehicle.id] ?: return@forEach
        draw(car.x ?: return@forEach, toWorldZ(car.place ?: return@forEach), (vehicle.speed * slide.speedLeftAt(race.now)).toFloat())
    }

    /** Somebody ran into it. */
    fun shove(vehicle: Vehicle, crash: Crash) {
        val car = shown[vehicle.id] ?: return
        val shove = car.shove ?: Shove(weight = if (vehicle.kind.length > HEAVY_FROM_LENGTH) HEAVY else 1f).also { car.shove = it }
        shove.start(crash)
    }

    private fun Shown.move(vehicle: Vehicle, at: Double, now: Long, pictureSeconds: Float) {
        val nextX = vehicle.xAt(now).toFloat()
        val driven = (at - (place ?: at)).toFloat().let { if (vehicle.isOncoming) -it else it }
        x = nextX
        place = at
        if (vehicle.speed < (speed ?: 0.0) - SLOWER_BY) brakedAt = now
        speed = vehicle.speed
        shove?.follow(pictureSeconds)
        val turn = headingOf(vehicle, now) + (shove?.turn ?: 0f)
        val swing = trailerSwing ?: TrailerSwing(turn).also { trailerSwing = it }
        figure.moveTo(
            nextX,
            toWorldZ(at) - (shove?.along ?: 0f),
            turn = turn,
            pitch = shove?.pitch ?: 0f,
            driven = driven.coerceIn(0f, LONGEST_STEP),
            trailerTurn = swing.follow(turn, pictureSeconds),
        )
        figure.switch(lightsOf(vehicle, now))
        figure.isShown = true
    }

    /** Below 0 is clockwise, seen from above. */
    private fun headingOf(vehicle: Vehicle, now: Long): Float {
        val ahead = if (vehicle.isOncoming) PI.toFloat() else 0f
        vehicle.slide?.let { return ahead - (it.roundsAt(now) * 2 * PI).toFloat() }
        val sideSpeed = (vehicle.xAt(now + MEASURED_MILLIS) - vehicle.xAt(now - MEASURED_MILLIS)) * 1000 / (2 * MEASURED_MILLIS)
        val aside = atan2(sideSpeed, vehicle.speed).coerceIn(-MOST_TURN, MOST_TURN).toFloat()
        return if (vehicle.isOncoming) ahead + aside else -aside
    }

    private fun Shown.lightsOf(vehicle: Vehicle, now: Long): VehicleLights = daytime.lights(
        isBraking = vehicle.slide != null || brakedAt.let { it != null && now - it < BRAKE_LIGHT_MILLIS },
        isFlashing = isFlashing(now, flashedAt),
        signal = blinker.lit(signalOf(vehicle, now), now),
    )

    private fun signalOf(vehicle: Vehicle, now: Long): Signal {
        if (vehicle.hasHazards) return Signal.HAZARDS
        val change = vehicle.change?.takeIf { vehicle.isIndicating(now) } ?: return Signal.NONE
        // Lanes are counted from the middle of the road, so a higher one is always to the right of the driver
        return if (change.to < vehicle.lane) Signal.LEFT else Signal.RIGHT
    }
}
