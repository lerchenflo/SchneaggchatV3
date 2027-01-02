package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * [speed]: along the road, below 0 against the direction of the race. [sideways]: across it, to the right. [turn]: from the direction of the road to where the
 * nose points, from -PI to PI and positive to the right. [turnSpeed]: how fast the nose turns in the world, in a second, without the bend of the road.
 * [drift]: 1 while its driver drifts to the right, -1 to the left, else 0, see [driftedOn]. [wheelie]: how far the front wheel of a motorcycle is up, in radians.
 * [trick]: what its rider does in the air right now.
 */
data class CarState(
    val x: Double, val place: Double, val speed: Double, val sideways: Double, val turn: Double = 0.0, val turnSpeed: Double = 0.0, val drift: Int = 0, val wheelie: Double = 0.0,
    val trick: Trick = Trick.NONE,
) {
    /** Along the nose, below 0 backwards, and across it. */
    val forward: Double get() = speed * cos(turn) + sideways * sin(turn)
    val aside: Double get() = sideways * cos(turn) - speed * sin(turn)

    /** How fast the car is, below 0 when it rolls backwards: for the speed on the screen, the sound and the camera. */
    val pace: Double get() = hypot(speed, sideways) * if (forward < 0) -1 else 1

    /** On purpose and under control, never at the same time as [isSliding]. */
    val isDrifting: Boolean get() = drift != 0

    /** The tires don't hold: after a push, a hit, or turned too far. */
    val isSliding: Boolean get() = !isDrifting && (abs(aside) > SLIDES_FROM || abs(turnSpeed) > SLIDES_FROM_TURNING)

    /** Its driver could not do anything against the next hit: not even a HEAD_ON counts then, as long as the car is protected. */
    val isThrownAround: Boolean get() = isSliding || abs(turn) > PI / 2

    /** Against the direction of the race. A car that stands goes where its nose points. */
    val isWrongWay: Boolean get() = if (abs(speed) > 1) speed < 0 else abs(turn) > PI / 2

    /** From where the car moves to where its nose points. */
    val offCourse: Double get() = if (hypot(speed, sideways) < 1) 0.0 else wrapped(turn - atan2(sideways, speed))

    /** Across the road: a car that slides takes more room. */
    fun widthOf(car: CarValues): Double = extentOf(car.width, car.length, turn)

    fun lengthOf(car: CarValues): Double = extentOf(car.length, car.width, turn)

    /** False: beyond the rail, on a shortcut. */
    fun isOnRoad(lanes: Int): Boolean = abs(x) <= railX(lanes)

    /** With traffic the boost fills there, see [roadFillFor]. */
    fun isOnWrongSide(lanes: Int): Boolean = x < 0 && isOnRoad(lanes)

    /**
     * Seen from the road the car goes and points farther to the right by this [angle]: the road has turned away to the left under it.
     * Keywords: rotate, turn, road, angle, radians, velocity, nose
     */
    fun turnedBy(angle: Double): CarState = if (angle == 0.0) this else copy(
        speed = speed * cos(angle) - sideways * sin(angle), sideways = sideways * cos(angle) + speed * sin(angle), turn = wrapped(turn + angle),
    )

    /**
     * The same car with other speeds along its nose, [forward], and across it, [aside], in meters per second.
     * Keywords: velocity, forward, sideways, rotate, nose, speed
     */
    fun moving(forward: Double, aside: Double): CarState = copy(speed = forward * cos(turn) - aside * sin(turn), sideways = forward * sin(turn) + aside * cos(turn))
}

/**
 * Straight on in the world, for a short time. The place is counted along the road, so the road turns away under the car, and on the inside of a bend the car
 * gets ahead faster. The nose does not turn by itself.
 * Keywords: move, straight, step, place, extrapolate, guess, road, seconds
 */
fun CarState.straightOn(seconds: Double, shortcuts: RacerShortcuts): CarState {
    val way = speed * seconds
    val to = place + way * shortcuts.gainAt(place, x)
    val turnsAway = way * shortcuts.turnsFor(place, x)
    val aside = x + sideways * seconds
    return copy(x = shortcuts.xAfter(place, to, aside), place = to).turnedBy(shortcuts.turnBetween(place, to, aside) - turnsAway)
}

/** So far off a spot of the map its place on the road may be, in meters. */
private const val LOST_FROM = 2.0

/**
 * As [straightOn], for a car off the road: straight on over the map of the [course] and back to the nearest place of the road. x may be far out then.
 * Keywords: move, offroad, map, land, straight, step, seconds
 */
fun CarState.straightOnMap(seconds: Double, course: RacerCourse, shortcuts: RacerShortcuts): CarState = movedOnMap(speed * seconds, sideways * seconds, course, shortcuts)

/**
 * The car so many meters [ahead] in the direction of the road and [aside] to the right of it, over the map of the [course]. It keeps its speed.
 * Keywords: move, offroad, map, land, shift, meters
 */
fun CarState.movedOnMap(ahead: Double, aside: Double, course: RacerCourse, shortcuts: RacerShortcuts): CarState {
    val from = course.toMap(place, x)
    val heading = course.heading
    val east = from.east + course.aheadEast * ahead + course.aheadNorth * aside
    val north = from.north + course.aheadNorth * ahead - course.aheadEast * aside
    val to = course.toRoad(east, north, around = place)
    // The last search has left the course at the new place
    val newHeading = course.heading
    // Far inside of a hairpin there may be no place of the road that fits: then the car stops and stays, it is not thrown elsewhere
    val found = course.toMap(to.place, to.x)
    if (hypot(found.east - east, found.north - north) > LOST_FROM) return copy(speed = 0.0, sideways = 0.0)
    // Also from the land one can get onto a way, where it leaves the road
    val onRoad = copy(place = to.place, x = to.x).turnedBy(wrapped(heading - newHeading))
    if (shortcuts.xAfter(place, to.place, to.x) == to.x) return onRoad
    // Also from the land one can get onto a way, where it leaves the road or joins it. Until the car is really beside it, it keeps the numbers of the road
    val way = shortcuts.at(to.place) ?: return onRoad
    val onWay = course.toWay(way, east, north, around = way.alongAt(to.place), endsAfter = 0.0) ?: return onRoad
    // Beside the edge of the way its numbers are no longer those of the way, the car would be out at the fence
    return onWay(way, onWay).takeIf { shortcuts.holds(it.place, it.x) }?.turnedBy(wrapped(heading - course.heading)) ?: onRoad
}

/**
 * The car at a [spot] of a [way], as [RacerCourse.toWay] finds it. It keeps its speed and its direction.
 * Keywords: way, shortcut, numbers, place, convert, car
 */
private fun CarState.onWay(way: Shortcut, spot: RoadSpot): CarState = copy(place = way.leaves + spot.place * way.gain, x = way.middle + spot.x)

/** What the driver does. [steer] from -1 (left) to 1 (right). */
data class Controls(val steer: Double = 0.0, val hasGas: Boolean = false, val hasBrake: Boolean = false, val hasHandbrake: Boolean = false)

/** What happened while driving on. */
class DriveEvents {
    val hits = mutableListOf<Hit>()
    val closePasses = mutableListOf<ClosePass>()

    /** When the car has fallen off a shortcut, see [RacerShortcuts.isFallen]. It stays there until [RacerCar.putTo]. */
    var fellAt: Long? = null
        internal set
}

/**
 * The same for everybody in a race: the [road] with its [shortcuts], the [lanes] for each direction, how much a crash costs, whether there is a handbrake to
 * drift with and whether there is any traffic. Without [hasRails] the land beside the road is open, see [RacerLand]. A [RacerCar] drives by them.
 */
