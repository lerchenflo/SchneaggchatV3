package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

/**
 * How a car drives. Speeds in meters per second; [gas], [steering] and [weight] are factors, 1 is a normal car. [health] is what it
 * starts with, [length] counts for the hits. [offRoad]: how well it does beside the asphalt, from 0 (made for the street) to 1 (as well as on it).
 */
class CarValues(kmh: Int, val length: Double, val gas: Double, val steering: Double, val health: Int, val weight: Double, val offRoad: Double = 0.0) {
    val topSpeed: Double = kmh * KMH
    val boostSpeed: Double get() = topSpeed + BOOST_EXTRA
    /** The motorcycles are the light ones. */
    val isMotorcycle: Boolean get() = weight < MOTORCYCLE_WEIGHT_BELOW
    /** A motorcycle gets through where no car does. In meters. */
    val width: Double get() = if (isMotorcycle) MOTORCYCLE_WIDTH else CAR_WIDTH

    /**
     * What is left of the grip on this [surface], from 0 to 1.
     * Keywords: grip, surface, dirt, grass, offroad, tires
     */
    fun gripOn(surface: Surface): Double = 1 - surface.grip * (1 - offRoad)

    /**
     * What is left of the top speed on this [surface], from 0 to 1.
     * Keywords: speed, surface, dirt, grass, offroad, slow
     */
    fun speedOn(surface: Surface): Double = 1 - surface.speed * (1 - offRoad)
}

const val BOOST_EXTRA = 50 * KMH

private const val ESTATE = 2

private const val MOTORCYCLE_WEIGHT_BELOW = 0.6
private const val MOTORCYCLE_WIDTH = 0.8

/** From this model on they are motorcycles. */
const val FIRST_MOTORCYCLE = 7

/** The index is the `model` in the frames. */
val CARS: List<CarValues> = listOf(
    /* sports car  */ CarValues(kmh = 221, length = 4.45, gas = 0.85, steering = 1.10, health = 75, weight = 0.90),
    /* convertible */ CarValues(kmh = 187, length = 4.01, gas = 1.10, steering = 1.10, health = 90, weight = 0.90),
    /* estate      */ CarValues(kmh = 214, length = 4.48, gas = 0.90, steering = 0.95, health = 90, weight = 1.00),
    /* off-roader  */ CarValues(kmh = 189, length = 4.55, gas = 1.05, steering = 0.95, health = 115, weight = 1.10, offRoad = 0.55),
    /* pickup      */ CarValues(kmh = 191, length = 4.95, gas = 1.02, steering = 0.92, health = 105, weight = 1.20, offRoad = 0.35),
    /* big van     */ CarValues(kmh = 185, length = 6.00, gas = 1.03, steering = 0.85, health = 140, weight = 1.35),
    /* tractor     */ CarValues(kmh = 163, length = 3.50, gas = 1.40, steering = 1.15, health = 85, weight = 0.70, offRoad = 0.55),
    /* supermoto   */ CarValues(kmh = 178, length = 2.05, gas = 1.50, steering = 1.30, health = 55, weight = 0.45, offRoad = 0.65),
    /* enduro      */ CarValues(kmh = 165, length = 2.10, gas = 1.45, steering = 1.25, health = 60, weight = 0.45, offRoad = 1.0),
)

fun carOf(model: Int): CarValues = CARS.getOrElse(model) { CARS[ESTATE] }
