package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.abs
import kotlin.math.exp

/** [turn] and [turnSpeed] as in [Turning], both 0 as long as the tires hold. */
data class CarState(val x: Double, val place: Double, val speed: Double, val sideways: Double, val turn: Double = 0.0, val turnSpeed: Double = 0.0) {
    val isSliding: Boolean get() = turn != 0.0 || turnSpeed != 0.0

    /** Across the road: a car that slides takes more room. */
    fun widthOf(car: CarValues): Double = extentOf(CAR_WIDTH, car.length, turn)

    fun lengthOf(car: CarValues): Double = extentOf(car.length, CAR_WIDTH, turn)

    /** False: beyond the rail, on a shortcut. */
    fun isOnRoad(lanes: Int): Boolean = abs(x) <= railX(lanes)

    /** The boost fills there. */
    fun isOnWrongSide(lanes: Int): Boolean = x < 0 && isOnRoad(lanes)
}

/** What the driver does. [steer] from -1 (left) to 1 (right). */
data class Controls(val steer: Double = 0.0, val hasGas: Boolean = false, val hasBrake: Boolean = false)

/** What happened while driving on. */
class DriveEvents {
    val hits = mutableListOf<Hit>()
    val closePasses = mutableListOf<ClosePass>()
}

/** The same for everybody in a race. [isPaceRising] in a race without a line, [lanes] for each direction. */
data class RaceRules(val isPaceRising: Boolean = false, val lanes: Int = NORMAL_LANES, val impact: CrashImpact = CrashImpact.HARD, val road: RacerRoad = STRAIGHT_ROAD) {
    val shortcuts = RacerShortcuts(road, lanes)

    /** Nobody drives slower than this at [millis] and [place], the same for everybody. */
    fun lowestAt(millis: Long, place: Double): Double = minOf(lowestSpeed(millis, isPaceRising), road.mostPaceAt(place)).coerceAtLeast(MIN_SPEED)
}

/** One car: the own one on a phone, or one of a computer driver on the server. */
class RacerCar(start: CarState, private val values: CarValues, startAt: Long = 0, private val rules: RaceRules = RaceRules()) {
    var state = start
        private set

    /** [advance] has come this far. */
    var time = startAt
        private set
    var controls = Controls()

    private val lowest: Double get() = rules.lowestAt(time, state.place)

    /** Of the top speed, less after hard hits. */
    var power = 1.0
        private set

    /** 0 to 1. */
    var boostFill = 0.0
        private set
    var boostUntil = 0L
        private set
    var spinUntil = 0L
        private set
    var protectedUntil = 0L
        private set

    /** By the wheel and the bend, from the [direction] on. */
    private var steered = Steered(wheel = start.sideways)

    /** From rams and scrapes, on top of the steering. */
    private var push = 0.0

    /** Of the lane that the car follows, see [RacerShortcuts.directionAt]: the way that leaves the road there or comes back. */
    private var direction = rules.shortcuts.directionAt(start.place, start.x)

    /** The vehicles the car is inside of, and until when that is no new hit. */
    private val touching = HashMap<Int, Long>()

    /** The smallest gap to every vehicle that is level with the car. */
    private val passing = HashMap<Int, Double>()

    /** Oncoming ones that were hit without being the end: the way out of them is no new hit. */
    private val grazed = HashSet<Int>()

    /** Trees and logs, each only once. */
    private val struck = HashSet<Int>()
    private var isAtRail = false
    private var railHitAgainAt = 0L
    private var pressedUntil = 0L

    fun isBoosting(millis: Long): Boolean = millis < boostUntil
    fun isSpinning(millis: Long): Boolean = millis < spinUntil
    fun isProtected(millis: Long): Boolean = millis < protectedUntil

    /** False: not full yet. */
    fun boost(): Boolean {
        if (boostFill < 1) return false
        boostFill = 0.0
        boostUntil = time + BOOST_MS
        return true
    }

