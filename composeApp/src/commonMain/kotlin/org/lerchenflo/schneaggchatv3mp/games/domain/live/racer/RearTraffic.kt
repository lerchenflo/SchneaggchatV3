package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.PI
import kotlin.math.abs

/** Farther away nobody is seen in a mirror. */
private const val SEEN_BEHIND = 200.0

/** Somebody behind another car, [gap] meters between their middles, [sideways] is positive to the right. Either a [driver] or a [vehicle] of the traffic. */
class CarBehind(val driver: Drive?, val vehicle: Vehicle?, val gap: Double, val sideways: Double)

/**
 * Whoever comes from behind [car] as it is drawn now, the farthest first. Behind is where its tail points, so for one that has turned around that is
 * the traffic of the other direction.
 * Keywords: behind, mirror, rear, traffic, drivers, gap
 */
fun RacerRace.carsBehind(car: Drive): List<CarBehind> {
    // Closer than that it is no longer behind but beside
    val beside = car.values.length / 2
    val isTurnedAround = abs(car.state.turn) > PI / 2
    val direction = if (isTurnedAround) -1 else 1
    val place = car.state.place
    val x = car.state.x
    val drivers = drives.filter { it !== car && it.outAt == null }
        .map { CarBehind(driver = it, vehicle = null, gap = direction * (place - it.state.place), sideways = direction * (it.state.x - x)) }
    val vehicles = traffic.vehicles.filter { it.isOncoming == isTurnedAround }
        .map { CarBehind(driver = null, vehicle = it, gap = direction * (place - traffic.shownPlace(it, now)), sideways = direction * (it.xAt(now) - x)) }
    return (drivers + vehicles).filter { it.gap in beside..SEEN_BEHIND }.sortedByDescending { it.gap }
}