data class RaceRules(
    val lanes: Int = NORMAL_LANES, val impact: CrashImpact = CrashImpact.HARD, val road: RacerRoad = STRAIGHT_ROAD, val hasDrift: Boolean = true, val hasTraffic: Boolean = true,
    val hasRails: Boolean = true, val surface: RoadSurface = RoadSurface.ASPHALT,
    /** A free ride begins beside a big parking lot, see [isOnLot]. */
    val hasLot: Boolean = false,
) {
    val shortcuts = RacerShortcuts(road, lanes, isOpen = !hasRails, hasLot = hasLot)

    /** Only needed without rails. One for all cars of a race, that is why only one thread may drive them: it keeps what it has worked out. */
    val land: RacerLand by lazy { RacerLand(road, shortcuts.all, railX(lanes), hasLot) }
}

/** One car: the own one on a phone, or one of a computer driver on the server. */
class RacerCar(start: CarState, private val values: CarValues, startAt: Long = 0, private val rules: RaceRules = RaceRules()) {
    var state = start
        private set

    /** Only without rails. It keeps the place that was asked for last, so every car has its own. */
    private val course by lazy { RacerCourse(rules.road, rules.shortcuts.all) }
    private val land: RacerLand get() = rules.land

    private val isOffRoad: Boolean get() = rules.groundOf(state) == CarGround.LAND

    /** [advance] has come this far. */
    var time = startAt
        private set
    var controls = Controls()
        set(value) {
            field = if (rules.hasDrift) value else value.copy(hasHandbrake = false)
        }

    /** How fast the car was when the running drift began, in meters per second. */
    private var driftedFrom = 0.0

    /** A person drives, so the car also reacts at once, see [turnAtOnceFor]. Computer drivers don't need it. */
    var isSteeredByHand = false

    /** How fast the front wheel goes up, in radians per second, and how long ago the brake was let go, in seconds. */
    private var wheelieSpeed = 0.0

    /** When the last trick began. Whoever wants one a bit too early gets it as soon as the motorcycle is high enough, until [trickWantedUntil]. */
    private var trickSince = LONG_AGO
    private var trickWantedUntil = Long.MIN_VALUE

    /** How much of the running trick is done, from 0 to 1. */
    val trickShare: Double get() = if (state.trick == Trick.NONE) 0.0 else ((time - trickSince) / TRICK_MS.toDouble()).coerceIn(0.0, 1.0)

    private var sinceBrake = Double.MAX_VALUE

    /** How high above the land or the ramp under it the car is, in meters: after it has driven over a ramp or a crest. */
    var airHeight = 0.0
        private set

    /** How fast the car goes up, in meters per second. */
    private var climb = 0.0

    /** How fast the ground gets farther away below a flying car, in meters per second. */
    private var leavesGround = 0.0

    /** How high the ground was under the car a step ago, on the map. Null: not known, the car is on the road. */
    private var groundBefore: Double? = null
    private val isFlying: Boolean get() = airHeight > FLIES_FROM

    /** The [rampHeight] a step ago. */
    private var rampBefore = 0.0

    /** The ramp truck that the car drives up on or has just jumped off, until it is past it. */
    private var ramp: Vehicle? = null

    /** How high the ramp under the car is, in meters, 0 without one. */
    val rampHeight: Double get() = ramp?.rampHeightAt(state.place) ?: 0.0

    /** How high above the road or the land the car is, on a ramp or in the air. */
    val heightAboveRoad: Double get() = airHeight + rampHeight

    /** How the car was in the air or on a ramp at a moment, [place] and [x] as in [CarState], the others as in [RacerCar]. */
    private class Flight(val at: Long, val place: Double, val x: Double, val airHeight: Double, val climb: Double, val ramp: Vehicle?)

    /** Of the last [FLIGHTS_KEPT_MS]: news about a car are always a bit old, it goes on from the moment they are about. Empty as long as it stays on the road. */
    private val flights = ArrayDeque<Flight>()

    /** How far the wheel has turned the car at once, in radians. It is part of the [state]. */
    private var turnedAtOnce = 0.0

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

    /** Off a shortcut, nothing moves the car any more. */
    var hasFallen = false
        private set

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

    /** The rider wants a trick, which one depends on the pedals and the wheel at that moment, see [trickBy]. */
    fun trick() {
        trickWantedUntil = time + TRICK_WAITS_MS
    }

    /** Whether a trick could begin now: only on a motorcycle, and only if it stays in the air long enough for it. */
    val canTrick: Boolean
        get() = values.isMotorcycle && state.trick == Trick.NONE && !isSpinning(time) && (isFlying && airTimeLeft() >= TRICK_NEEDS_SECONDS || jumpsFor(TRICK_NEEDS_SECONDS))

    /**
     * How many seconds the car still flies if the ground goes on as steep as it is here.
     * Keywords: flight, jump, air, time, left, land
     */
    private fun airTimeLeft(): Double = (leavesGround + sqrt(leavesGround * leavesGround + 2 * FALLS * airHeight)) / FALLS

    /**
     * Whether the car is in the gap of a shortcut now and still so many [seconds] later.
     * Keywords: jump, gap, shortcut, air, time
     */
    private fun jumpsFor(seconds: Double): Boolean =
        rules.shortcuts.isInAir(state.place, state.x) && rules.shortcuts.isInAir(state.place + state.speed * seconds, state.x)

    /**
     * By another car. A hard push from the side takes away the control for a moment. With [turning] (see [turningBy]) the nose turns too.
     * Keywords: push, ram, hit, shove, spin, turn, protect
     */
    fun pushed(sideways: Double, forward: Double, turning: Double = 0.0) {
        state = state.copy(speed = (state.speed + forward).coerceIn(-values.boostSpeed, values.boostSpeed), sideways = state.sideways + sideways, turnSpeed = state.turnSpeed + turning)
        if (turning == 0.0) {
            spinUntil = maxOf(spinUntil, time + spinMillis(minOf(1.0, abs(sideways) / RAM_MOST), rules.impact))
        } else {
            boostUntil = time
            protectedUntil = maxOf(protectedUntil, time + PROTECTED_MS)
        }
        if (turning != 0.0 || isSpinning(time)) breakOffDrift()
    }

    /**
     * Somebody or something has taken the car out of its drift: now it slides.
     * Keywords: drift, end, hit, crash, slide, control
     */
    private fun breakOffDrift() {
        state = state.copy(drift = 0, wheelie = 0.0)
    }

    /**
     * To where the server says the car is. The spin goes on, and boost and protection too unless there is another [boostUntil] or [protectedUntil], in milliseconds since the start.
     * [toldHeight]: how high above the road or the land it is there, in meters, null: not known.
     * Keywords: correct, server, place, set, reset, teleport, boost, protect, height
     */
    fun putTo(next: CarState, at: Long, boostUntil: Long = this.boostUntil, protectedUntil: Long = this.protectedUntil, toldHeight: Double? = null) {
        if (at < time) flyAsAt(at)
        // A small correction does not end a jump
        if (hypot(next.place - state.place, next.x - state.x) > ENDS_A_JUMP) {
            airHeight = 0.0
            climb = 0.0
            ramp = null
        }
        if (next.isDrifting && !state.isDrifting) driftedFrom = abs(next.pace)
        state = next
        toldHeight?.let { airHeight = (it - rampHeight).coerceAtLeast(0.0) }
        rampBefore = rampHeight
        // Compared with the ground at the old place the car would seem to fall or to climb
        groundBefore = if (isOffRoad || airHeight > 0 || rampHeight > 0) groundHeight() else null
        this.boostUntil = boostUntil
        this.protectedUntil = protectedUntil
        time = at
        turnedAtOnce = 0.0
        if (next.wheelie == 0.0) wheelieSpeed = 0.0
        // The news of a trick come several times and later than it began here, it goes on then
        if (next.trick == Trick.NONE) trickSince = LONG_AGO else if (at - trickSince !in 0..TRICK_MS) trickSince = at
        touching.clear()
        passing.clear()
        isAtRail = false
        hasFallen = false
    }

