package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

/** Farther away nobody is seen in a mirror. */
private const val SEEN_BEHIND = 200.0

/** From here on it is no longer behind but beside. */
private const val LEVEL_WITH = CAR_LENGTH / 2

/** Somebody behind another car, [gap] meters between their middles, [sideways] is positive to the right. Either a [driver] or a [vehicle] of the traffic. */
class CarBehind(val driver: Drive?, val vehicle: Vehicle?, val gap: Double, val sideways: Double)

/** Whoever comes from behind [car] as it is drawn now, the farthest first. */
fun RacerRace.carsBehind(car: Drive): List<CarBehind> {
    val place = car.state.place
    val x = car.state.x
    val drivers = drives.filter { it !== car && it.outAt == null }
        .map { CarBehind(driver = it, vehicle = null, gap = place - it.state.place, sideways = it.state.x - x) }
    val vehicles = traffic.vehicles.filter { !it.isOncoming }
        .map { CarBehind(driver = null, vehicle = it, gap = place - traffic.shownPlace(it, now), sideways = it.xAt(now) - x) }
    return (drivers + vehicles).filter { it.gap in LEVEL_WITH..SEEN_BEHIND }.sortedByDescending { it.gap }
}