    /** By another car. A hard push from the side takes away the control for a moment. With [turning] (see [turningBy]) the car starts to slide instead. */
    fun pushed(sideways: Double, forward: Double, turning: Double = 0.0) {
        push += sideways
        state = state.copy(speed = (state.speed + forward).coerceIn(lowest, values.boostSpeed))
        if (turning == 0.0) {
            spinUntil = maxOf(spinUntil, time + spinMillis(minOf(1.0, abs(sideways) / RAM_MOST), rules.impact))
        } else {
            boostUntil = time
            state = state.copy(turnSpeed = turning)
        }
    }

    /** To where the server says the car is. Boost, spin and protection go on. */
    fun putTo(next: CarState, at: Long) {
        state = next
        time = at
        direction = rules.shortcuts.directionAt(next.place, next.x)
        stopSideways()
        touching.clear()
        passing.clear()
        isAtRail = false
    }

    /** Drives on to [until] through the [vehicles]. A deadly HEAD_ON ends it at once. */
    fun advance(until: Long, vehicles: Collection<Vehicle>): DriveEvents {
        val events = DriveEvents()
        while (time < until && events.hits.none { isDeadly(it.kind, it.strength, rules.impact) }) {
            val millis = minOf(STEP_MS, until - time)
            val before = state
            move(millis / 1000.0)
            time += millis
            meetRail(events)
            rules.shortcuts.at(state.place)?.obstacles?.forEach { meet(it, millis / 1000.0, events) }
            for (vehicle in vehicles) meet(vehicle, before, time - millis, events)
        }
        return events
    }

    private fun move(seconds: Double) {
        val bend = rules.shortcuts.bendAt(state.place, state.x)
        if (state.isSliding) return slide(seconds, bend)
        val isSpinning = isSpinning(time)
        val hasGas = controls.hasGas && !isSpinning
        val speed = speedAfter(state.speed, seconds, hasGas, controls.hasBrake, isBoosting(time), values, lowest, power, rules.road.slopeAt(state.place))
        // The way into a shortcut is a bend like every other one, only from the direction of the road
        val turned = rules.shortcuts.directionAt(state.place, state.x)
        val wayBend = (turned - direction) / (speed * seconds)
        steered = steeredAfter(steered, controls.steer, speed, bend + wayBend, values, seconds, control = if (isSpinning) SPIN_CONTROL else 1.0)
        direction = turned
        push *= exp(-seconds / PUSH_FADE)
        if (state.isOnWrongSide(rules.lanes) && speed >= CLOSE_PASS_SPEED) fill(WRONG_SIDE_FILL * seconds)
        go(speed, seconds)
    }

    /** The gas only helps as far as the car points along the road. */
    private fun slide(seconds: Double, bend: Double) {
        val turning = turnAfter(state.turn, state.turnSpeed, controls.steer, state.speed, bend, seconds)
        val hasGas = controls.hasGas && abs(turning.turn) < SLIDE_HAS_GAS
        val speed = speedInSlide(speedAfter(state.speed, seconds, hasGas, controls.hasBrake, isBoosting = false, values, lowest, power, rules.road.slopeAt(state.place)), turning.turn, seconds, lowest)
        val wanted = sidewaysInSlide(controls.steer, speed, turning.turn, values)
        steered = Steered(wheel = wanted + (steered.sideways - wanted) * exp(-seconds / STEER_DELAY))
        push *= exp(-seconds / PUSH_FADE)
        go(speed, seconds, turning)
    }

    private fun go(speed: Double, seconds: Double, turning: Turning = Turning(0.0, 0.0)) {
        val place = state.place + (state.speed + speed) / 2 * seconds * rules.shortcuts.gainAt(state.place, state.x)
        direction += rules.shortcuts.turnBetween(state.place, place, state.x)
        val sideways = steered.sideways + speed * direction + push
        state = CarState(state.x + sideways * seconds, place, speed, sideways, turning.turn, turning.turnSpeed)
    }