    /**
     * Drives on to [until] through the [vehicles]. A deadly HEAD_ON or a fall ends it at once. [ramps]: the ramp trucks among those that the car can drive up on, also when it
     * should meet no vehicles.
     * Keywords: drive, advance, step, traffic, vehicles, ramp, hits
     */
    fun advance(until: Long, vehicles: Collection<Vehicle>, ramps: Collection<Vehicle> = vehicles.filter { it.kind == VehicleKind.RAMP_TRUCK }): DriveEvents {
        val events = DriveEvents()
        while (time < until && !hasFallen && events.hits.none { isDeadly(it.kind, it.strength, rules.impact) }) {
            val millis = minOf(STEP_MS, until - time)
            val before = state
            val known = events.hits.size
            move(millis / 1000.0)
            time += millis
            if (rules.shortcuts.isFallen(state)) {
                hasFallen = true
                events.fellAt = time
                break
            }
            followRamp(ramps)
            keepFlight()
            meetRail(events)
            rules.shortcuts.at(state.place)?.obstacles?.forEach { meet(it, millis / 1000.0, events) }
            if (isOffRoad) meetLand(millis / 1000.0, events)
            if (heightAboveRoad < OVER_A_CAR) for (vehicle in vehicles) meet(vehicle, before, time - millis, events) else passing.clear()
            throwOffAfter(events, known)
        }
        return events
    }

    /**
     * Remembers how the car flies now, see [flights].
     * Keywords: flight, remember, history, jump, ramp, time
     */
    private fun keepFlight() {
        if (airHeight > 0 || climb != 0.0 || ramp != null || flights.isNotEmpty()) flights += Flight(time, state.place, state.x, airHeight, climb, ramp)
        while (flights.isNotEmpty() && flights.first().at < time - FLIGHTS_KEPT_MS) flights.removeFirst()
    }

    /**
     * Back to how the car flew at the moment [at], also where. What came after it is forgotten.
     * Keywords: flight, back, earlier, jump, ramp, rewind, time
     */
    private fun flyAsAt(at: Long) {
        while (flights.isNotEmpty() && flights.last().at > at) flights.removeLast()
        val then = flights.lastOrNull()
        airHeight = then?.airHeight ?: 0.0
        climb = then?.climb ?: 0.0
        ramp = then?.ramp
        if (then != null) state = state.copy(place = then.place, x = then.x)
    }

    /**
     * Gets the car onto one of the [ramps] that it drives at from behind, keeps it on its deck and lets it go when it is past the truck.
     * Keywords: ramp, truck, jump, deck, climb, drive up
     */
    private fun followRamp(ramps: Collection<Vehicle>) {
        val length = state.lengthOf(values)
        if (ramp?.let { isLevel(state.place, length, it, time) } != true) {
            ramp = null
            val next = ramps.find { isLevel(state.place, length, it, time) && canClimb(it, length) } ?: return
            ramp = next
            // It stays as high as it is, only the ground is another one now
            groundBefore = groundBefore?.plus(rampHeight)
            airHeight = (airHeight - rampHeight).coerceAtLeast(0.0)
        }
        val truck = ramp ?: return
        val aside = state.x - truck.xAt(time)
        if (rampHeight > 0 && !isFlying && abs(aside) > RAMP_HALF_WIDTH) state = state.copy(x = truck.xAt(time) + sign(aside) * RAMP_HALF_WIDTH, sideways = 0.0)
    }

    /**
     * Whether the car comes at the ramp of a [truck] from behind, nearly straight and not beside it, or comes down on it from the air. [length] of the car in meters.
     * Keywords: ramp, truck, behind, climb, straight, land
     */
    private fun canClimb(truck: Vehicle, length: Double): Boolean {
        val nose = state.place + length / 2
        val atNose = if (nose > truck.place + truck.kind.length / 2) RAMP_TOP else truck.rampHeightAt(nose)
        return abs(state.x - truck.xAt(time)) <= RAMP_HALF_WIDTH && abs(state.turn) <= RAMP_TURNED_UP_TO && atNose <= airHeight + RAMP_STEP
    }

    /**
     * The trees, houses and hay around a car on the open land. A tree counts again when the car has been away from it.
     * Keywords: trees, houses, hay, land, near, obstacles, collision
     */
    private fun meetLand(seconds: Double, events: DriveEvents) {
        val near = treesNear(state, course, land)
        struck.removeAll { id -> id >= FIRST_TREE && near.none { it.id == id } }
        for (obstacle in near) when {
            obstacle.kind == ObstacleKind.HOUSE -> if (airHeight < OVER_A_HOUSE) meetHouse(obstacle, events)
            airHeight < (if (obstacle.kind.isHay) OVER_HAY else OVER_A_TREE) -> meet(obstacle, seconds, events)
        }
    }

    /**
     * Nobody gets into a [house]: the car is moved out of it and loses the speed into its wall. Fast enough that is a crash.
     * Keywords: house, wall, solid, crash, push out, land
     */
    private fun meetHouse(house: Obstacle, events: DriveEvents) {
        val depth = depthIn(state, values, house)
        if (depth.across <= 0 || depth.along <= 0) return
        val into = speedIntoHouse(state, values, house)
        val strength = obstacleStrength(state, values, house)
        val isCrash = into >= HOUSE_CRASH_FROM && !isProtected(time)
        if (depth.isBeside) {
            if (into > 0) state = state.copy(sideways = 0.0)
            state = state.movedOnMap(ahead = 0.0, aside = depth.across * sideOf(state.x, house.x), course, rules.shortcuts)
        } else {
            if (into > 0) state = state.copy(speed = 0.0)
            state = state.movedOnMap(ahead = depth.along * sideOf(state.place, house.place), aside = 0.0, course, rules.shortcuts)
        }
        if (!isCrash) return
        events.hits += Hit(time, HitKind.TREE, vehicle = null, strength, house)
        losePower(powerLost(strength))
        loseControl(spinMillis(strength, rules.impact))
        protectedUntil = time + protectedMillis(strength)
    }

    /**
     * Without rails one drives off a way over its edge onto the land, then the car gets the numbers of the road. Not through the walls of a tunnel, not from
     * a bridge, and not where the way is so far from the road that there is no land: a rail holds there as usual. Whether the edge is open where the car is.
     * Keywords: way, leave, edge, land, offroad, shortcut
     */
    private fun leaveWay(): Boolean {
        if (rules.hasRails) return false
        val way = rules.shortcuts.at(state.place)?.takeIf { it.isOnWay(state.place, state.x) } ?: return false
        val along = way.alongAt(state.place)
        if (way.tunnel?.contains(along) == true || way.bridge?.contains(along) == true) return false
        val room = rules.shortcuts.roomAt(state.place, state.x)
        val half = state.widthOf(values) / 2
        if (state.x in room.left + half..room.right - half) return true
        val spot = course.toMap(state.place, state.x)
        val heading = course.heading
        val height = course.height
        val to = course.toRoad(spot.east, spot.north, around = state.place)
        if (abs(to.x) > railX(rules.lanes) + FENCE_AT - half) return false
        // Past the edge the numbers of the way end. The last search has left the course at the new place of the road
        if (state.x !in room.left..room.right) {
            state = state.copy(place = to.place, x = to.x).turnedBy(wrapped(heading - course.heading))
            driveOffEdge(height)
        }
        return true
    }

