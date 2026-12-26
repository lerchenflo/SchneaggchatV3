package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

/**
 * How a car drives. Speeds in meters per second; [gas], [steering] and [weight] are factors, 1 is the estate. [health] is what it
 * starts with. The size for hits is the same for all.
 */
class CarValues(kmh: Int, val gas: Double, val steering: Double, val health: Int, val weight: Double) {
    val topSpeed: Double = kmh * KMH
    val boostSpeed: Double get() = topSpeed + BOOST_EXTRA
}

const val BOOST_EXTRA = 50 * KMH

private const val ESTATE = 2

/** The index is the `model` in the frames. */
val CARS: List<CarValues> = listOf(
    /* sports car */ CarValues(kmh = 260, gas = 0.85, steering = 1.10, health = 75, weight = 0.90),
    /* hatchback  */ CarValues(kmh = 220, gas = 1.10, steering = 1.10, health = 90, weight = 0.90),
    /* estate     */ CarValues(kmh = 230, gas = 1.00, steering = 1.00, health = 100, weight = 1.00),
    /* off-roader */ CarValues(kmh = 222, gas = 1.05, steering = 0.95, health = 115, weight = 1.10),
    /* pickup     */ CarValues(kmh = 225, gas = 1.02, steering = 0.92, health = 105, weight = 1.20),
    /* van        */ CarValues(kmh = 218, gas = 1.03, steering = 0.85, health = 140, weight = 1.35),
    /* tractor    */ CarValues(kmh = 192, gas = 1.40, steering = 1.15, health = 85, weight = 0.70),
)

fun carOf(model: Int): CarValues = CARS.getOrElse(model) { CARS[ESTATE] }
