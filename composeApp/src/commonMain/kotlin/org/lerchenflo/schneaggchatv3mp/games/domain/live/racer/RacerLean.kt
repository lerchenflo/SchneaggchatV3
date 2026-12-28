package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/** Side by side they stay this far inside of each other as long as one leans on the other. Without it they would touch and part again and again. */
private const val LEANS_INSIDE = 0.08

/** In meters per second, for every meter they are farther inside of each other than that. */
private const val PARTS_FASTER = 2.0

/** After a touch they come back to each other gently, up to this gap. */
const val STILL_BESIDE = 0.6
private const val SAME_SPEED_SECONDS = 0.12

/** More at once would count as a hard ram and take away the control, see [RacerCar.pushed]. */
private const val MOST_AT_ONCE = SPIN_FROM * RAM_MOST

/** So close to the rail or a vehicle nobody can push the car farther. */
private const val AT_RAIL = 0.05
private const val AT_VEHICLE = 0.02

/** Across the own nose, less than [SLIDES_FROM]. */
private const val SHOVED_MOST = 2.0

/** In radians. */
private const val TURNED_FROM = 0.45

/** [isBlockedLeft] and [isBlockedRight]: a rail or a vehicle of the traffic is right there, nobody can push it farther. [gain]: see [RacerShortcuts.wayGainAt]. */
class LeaningCar(val state: CarState, val values: CarValues, val isBlockedLeft: Boolean = false, val isBlockedRight: Boolean = false, val gain: Double = 1.0) {
    /** The sideways speed that the driver steers to: where the nose points. */
    val steersTo: Double get() = state.forward * sin(state.turn)

    /** Whoever leans on somebody goes across its own nose too, but a hit turns farther. */
    val isTurned: Boolean get() = abs(state.turn) > TURNED_FROM || abs(state.turnSpeed) > SLIDES_FROM_TURNING
}

/**
 * With the rail and the [vehicles] that are right beside the car.
 * Keywords: lean, rail, vehicle, beside, blocked, push
 */
fun leaningCar(state: CarState, values: CarValues, vehicles: Collection<Vehicle>, rules: RaceRules, millis: Long): LeaningCar {
    val room = rules.shortcuts.roomAt(state.place, state.x)
    val edge = CAR_WIDTH / 2 + AT_RAIL
    val beside = vehicles.filter { isLevel(state.place, values.length, it, millis) && gapTo(state.x, it, millis) < AT_VEHICLE }.map { it.xAt(millis) }
    return LeaningCar(
        state, values,
        isBlockedLeft = state.x <= room.left + edge || beside.any { it < state.x },
        isBlockedRight = state.x >= room.right - edge || beside.any { it > state.x },
        gain = rules.shortcuts.wayGainAt(state.place, state.x),
    )
}

/** Cars that go sideways as one. */
private class Bunch(val cars: List<LeaningCar>, val isHeld: Boolean = false) {
    val sideways: Double = if (isHeld) 0.0 else {
        val shared = cars.sumOf { it.steersTo * it.values.weight } / cars.sumOf { it.values.weight }
        // Nobody is shoved so fast that the tires give way
        if (shared > 0) minOf(shared, maxOf(0.0, cars.minOf { it.steersTo } + SHOVED_MOST)) else maxOf(shared, minOf(0.0, cars.maxOf { it.steersTo } - SHOVED_MOST))
    }

    operator fun plus(other: Bunch) = Bunch(cars + other.cars, isHeld || other.isHeld)
}

private class Touch(val left: LeaningCar, val right: LeaningCar) {
    val inside: Double = overlap(left.state.x - right.state.x, CAR_WIDTH, CAR_WIDTH)
    val isBeside: Boolean = overlap((left.state.place - right.state.place) / left.gain, left.values.length, right.values.length).let { along -> along > 0 && inside > -STILL_BESIDE && inside <= along }
}

/**
 * Whoever leans on others goes sideways with them at one speed, so all of them point the same way: between the speeds that the drivers steer to, nearer
 * to those of the heavy cars. Also three and more in a row. Pressed against a rail or a vehicle nobody goes sideways any more. Who steers away is free.
 * [touching]: pairs that have touched and not parted since. The result is what each car gets sideways for the next [seconds], only ever away from
 * others. A car that is turned takes no part, whoever touches it rams it. The phones do the same for their own car (PlayerContacts in the app), so the server only needs it for those it drives.
 * Keywords: lean, push, cars, beside, contact, sideways, bunch
 */
fun leanOnEachOther(cars: List<LeaningCar>, touching: List<Pair<LeaningCar, LeaningCar>>, seconds: Double): Map<LeaningCar, Double> {
    val touches = touching.map { (one, other) -> if (one.state.x <= other.state.x) Touch(one, other) else Touch(other, one) }.filter { it.isBeside && !it.left.isTurned && !it.right.isTurned }
    val sideways = sharedSideways(cars, touches)
    return cars.associateWith { car ->
        val fromLeft = touches.filter { it.right === car }
        val fromRight = touches.filter { it.left === car }
        val apart = (fromLeft.sumOf { it.inside - LEANS_INSIDE } - fromRight.sumOf { it.inside - LEANS_INSIDE }) * PARTS_FASTER
        // What the tires take off by themselves
        val across = car.state.sideways - car.steersTo
        val fading = across - asideAfter(across, seconds)
        val shove = (sideways.getValue(car) + apart - car.state.sideways) * (1 - exp(-seconds / SAME_SPEED_SECONDS)) + fading
        val mostLeft = if (fromRight.isEmpty() || car.isBlockedLeft) 0.0 else MOST_AT_ONCE
        val mostRight = if (fromLeft.isEmpty() || car.isBlockedRight) 0.0 else MOST_AT_ONCE
        shove.coerceIn(-mostLeft, mostRight)
    }
}

/** Joins whoever steers into the one beside it, the strongest first, until nobody does any more. */
private fun sharedSideways(cars: List<LeaningCar>, touches: List<Touch>): Map<LeaningCar, Double> {
    val bunchOf = cars.associateWith { Bunch(listOf(it)) }.toMutableMap()
    fun join(bunch: Bunch) = bunch.cars.forEach { bunchOf[it] = bunch }
    while (true) {
        cars.map(bunchOf::getValue).distinct().filter { bunch ->
            !bunch.isHeld && bunch.cars.any { bunch.sideways < 0 && it.isBlockedLeft || bunch.sideways > 0 && it.isBlockedRight }
        }.forEach { join(Bunch(it.cars, isHeld = true)) }
        val (left, right) = touches.map { bunchOf.getValue(it.left) to bunchOf.getValue(it.right) }
            .filter { (left, right) -> left !== right && left.sideways > right.sideways }.maxByOrNull { (left, right) -> left.sideways - right.sideways } ?: break
        join(left + right)
    }
    return bunchOf.mapValues { (_, bunch) -> bunch.sideways }
}