    /**
     * The car has just driven off a road or a way that is [height] meters above the start of the road. Where the land is much lower, as in the hole of a jump, it falls from there.
     * Keywords: edge, fall, drop, way, road, land, height, air
     */
    private fun driveOffEdge(height: Double) {
        if (airHeight > 0 || !isOffRoad) return
        val ground = groundHeight()
        if (height - ground < FLIES_FROM) return
        groundBefore = ground
        airHeight = height - ground
        climb = 0.0
    }

    /**
     * From the land onto a way that is under the car, not into a tunnel or onto a bridge from the side.
     * Keywords: way, enter, land, offroad, shortcut, onto
     */
    private fun enterWay() {
        val way = rules.shortcuts.at(state.place)?.takeIf { state.x * it.side > railX(rules.lanes) && state.place in it.leaves..it.joins } ?: return
        val spot = course.toMap(state.place, state.x)
        val roadHeading = course.heading
        val landHeight = land.heightAt(spot.east, spot.north)
        val at = course.toWay(way, spot.east, spot.north, around = way.alongAt(state.place), endsAfter = WAY_ENDS) ?: return
        getOnto(way, at, roadHeading, landHeight)
    }

    /**
     * The car gets the numbers of the [way] when it is between its edges [at] this spot of it and as high as the land, which is [landHeight] meters above the start of the road.
     * The course has to be there.
     * Keywords: way, enter, numbers, edge, convert, shortcut
     */
    private fun getOnto(way: Shortcut, at: RoadSpot, roadHeading: Double, landHeight: Double) {
        val along = at.place
        if (way.tunnel?.contains(along) == true || way.bridge?.contains(along) == true) return
        val inner = way.innerEdgeAt(along) - ENTRY_WIDTH / 2
        if (at.x * way.side !in inner..inner + way.widthAt(along)) return
        // In the hole of a jump or below a bridge the way is far above the land, on the hill over a tunnel far below it
        if (abs(course.height - landHeight) > WAY_STEP) return
        state = state.onWay(way, at).turnedBy(wrapped(roadHeading - course.heading))
    }

    /**
     * One step of the car: it drifts or its tires hold, and it goes on. In the air only a bit of the wheel and the brake is left.
     * Keywords: step, drive, physics, drift, tires, seconds
     */
    private fun move(seconds: Double) {
        if (isFlying || rules.shortcuts.isInAir(state.place, state.x)) {
            turnOver(seconds)
            if (isFlying) steerInAir(seconds)
            goOn(seconds)
            return followGround(seconds)
        }
        if (state.trick != Trick.NONE) landTrick()
        if (values.isMotorcycle) balance(seconds)
        val isUp = state.wheelie > 0
        val side = if (isUp || isSpinning(time)) 0 else driftFrom(state, controls, controls.steer)
        if (side != 0) startDrift(side)
        if (state.isDrifting) drift(seconds) else drive(seconds)
        fill(roadFillFor(state.isOnWrongSide(rules.lanes), state.speed, rules.hasTraffic) * seconds)
        if (state.isInWheelie) fill(WHEELIE_FILL * seconds)
        goOn(seconds)
        followGround(seconds)
    }

    /**
     * Who takes off in a turn goes on turning, less and less, until only the weak turn by the wheel is left: the nose and also the way. The brake works weakly too. A car that
     * slides after a hit only flies on, and during a trick wheel and brake belong to the trick.
     * Keywords: air, fly, steer, turn, brake, jump, curve, take off
     */
    private fun steerInAir(seconds: Double) {
        if (state.isSliding) return
        val hasControl = state.trick == Trick.NONE && !isSpinning(time)
        val byWheel = if (hasControl) AIR_STEERS * turnRateFor(controls.steer.coerceIn(-1.0, 1.0), state.forward, values) else 0.0
        val turning = state.turnSpeed.coerceIn(-AIR_TURNS_AT_MOST, AIR_TURNS_AT_MOST)
        state = state.turnedBy(turning * seconds).copy(turnSpeed = byWheel + (turning - byWheel) * exp(-seconds / AIR_TURNS_SECONDS))
        if (hasControl && controls.hasBrake && state.forward > 0) state = state.moving((state.forward - AIR_BRAKES * BRAKE_FORCE * seconds).coerceAtLeast(0.0), state.aside)
    }

    /**
     * A step of a trick in the air, or the start of one. It fills the boost.
     * Keywords: trick, air, flip, spin, boost, motorcycle, jump
     */
    private fun turnOver(seconds: Double) {
        if (state.trick == Trick.NONE) {
            if (time >= trickWantedUntil || !canTrick) return
            state = state.copy(trick = trickBy(controls), wheelie = 0.0)
            trickSince = time
            trickWantedUntil = Long.MIN_VALUE
        }
        fill(TRICK_FILL * seconds)
        if (time - trickSince >= TRICK_MS) state = state.copy(trick = Trick.NONE)
    }

    /**
     * The wheels touch the ground during a trick. Nearly all the way around, or hardly begun, is fine. Else the rider falls off, but only on the own phone: for the others that comes with the news.
     * Keywords: trick, land, fall, crash, motorcycle, ground
     */
    private fun landTrick() {
        val isUpright = trickShare !in TRICK_FAILS_FROM..TRICK_FAILS_UNTIL
        state = state.copy(trick = Trick.NONE)
        if (!isUpright && isSteeredByHand) throwOff()
    }

    /**
     * The front wheel of a motorcycle: gas right after the brake lifts it, then the driver balances. Gas tips it back, the brake forward, and left alone it falls to the side
     * of the balance that it is on. Too far back the rider falls off. What nobody steers on this phone or here just comes down slowly until the next report.
     * Keywords: wheelie, balance, front wheel, gas, brake, flip, motorcycle
     */
    private fun balance(seconds: Double) {
        val isPulling = controls.hasGas && !controls.hasBrake
        if (state.wheelie == 0.0) {
            val isBeginning = isSteeredByHand && isPulling && sinceBrake <= WHEELIE_AFTER_BRAKE && canBeginWheelie()
            sinceBrake = if (controls.hasBrake) 0.0 else sinceBrake + seconds
            if (!isBeginning) return
            sinceBrake = Double.MAX_VALUE
            wheelieSpeed = WHEELIE_BEGINS_WITH
        }
        if (!isSteeredByHand) {
            state = state.copy(wheelie = (state.wheelie - WHEELIE_FADES * seconds).coerceAtLeast(0.0))
            return
        }
        val pull = if (controls.hasBrake) -WHEELIE_BRAKE else if (isPulling) WHEELIE_GAS else 0.0
        wheelieSpeed += (pull + WHEELIE_TIPS * (state.wheelie - WHEELIE_BALANCE) - WHEELIE_SLOWS * wheelieSpeed) * seconds
        if (state.isSliding || state.forward < WHEELIE_LEAST_SPEED) wheelieSpeed = -WHEELIE_DROPS
        val next = state.wheelie + wheelieSpeed * seconds
        if (next >= WHEELIE_FLIPS) throwOff() else state = state.copy(wheelie = next.coerceAtLeast(0.0))
    }

    private fun canBeginWheelie(): Boolean =
        state.forward in WHEELIE_SPEEDS && abs(controls.steer) <= WHEELIE_STEERS_UP_TO && !state.isDrifting && !state.isSliding && !isSpinning(time)

    /**
     * The speed along the nose after so many [seconds] on the rear wheel: nearly the same, only the brake takes some of it.
     * Keywords: wheelie, speed, gas, brake, keep
     */
    private fun forwardInWheelie(seconds: Double): Double =
        (state.forward + (if (controls.hasBrake) -WHEELIE_SLOWER else if (controls.hasGas) WHEELIE_FASTER else -WHEELIE_ROLL_OUT) * seconds).coerceAtLeast(0.0)