    private fun meetRail(events: DriveEvents) {
        val room = rules.shortcuts.roomAt(state.place, state.x)
        val left = room.left + state.widthOf(values) / 2
        val right = room.right - state.widthOf(values) / 2
        val isOver = state.x > right || state.x < left
        if (isOver) {
            val strength = hitStrength(HitKind.RAIL, state, vehicle = null, time)
            if (!isAtRail && time >= railHitAgainAt) {
                events.hits += Hit(time, HitKind.RAIL, vehicle = null, strength)
                railHitAgainAt = time + RAIL_PAUSE_MS
            }
            val isAgainstTip = strength > TIP_HOLDS && rules.shortcuts.isAtTip(state.place, state.x)
            val bend = rules.shortcuts.bendAt(state.place, state.x)
            if (isAgainstTip || pressedBy(isRight = state.x > right) > railPressIn(bend)) {
                loseControl(RAIL_PRESS_MS)
                pressedUntil = maxOf(pressedUntil, time + railPressMillis(bend, state.speed))
            }
            stopSideways()
            val speed = (state.speed - RAIL_BRAKE * rules.impact.share * STEP_MS / 1000.0).coerceAtLeast(lowest)
            state = state.copy(x = if (state.x > right) right else left, speed = speed)
        }
        isAtRail = isOver
        if (time < pressedUntil) state = state.copy(speed = (state.speed - RAIL_PRESS_BRAKE * STEP_MS / 1000.0).coerceAtLeast(lowest))
    }

    /** The bend against the rail on this side, or the wood beside a shortcut. Nobody may slide along it as fast as somebody who has braked. */
    private fun pressedBy(isRight: Boolean): Double {
        val bend = rules.shortcuts.bendAt(state.place, state.x)
        val isOuter = if (isRight) bend < 0 else bend > 0
        return if (isOuter) pressedOutwards(controls.steer, state.speed, bend, values) else 0.0
    }

    private fun stopSideways() {
        steered = Steered()
        push = 0.0
        state = state.copy(sideways = state.speed * direction)
    }

    private fun meet(vehicle: Vehicle, before: CarState, beforeAt: Long, events: DriveEvents) {
        if (!isLevel(state.place, state.lengthOf(values), vehicle, time)) {
            touching -= vehicle.id
            val gap = passing.remove(vehicle.id) ?: return
            if (gap !in 0.0..CLOSE_PASS_GAP || state.speed < CLOSE_PASS_SPEED) return
            events.closePasses += ClosePass(time, vehicle, gap)
            fill(closePassFill(vehicle))
            return
        }
        val width = state.widthOf(values)
        val gap = gapTo(state.x, vehicle, time, width)
        passing[vehicle.id] = minOf(gap, passing[vehicle.id] ?: gap)
        if (gap >= FREE_GAP) touching -= vehicle.id
        if (gap >= 0) return
        if (isProtected(time) && !vehicle.isHeadOn) touching[vehicle.id] = protectedUntil + PROTECTED_INSIDE_MS
        val kind = hitKind(state.x, vehicle, time, wasBeside = isLevel(before.place, before.lengthOf(values), vehicle, beforeAt), width)
        val isKnown = time < (touching[vehicle.id] ?: 0)
        if (isKnown && (kind != HitKind.HEAD_ON || vehicle.id in grazed)) {
            if (!vehicle.isHeadOn && -gap < HELD_BESIDE) holdBeside(vehicle)
            return
        }
        val strength = hitStrength(kind, state, vehicle, time)
        events.hits += Hit(time, kind, vehicle, strength)
        touching[vehicle.id] = if (kind == HitKind.REAR) time + protectedMillis(strength) + PROTECTED_INSIDE_MS else Long.MAX_VALUE
        when (kind) {
            HitKind.REAR -> crash(vehicle, strength)
            HitKind.SCRAPE -> scrape(vehicle)
            HitKind.HEAD_ON -> if (!isDeadly(kind, strength, rules.impact)) graze(vehicle, strength)
            HitKind.RAIL, HitKind.TREE, HitKind.LOG -> Unit
        }
    }