    /**
     * Off the road the car follows the ground up and down. Where that falls away faster than a car does, it flies until it meets it again. In a drift it only hops and stays down.
     * Keywords: jump, air, fly, ramp, ground, gravity, land
     */
    private fun followGround(seconds: Double) {
        // Who has jumped off the land flies on over the road and over a way, and who comes up a steep slope onto the road takes off there
        if (!isOffRoad && airHeight == 0.0 && climb < TAKES_OFF_FROM && ramp == null) {
            groundBefore = null
            climb = 0.0
            return
        }
        val ground = groundHeight()
        val before = groundBefore
        groundBefore = ground
        // At the front end of a ramp the ground is gone at once, that does not make the jump longer
        val fallenOffRamp = if (rampHeight == 0.0) rampBefore else 0.0
        rampBefore = rampHeight
        if (before == null) {
            climb = 0.0
            return
        }
        val slowed = if (isFlying) (climb - FREE_CLIMB).coerceAtLeast(0.0) * AIR_SLOWS else 0.0
        val falling = climb - (FALLS + slowed) * seconds
        val free = before + airHeight + falling * seconds
        val staysDown = state.isDrifting && !isFlying && free > ground + DRIFT_HOPS
        val height = if (staysDown) ground + DRIFT_HOPS else free
        if (height > ground) {
            leavesGround = (height - ground - airHeight - fallenOffRamp) / seconds
            airHeight = height - ground
            climb = if (staysDown) minOf(falling, 0.0) else falling
        } else {
            airHeight = 0.0
            // The ground is made of flat triangles: without the springs every edge between two would throw the car
            val rises = ((ground - before) / seconds).coerceAtMost(if (ramp != null) FREE_CLIMB else STEEPEST_CLIMB)
            climb += (rises - climb) * (seconds / SPRINGS_SECONDS).coerceAtMost(1.0)
        }
    }

    /**
     * How high the land, the road, the way or the ramp under the car is, in meters above the start of the road.
     * Keywords: height, ground, land, road, way, ramp, under
     */
    private fun groundHeight(): Double {
        course.goTo(state.place, state.x)
        return course.height + if (isOffRoad) land.liftAt(state.place, state.x) else rampHeight
    }

    /**
     * The nose turns with the wheel, and the pedals and the tires change the speed.
     * Keywords: drive, gas, brake, tires, grip, nose, seconds
     */
    private fun drive(seconds: Double) {
        turnNose(seconds)
        turnAtOnce(seconds)
        val slope = slopeAhead()
        val surface = surface()
        val strength = power * values.speedOn(surface)
        val forward = if (state.wheelie > 0 && !isBoosting(time)) forwardInWheelie(seconds) else forwardAfter(state.forward, seconds, controls.takeUnless { isSpinning(time) } ?: controls.copy(hasGas = false), isBoosting(time), values, strength, slope,
            mostGas = if (isSteeredByHand && isOffRoad) TRACTION * values.gripOn(surface) else Double.MAX_VALUE, canRoll = isSteeredByHand && !isSpinning(time), slows = surface.slows)
        // Loose ground stops a slide later
        state = state.moving(forward, asideAfter(state.aside, seconds * values.gripOn(surface)))
    }

    /**
     * How much it goes up where the nose points, off the road that of the land, on a ramp that of the ramp too.
     * Keywords: slope, steep, uphill, nose, land, road, ramp
     */
    private fun slopeAhead(): Double {
        if (!isOffRoad) return (rules.shortcuts.slopeAt(state.place, state.x) + if (rampHeight > 0) RAMP_SLOPE else 0.0) * cos(state.turn)
        val spot = course.toMap(state.place, state.x)
        return land.slopeTowards(spot, course.heading + state.turn)
    }

    /**
     * The rear wheels break loose, [side] is 1 to the right and -1 to the left.
     * Keywords: drift, start, handbrake, side, rear
     */
    private fun startDrift(side: Int) {
        state = state.copy(drift = side)
        turnedAtOnce = 0.0
        driftedFrom = abs(state.pace)
    }

    /**
     * A step of a drift. It fills the boost. Without one the car stays about as fast as it came.
     * Keywords: drift, step, boost, fill, speed, seconds
     */
    private fun drift(seconds: Double) {
        val mostSpeed = if (isBoosting(time)) values.boostSpeed else minOf(values.topSpeed * power * values.speedOn(surface()), driftedFrom + DRIFT_GAINS)
        state = state.driftedOn(controls, controls.steer, grip(), mostSpeed, values, seconds)
        if (state.speed >= DRIFT_FILL_FROM && controls.steer * state.drift >= DRIFT_FILL_FROM_STEER) fill(DRIFT_FILL * seconds)
    }

    /**
     * Turns the nose by the wheel or by a slide. The car itself still moves in the same direction.
     * Keywords: steer, wheel, turn, nose, slide, radians
     */
    private fun turnNose(seconds: Double) {
        val steer = wheel()
        val canTurnAround = rules.impact == CrashImpact.HARD
        val turnSpeed = turnSpeedAfter(state.turnSpeed, turnRateFor(steer, state.forward, values), steer, state.offCourse, state.isSliding, canTurnAround, seconds)
        // The car moves on in the same direction, only the nose turns
        state = state.copy(turn = wrapped(state.turn + turnSpeed * seconds), turnSpeed = turnSpeed)
    }

    /**
     * Turns the whole car with a wheel in somebody's hands, also where it moves to. The tires have to hold for that.
     * Keywords: steer, wheel, at once, turn, direct, reaction, hand
     */
    private fun turnAtOnce(seconds: Double) {
        if (state.isSliding) return
        val wanted = if (isSteeredByHand) turnAtOnceFor(wheel(), state.forward, values) else 0.0
        val turning = (wanted - turnedAtOnce) * (1 - exp(-seconds / AT_ONCE_SECONDS))
        turnedAtOnce += turning
        state = state.turnedBy(turning)
    }

    /** A way counts as asphalt here: it has its own [RacerShortcuts.gripAt]. */
    private fun surface(): Surface = when {
        rules.isOnLot(state) -> Surface.ASPHALT
        isOffRoad -> land.surfaceAt(state.place, state.x)
        rules.isDirtAt(state.place) && !rules.shortcuts.holds(state.place, state.x) -> Surface.DIRT
        else -> Surface.ASPHALT
    }

    private fun grip(): Double = rules.shortcuts.gripAt(state.place, state.x) * values.gripOn(surface())

    /**
     * How far the wheel is turned, from -1 to 1, and how much of it the ground and a spin leave.
     * Keywords: steer, wheel, grip, spin, control
     */
    private fun wheel(): Double = controls.steer.coerceIn(-1.0, 1.0) * grip() * (if (isSpinning(time)) SPIN_CONTROL else 1.0) * if (state.wheelie > 0) WHEELIE_STEERS else 1.0