    private fun meet(obstacle: Obstacle, seconds: Double, events: DriveEvents) {
        if (obstacle.id in struck || !isAgainst(state, values, obstacle)) return
        if (obstacle.kind == ObstacleKind.MUD) {
            if (!isBoosting(time)) state = state.copy(speed = speedInMud(state.speed, seconds).coerceAtLeast(lowest))
            return
        }
        struck += obstacle.id
        if (isProtected(time)) return
        val strength = obstacleStrength(state, obstacle)
        if (obstacle.kind == ObstacleKind.LOG) {
            events.hits += Hit(time, HitKind.LOG, vehicle = null, strength, obstacle)
            state = state.copy(speed = speedAfterLog(state.speed, strength, lowest, rules.impact))
            return
        }
        events.hits += Hit(time, HitKind.TREE, vehicle = null, strength, obstacle)
        losePower(powerLost(strength))
        push += sideOf(state.x, obstacle.x) * TREE_PUSH
        state = state.copy(speed = speedAfterTree(state.speed, strength, lowest, rules.impact))
        loseControl(spinMillis(strength, rules.impact))
        protectedUntil = time + protectedMillis(strength)
    }

    /** Nobody gets through the side of a vehicle. */
    private fun holdBeside(vehicle: Vehicle) {
        val x = vehicle.xAt(time)
        stopSideways()
        state = state.copy(x = x + sideOf(state.x, x) * (state.widthOf(values) + vehicle.widthAt(time)) / 2)
    }

    private fun crash(vehicle: Vehicle, strength: Double) {
        losePower(powerLost(strength))
        state = state.copy(speed = speedAfterRear(state.speed, vehicle, strength, lowest, time, rules.impact))
        loseControl(spinMillis(strength, rules.impact))
        protectedUntil = time + protectedMillis(strength)
    }

    private fun graze(vehicle: Vehicle, strength: Double) {
        grazed += vehicle.id
        losePower(powerLost(strength))
        push = pushAfterHeadOn(state, vehicle, state.widthOf(values), time)
        state = state.copy(speed = speedAfterHeadOn(state.speed, strength, lowest, rules.impact))
        loseControl(spinMillis(strength, rules.impact))
    }

    private fun loseControl(millis: Long) {
        boostUntil = time
        spinUntil = maxOf(spinUntil, time + millis)
    }

    /** [share] is what a HARD crash leaves. */
    private fun keptOf(share: Double): Double = 1 - (1 - share) * rules.impact.share

    private fun losePower(share: Double) {
        power = maxOf(LEAST_POWER, power - share * rules.impact.damageShare)
    }

    private fun scrape(vehicle: Vehicle) {
        // On top of a ram: a strong one still shoves the car in
        push += sideOf(state.x, vehicle.xAt(time)) * SCRAPE_PUSH * rules.impact.share
        state = state.copy(speed = maxOf(lowest, state.speed * keptOf(SCRAPE_SPEED)))
    }

    private fun fill(share: Double) {
        if (!isBoosting(time)) boostFill = minOf(1.0, boostFill + share)
    }

    companion object {
        /** At the highest speed against an oncoming car about a meter. */
        const val STEP_MS = 10L
        const val SCRAPE_PUSH = 5.0

        /** Only this far beside a vehicle the next touch is a new hit. */
        const val FREE_GAP = 0.3

        /** Deeper inside, after a crash, the car drives on through it. */
        const val HELD_BESIDE = 0.5
        const val SCRAPE_SPEED = 0.85

        /** Turned less than this, in radians, the gas still works in a slide. */
        const val SLIDE_HAS_GAS = 0.2
        const val RAIL_PAUSE_MS = 500L

        /** Harder than this against the tip where a shortcut begins, and it is as bad as a sharp bend without a brake. */
        const val TIP_HOLDS = 0.35
    }
}