    /**
     * Moves the car straight on for [seconds], but not past the barrier behind the start.
     * Keywords: move, straight, place, barrier, start, seconds
     */
    private fun goOn(seconds: Double) {
        val before = state
        val wasOffRoad = isOffRoad
        state = if (wasOffRoad) state.straightOnMap(seconds, course, rules.shortcuts) else state.straightOn(seconds, rules.shortcuts)
        // Beside the end of a way the numbers alone would put the car up to a meter aside
        val hasLeftWay = !rules.hasRails && rules.shortcuts.holds(before.place, before.x) && !rules.shortcuts.holds(state.place, state.x)
        if (hasLeftWay) before.straightOnMap(seconds, course, rules.shortcuts).takeIf { !rules.shortcuts.holds(it.place, it.x) }?.let { state = it }
        // With rails the lot ends in a wall beside the road
        val isLeavingLot = rules.hasLot && rules.hasRails && before.place < 0 && state.place >= 0 && !state.isOnRoad(rules.lanes)
        if (isLeavingLot) state = before.copy(speed = 0.0, sideways = 0.0, turn = state.turn)
        if (wasOffRoad && !isFlying) enterWay()
        if (!wasOffRoad && isOffRoad) {
            course.goTo(before.place, before.x)
            driveOffEdge(course.height)
        }
        if (state.place >= if (rules.hasLot) BEHIND_LOT else BEHIND_START) return
        // Out on the land another place can be the nearest one behind the barrier: moving the car onto the barrier would throw it far, so it just stops, also with the direction it had there
        state = if (wasOffRoad) before.copy(speed = 0.0, sideways = 0.0) else state.copy(place = if (rules.hasLot) BEHIND_LOT else BEHIND_START, speed = state.speed.coerceAtLeast(0.0))
    }

    /**
     * Nobody gets through a rail: what goes into it is lost, along it the car goes on. Unless it hits nearly straight on, the rail turns the nose along itself.
     * Where the land is open, the fence at its end is the rail.
     * Keywords: rail, wall, hit, friction, slow, edge, side
     */
    private fun meetRail(events: DriveEvents) {
        if (rules.shortcuts.isWithoutRails(state.place, state.x) || leaveWay()) {
            isAtRail = false
            return
        }
        val room = rules.shortcuts.roomAt(state.place, state.x)
        val left = room.left + state.widthOf(values) / 2
        val right = room.right - state.widthOf(values) / 2
        val isRight = state.x > right
        val isOver = isRight || state.x < left
        if (isOver) {
            val into = (if (isRight) state.sideways else -state.sideways).coerceAtLeast(0.0)
            val pressure = rules.shortcuts.railPressureOn(state, values)
            val isUnharmed = rules.impact.damageShare == 0.0
            // Pressed on through a bend it is a new hit again and again: that speed is paid for with health
            if ((!isAtRail || pressure > RAIL_PRESS_FROM) && time >= railHitAgainAt) {
                events.hits += Hit(time, HitKind.RAIL, vehicle = null, railStrength(state, values, rules.shortcuts))
                railHitAgainAt = time + RAIL_PAUSE_MS
                if (isUnharmed && pressure > RAIL_PRESS_FROM) spinUntil = maxOf(spinUntil, time + RAIL_PRESS_NO_GAS_MS)
            }
            val pressBrake = if (isUnharmed) RAIL_PRESS_BRAKE_UNHARMED else RAIL_PRESS_BRAKE
            val brakes = RAIL_BRAKE * (abs(state.speed) / RAIL_BRAKES_FULLY_FROM).coerceAtMost(1.0)
            val lost = (RAIL_FRICTION * into + brakes * STEP_MS / 1000.0) * rules.impact.share + pressBrake * pressure * STEP_MS / 1000.0
            state = state.copy(x = if (isRight) right else left, speed = sign(state.speed) * (abs(state.speed) - lost).coerceAtLeast(0.0), sideways = if (into > 0) 0.0 else state.sideways)
        }
        if (isOver || isAtRail && controls.hasGas && abs(state.pace) < RAIL_FREES_BELOW) turnAlongRail(isRight = state.x > (left + right) / 2)
        // Not a new hit as long as the car stays there
        isAtRail = isOver || isAtRail && minOf(state.x - left, right - state.x) < FREE_GAP
    }

    /**
     * The nose turns along the rail, with gas also when the car has come to a stop there. Nearly straight into it nothing happens.
     * Keywords: rail, wall, turn, nose, along, angle
     */
    private fun turnAlongRail(isRight: Boolean) {
        val along = if (abs(state.turn) > PI / 2) sign(state.turn) * PI else 0.0
        val steep = wrapped(state.turn - along)
        val pointsAtRail = sin(state.turn) * (if (isRight) 1 else -1) * (if (state.forward < 0) -1 else 1) > 0
        if (!pointsAtRail || abs(steep) > RAIL_TURNS_UP_TO || abs(state.pace) < 1 && !controls.hasGas) return
        state = state.copy(turn = wrapped(along + sign(steep) * (abs(steep) - RAIL_TURNS * STEP_MS / 1000.0).coerceAtLeast(0.0)))
    }

    /**
     * What the car does with a [vehicle] near it: a hit, a contact that goes on, or a close pass. [before] and [beforeAt] are one step ago.
     * Keywords: vehicle, hit, crash, collision, close pass, contact, traffic
     */
    private fun meet(vehicle: Vehicle, before: CarState, beforeAt: Long, events: DriveEvents) {
        if (vehicle.id == ramp?.id) return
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
        val isTowards = vehicle.comesTowards(state, time)
        val isSpared = isProtected(time) && (!isTowards || state.isThrownAround)
        if (isSpared) touching[vehicle.id] = protectedUntil + PROTECTED_INSIDE_MS
        val kind = hitKind(state, vehicle, time, wasBeside = isLevel(before.place, before.lengthOf(values), vehicle, beforeAt), width)
        val isKnown = time < (touching[vehicle.id] ?: 0)
        if (isKnown && (isSpared || kind != HitKind.HEAD_ON || vehicle.id in grazed)) {
            if (!isTowards && -gap < HELD_BESIDE) holdBeside(vehicle)
            return
        }
        val strength = hitStrength(kind, state, vehicle, time, values.width)
        events.hits += Hit(time, kind, vehicle, strength)
        touching[vehicle.id] = if (kind == HitKind.REAR) time + protectedMillis(strength) + PROTECTED_INSIDE_MS else Long.MAX_VALUE
        when (kind) {
            HitKind.REAR -> crash(vehicle, strength)
            HitKind.SCRAPE -> scrape(vehicle)
            HitKind.HEAD_ON -> if (!isDeadly(kind, strength, rules.impact)) graze(vehicle, strength)
            HitKind.RAIL, HitKind.TREE, HitKind.LOG, HitKind.HAY -> Unit
        }
    }

    /**
     * What the car does with an [obstacle] on a shortcut or on the land, for a step of [seconds]. Each counts once, but mud slows down as long as the car is in it.
     * Keywords: obstacle, tree, log, mud, hay, shortcut, hit, collision
     */
    private fun meet(obstacle: Obstacle, seconds: Double, events: DriveEvents) {
        if (obstacle.id in struck || !isAgainst(state, values, obstacle, rules.shortcuts.wayGainAt(state.place, state.x))) return
        if (obstacle.kind == ObstacleKind.MUD) {
            if (!isBoosting(time)) state = state.copy(speed = speedInMud(state.speed, seconds))
            return
        }
        struck += obstacle.id
        val strength = obstacleStrength(state, values, obstacle)
        // It bursts whoever drives into it, a protected car too
        if (obstacle.kind.isHay) {
            events.hits += Hit(time, HitKind.HAY, vehicle = null, strength, obstacle)
            state = state.copy(speed = speedAfterLog(state.speed, strength, rules.impact))
            return
        }
        if (isProtected(time)) return
        if (obstacle.kind == ObstacleKind.LOG) {
            events.hits += Hit(time, HitKind.LOG, vehicle = null, strength, obstacle)
            state = state.copy(speed = speedAfterLog(state.speed, strength, rules.impact))
            return
        }
        events.hits += Hit(time, HitKind.TREE, vehicle = null, strength, obstacle)
        losePower(powerLost(strength))
        state = state.copy(speed = speedAfterTree(state.speed, strength, rules.impact), sideways = state.sideways + sideOf(state.x, obstacle.x) * TREE_PUSH)
        loseControl(spinMillis(strength, rules.impact))
        protectedUntil = time + protectedMillis(strength)
    }

    /**
     * A hard hit throws the rider off a motorcycle: it stands, and for a moment nothing can be done. [known]: the hits from before this step.
     * Keywords: fall, motorcycle, rider, crash, hit, off
     */
    private fun throwOffAfter(events: DriveEvents, known: Int) {
        if (!values.isMotorcycle || events.hits.drop(known).none { it.kind != HitKind.HAY && it.strength >= THROWN_OFF_FROM }) return
        throwOff()
    }

    /**
     * The rider lies on the road and gets back on, protected for a moment.
     * Keywords: fall, rider, motorcycle, off, flip, protect
     */
    private fun throwOff() {
        state = state.copy(speed = 0.0, sideways = 0.0, turnSpeed = 0.0, wheelie = 0.0, trick = Trick.NONE)
        loseControl(GETS_BACK_ON_MS)
        protectedUntil = maxOf(protectedUntil, time + GETS_BACK_ON_MS + PROTECTED_MS)
    }

    /** Nobody gets through the side of a vehicle. */
    private fun holdBeside(vehicle: Vehicle) {
        val x = vehicle.xAt(time)
        state = state.copy(sideways = 0.0, x = x + sideOf(state.x, x) * (state.widthOf(values) + vehicle.widthAt(time)) / 2)
    }

    /**
     * The car runs into a slower vehicle, [strength] from 0 to 1: it loses speed, power and control and is protected then.
     * Keywords: crash, rear, hit, speed, power, spin, protect
     */
    private fun crash(vehicle: Vehicle, strength: Double) {
        losePower(powerLost(strength))
        state = state.copy(speed = speedAfterRear(state, vehicle, strength, time, rules.impact))
        loseControl(spinMillis(strength, rules.impact))
        protectedUntil = time + protectedMillis(strength)
    }

    /**
     * A HEAD_ON that is not the end, [strength] from 0 to 1: the car loses speed, power and control and is pushed out of the way.
     * Keywords: head on, crash, oncoming, survive, push, speed, spin
     */
    private fun graze(vehicle: Vehicle, strength: Double) {
        grazed += vehicle.id
        losePower(powerLost(strength))
        state = state.copy(speed = speedAfterHeadOn(state.speed, strength, rules.impact), sideways = pushAfterHeadOn(state, vehicle, state.widthOf(values), time))
        loseControl(spinMillis(strength, rules.impact))
    }

    private fun loseControl(millis: Long) {
        boostUntil = time
        spinUntil = maxOf(spinUntil, time + millis)
        breakOffDrift()
    }

    /** [share] is what a HARD crash leaves. */
    private fun keptOf(share: Double): Double = 1 - (1 - share) * rules.impact.share

    private fun losePower(share: Double) {
        power = maxOf(LEAST_POWER, power - share * rules.impact.damageShare)
    }

    /**
     * Along the side of a [vehicle]: a bit slower and pushed away from it.
     * Keywords: scrape, side, vehicle, push, speed, contact
     */
    private fun scrape(vehicle: Vehicle) {
        // On top of a ram: a strong one still shoves the car in
        state = state.copy(speed = state.speed * keptOf(SCRAPE_SPEED), sideways = state.sideways + sideOf(state.x, vehicle.xAt(time)) * SCRAPE_PUSH * rules.impact.share)
    }

    private fun fill(share: Double) {
        if (!isBoosting(time)) boostFill = minOf(1.0, boostFill + share)
    }

    companion object {
        /** At the highest speed against an oncoming car about a meter. */
        const val STEP_MS = 10L

        /** From this height on the car is in the air, below that its springs take it. In meters. */
        private const val FLIES_FROM = 0.3

        /** Higher than this a drifting car never gets by itself, so it goes on drifting over a crest. In meters, below [FLIES_FROM]. */
        private const val DRIFT_HOPS = 0.25

        /** Who takes off in a turn goes on turning: after so many seconds a third of it is left, and never faster than this in radians per second. */
        private const val AIR_TURNS_SECONDS = 0.45
        private const val AIR_TURNS_AT_MOST = 1.6

        /** What is left of the wheel and of the brake in the air, as shares of those on asphalt. */
        private const val AIR_STEERS = 0.35
        private const val AIR_BRAKES = 0.35

        /** Before every race, in milliseconds. */
        private const val LONG_AGO = Long.MIN_VALUE / 2

        /**
         * In meters per second upwards. A car takes off with up to [STEEPEST_CLIMB], or it would stick to a street where the hill goes on behind it. In the air it soon loses what is
         * above [FREE_CLIMB], in a second so many times that, or it would fly over half the pass. From a ramp truck it never gets more than that.
         */
        private const val STEEPEST_CLIMB = 16.0
        private const val FREE_CLIMB = 5.6
        private const val AIR_SLOWS = 26.0

        /** A bit harder than gravity, or a car would sail over every crest. In meters per second in a second. */
        private const val FALLS = 1.25 * GRAVITY

        /** Slower upwards than this nobody jumps from the edge of the road, in meters per second. */
        private const val TAKES_OFF_FROM = 1.5

        /** So long the springs take to follow the ground. */
        private const val SPRINGS_SECONDS = 0.15

        /** From these heights on a car flies over it, in meters. Who is put farther away than [ENDS_A_JUMP] stands on the ground there. */
        private const val OVER_A_CAR = 1.8
        private const val OVER_A_TREE = 2.5
        private const val OVER_A_HOUSE = 8.5
        private const val OVER_HAY = 1.7
        private const val ENDS_A_JUMP = 10.0
        private const val FLIGHTS_KEPT_MS = 2_000L

        /** Who comes at a ramp more askew than this, in radians, or whose nose is lower than the ramp there by more than this, in meters, runs into the truck. */
        private const val RAMP_TURNED_UP_TO = 0.5
        private const val RAMP_STEP = 0.7

        /** So fast into the wall of a house, in meters per second, is a crash. */
        private const val HOUSE_CRASH_FROM = 3.0

        /** Closer to both ends of a way than this, in meters, nobody gets onto it from the land beside it. */
        private const val WAY_ENDS = 8.0

        /** Nor where it is so much higher or lower than the land under the car, in meters. */
        private const val WAY_STEP = 0.6

        /** A hit of at least this strength, from 0 to 1, throws a rider off, and so long it takes to get back on. */
        const val THROWN_OFF_FROM = 0.35
        const val GETS_BACK_ON_MS = 2_000L

        const val SCRAPE_PUSH = 5.0

        /** Only this far beside a vehicle the next touch is a new hit. */
        const val FREE_GAP = 0.3

        /** Deeper inside, after a crash, the car drives on through it. */
        const val HELD_BESIDE = 0.5
        const val SCRAPE_SPEED = 0.85

        const val RAIL_PAUSE_MS = 500L

        /** There is a barrier behind the start. */
        const val BEHIND_START = -60.0

        /** With a parking lot the barrier is at its far end. */
        const val BEHIND_LOT = -LOT_LENGTH + 5
    }
}

/** A tree farther away than this can't touch a car. */
private const val TREE_NEAR = 8.0

/**
 * The trees, houses and other things of the [land] that are close to a car off the road, given in its numbers as if they stood on the road.
 * Keywords: trees, houses, hay, near, land, offroad, obstacles, collision
 */
fun treesNear(state: CarState, course: RacerCourse, land: RacerLand): List<Obstacle> {
    val spot = course.toMap(state.place, state.x)
    val aheadEast = course.aheadEast
    val aheadNorth = course.aheadNorth
    fun tiles(at: Double) = floor((at - TREE_NEAR) / LAND_TILE).toInt()..floor((at + TREE_NEAR) / LAND_TILE).toInt()
    return tiles(spot.east).flatMap { east -> tiles(spot.north).flatMap { north -> land.treesOn(east, north) } }
        .filter { abs(it.x - spot.east) < TREE_NEAR && abs(it.place - spot.north) < TREE_NEAR && !land.hasBurst(it.id) }
        .map {
            val further = it.x - spot.east
            val onwards = it.place - spot.north
            Obstacle(it.id, it.kind, place = state.place + aheadEast * further + aheadNorth * onwards, x = state.x + aheadNorth * further - aheadEast * onwards)
        }
}

/** What a car drives on: the road, a way past it, or the open land. */
enum class CarGround { ROAD, WAY, LAND }

/**
 * Where a car at [state] is.
 * Keywords: ground, road, way, land, offroad, position
 */
fun RaceRules.groundOf(state: CarState): CarGround = when {
    shortcuts.holds(state.place, state.x) -> CarGround.WAY
    // The parking lot counts as road: flat and level with it
    isOnLot(state) -> CarGround.ROAD
    !hasRails && !state.isOnRoad(lanes) -> CarGround.LAND
    else -> CarGround.ROAD
}

/**
 * How far two cars are apart, in meters. On the road by their numbers, else on the map of the [course], which needs the ways of the race.
 * Keywords: distance, metres, cars, map, between, apart
 */
fun RaceRules.metresBetween(a: CarState, b: CarState, course: RacerCourse): Double {
    if (groundOf(a) == CarGround.ROAD && groundOf(b) == CarGround.ROAD) return hypot(a.place - b.place, a.x - b.x)
    val from = course.toMap(a.place, a.x)
    val to = course.toMap(b.place, b.x)
    return hypot(from.east - to.east, from.north - to.north)
}

/**
 * The [other] car in the numbers of the [own] one, as if both were on one straight road or way: over the map of the [course] when one of them is off the road.
 * Ramming, leaning and overlap work with it as they do on the road.
 * Keywords: other, seen, car, map, convert, collision, ram
 */
fun RaceRules.seenFrom(own: CarState, other: CarState, course: RacerCourse): CarState {
    if (groundOf(own) != CarGround.LAND && groundOf(other) != CarGround.LAND) return other
    val there = course.toMap(other.place, other.x)
    val otherHeading = course.heading
    val here = course.toMap(own.place, own.x)
    val further = there.east - here.east
    val onwards = there.north - here.north
    val moved = other.copy(place = own.place + (course.aheadEast * further + course.aheadNorth * onwards) * shortcuts.wayGainAt(own.place, own.x), x = own.x + course.aheadNorth * further - course.aheadEast * onwards)
    return moved.turnedBy(wrapped(otherHeading - course.heading))
}

/** What the road is made of. MIXED: asphalt with long stretches of dirt in between. */
enum class RoadSurface { ASPHALT, MIXED, DIRT }

/** A mixed road is cut into blocks of so many pieces, each but the first has one dirt stretch of at least [LEAST_DIRT_PIECES]. */
private const val BLOCK_PIECES = 8
private const val LEAST_DIRT_PIECES = 3
private const val DIRT_PIECE = 120.0

/**
 * Whether the road is a dirt track at this [place]. The same for everybody in a race.
 * Keywords: dirt, road, surface, mixed, stretch, place
 */
fun RaceRules.isDirtAt(place: Double): Boolean {
    if (surface != RoadSurface.MIXED) return surface == RoadSurface.DIRT
    val piece = floor(place / DIRT_PIECE).toInt()
    val block = piece.floorDiv(BLOCK_PIECES)
    if (block <= 0) return false
    val length = LEAST_DIRT_PIECES + chosenFrom(road.seed xor 0x5A5A, block * 2L, 3)
    val first = chosenFrom(road.seed xor 0x5A5A, block * 2L + 1, BLOCK_PIECES - length + 1)
    return piece.mod(BLOCK_PIECES) - first in 0..<length
}

/**
 * Whether a car is on the parking lot: flat asphalt on both sides of the road behind the start.
 * Keywords: lot, parking, free ride, asphalt, drift
 */
fun RaceRules.isOnLot(state: CarState): Boolean = hasLot && state.place < 0 && abs(state.x) <= LOT_HALF

/** The front wheel of a motorcycle, in radians from the ground: there it balances, and there it tips over backwards. */
const val WHEELIE_BALANCE = 0.85
const val WHEELIE_FLIPS = 1.35

/** What the rider of a motorcycle does in the air. The app and the server tell each other the number of it, so new ones only come at the end. */
enum class Trick { NONE, BACKFLIP, FRONT_FLIP, SPIN_RIGHT, SPIN_LEFT }

/** How many milliseconds every trick takes. One can only begin with a bit more air time left than its rider needs to land upright. */
const val TRICK_MS = 650L
private const val TRICK_NEEDS_SECONDS = 0.62
private const val TRICK_WAITS_MS = 300L

/** The wheel has to be turned this far for a spin. */
private const val TRICK_SPINS_FROM_STEER = 0.4

/** Whoever lands between these shares of a trick falls off. */
private const val TRICK_FAILS_FROM = 0.1
private const val TRICK_FAILS_UNTIL = 0.85

/** Of the boost for every second of a trick. */
const val TRICK_FILL = 0.3

/**
 * The trick for these [controls]: to a side with the wheel turned, over the front wheel with the brake, else backwards.
 * Keywords: trick, choose, flip, spin, brake, wheel
 */
private fun trickBy(controls: Controls): Trick = when {
    controls.steer >= TRICK_SPINS_FROM_STEER -> Trick.SPIN_RIGHT
    controls.steer <= -TRICK_SPINS_FROM_STEER -> Trick.SPIN_LEFT
    controls.hasBrake -> Trick.FRONT_FLIP
    else -> Trick.BACKFLIP
}

/** From this angle on a wheelie fills the boost, by so much in a second. */
private const val WHEELIE_COUNTS_FROM = 0.4
const val WHEELIE_FILL = 0.12

/** Whether the front wheel is up far enough to fill the boost. */
val CarState.isInWheelie: Boolean get() = wheelie >= WHEELIE_COUNTS_FROM

/** A wheelie begins when the gas follows the brake within so many seconds, nearly straight on and not too fast, in meters per second. */
private const val WHEELIE_AFTER_BRAKE = 0.25
private const val WHEELIE_STEERS_UP_TO = 0.3
private val WHEELIE_SPEEDS = 2.0..25.0

/** Radians per second that the front wheel comes up with, and what then pulls at it, in radians per second in a second: gas, brake, and its weight for every radian away from the balance. */
private const val WHEELIE_BEGINS_WITH = 2.4
private const val WHEELIE_GAS = 1.1
private const val WHEELIE_BRAKE = 4.0
private const val WHEELIE_TIPS = 0.8
private const val WHEELIE_SLOWS = 2.8

/** So fast the front wheel comes down when nobody balances it any more, in radians per second. */
private const val WHEELIE_DROPS = 2.0
private const val WHEELIE_FADES = 0.6

/** The speed hardly changes on the rear wheel, in meters per second in a second. Slower than the last one nobody balances. */
private const val WHEELIE_FASTER = 0.6
private const val WHEELIE_ROLL_OUT = 0.15
private const val WHEELIE_SLOWER = 2.5
private const val WHEELIE_LEAST_SPEED = 1.0

/** Of the wheel, that works less with the front wheel up. */
private const val WHEELIE_STEERS = 0.5
