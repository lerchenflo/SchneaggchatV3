package org.lerchenflo.schneaggchatv3mp.games.data.live

import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarReport
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DriverStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RoadSurface
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerOverview
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TrafficJam
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CrashImpact
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Aside
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Trick
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Controls
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LANE_CHANGE_MS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LaneChange
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.MOST_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.NORMAL_LANES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerChaser
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RoadCurves
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Slide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Vehicle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.VehicleKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.carOf
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

/** Brennerautobahn, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface RacerFrame {
    @Serializable
    @SerialName("start")
    data class Start(
        val startsAt: Long,
        val mode: RacerMode,
        val finish: Double? = null,
        val lanes: Int = NORMAL_LANES,
        val impact: CrashImpact = CrashImpact.HARD,
        /** The number that all bends and hills come from. */
        val road: Long = 0,
        val curves: RoadCurves = RoadCurves.NONE,
        /** Whether there is a handbrake to drift with. */
        val drift: Boolean = false,
        /** False: only ramp trucks stand on the road in this race. */
        val hasTraffic: Boolean = true,
        /** False: the land beside the road is open. */
        val hasRails: Boolean = true,
        val surface: RoadSurface = RoadSurface.ASPHALT,
        val chaser: RacerChaserDto? = null,
        /** Null until somebody has finished, or without an end. */
        val endsAt: Long? = null,
        val drivers: List<RacerDriverDto> = emptyList(),
        val vehicles: List<RacerVehicleDto> = emptyList(),
    ) : RacerFrame

    /** New ones ahead. */
    @Serializable
    @SerialName("traffic")
    data class Traffic(val vehicles: List<RacerVehicleDto> = emptyList()) : RacerFrame

    /** Known ones that drive on in another way. */
    @Serializable
    @SerialName("changed")
    data class Changed(val vehicles: List<RacerVehicleDto> = emptyList()) : RacerFrame

    @Serializable
    @SerialName("driven")
    data class Driven(
        val userId: String,
        val at: Long,
        val x: Double,
        val place: Double,
        val speed: Double,
        val sideways: Double,
        val steer: Double = 0.0,
        val gas: Boolean = false,
        val brake: Boolean = false,
        /** From the direction of the road to that of the nose, see [CarState]. */
        val turn: Double = 0.0,
        val turnSpeed: Double = 0.0,
        val handbrake: Boolean = false,
        /** 1 to the right, -1 to the left, 0: none. */
        val drift: Int = 0,
        /** How far the front wheel of a motorcycle is up, in radians. */
        val wheelie: Double = 0.0,
        /** How high above the road or the land the car is, in meters. */
        val air: Double? = null,
        /** The number of the [Trick] in the air. */
        val trick: Int = 0,
    ) : RacerFrame

    @Serializable
    @SerialName("hit")
    data class Hit(
        val userId: String,
        val at: Long,
        val kind: HitKind,
        val id: Int? = null,
        val protectedUntil: Long? = null,
        /** After it. */
        val health: Int? = null,
        /** From 0 to 1. */
        val strength: Double = 0.5,
        val isOut: Boolean = false,
        val wreckId: Int? = null,
    ) : RacerFrame

    @Serializable
    @SerialName("ram")
    data class Ram(
        val fromId: String,
        val toId: String,
        val at: Long,
        val sideways: Double = 0.0,
        val forward: Double = 0.0,
        val ownSideways: Double = 0.0,
        val ownForward: Double = 0.0,
        /** In the result. False when they only touch. */
        val counts: Boolean = false,
        /** After it. */
        val fromHealth: Int? = null,
        val toHealth: Int? = null,
        /** The one who was rammed. */
        val isOut: Boolean = false,
        val wreckId: Int? = null,
        /** The one who was rammed starts to slide with it, 0: only a push. */
        val turning: Double = 0.0,
    ) : RacerFrame

    @Serializable
    @SerialName("horn")
    data class Horn(val userId: String, val isOn: Boolean = true) : RacerFrame

    @Serializable
    @SerialName("boost")
    data class Boost(val userId: String, val until: Long) : RacerFrame

    @Serializable
    @SerialName("blinker")
    data class Blinker(val userId: String, val side: BlinkerSide) : RacerFrame

    /** Ahead, meters from the start. */
    @Serializable
    @SerialName("jam")
    data class Jam(val from: Double, val to: Double, val isOncoming: Boolean = false) : RacerFrame

    /** Only to who sent a report that can't be. */
    @Serializable
    @SerialName("corrected")
    data class Corrected(
        val epoch: Int,
        val at: Long,
        val x: Double,
        val place: Double,
        val speed: Double,
        val turn: Double = 0.0,
        val turnSpeed: Double = 0.0,
        val drift: Int = 0,
        val wheelie: Double = 0.0,
        val protectedUntil: Long? = null,
    ) : RacerFrame

    /** [place] is the rank. After the first one [endsAt] is when the race is over for everybody. */
    @Serializable
    @SerialName("finished")
    data class Finished(val userId: String, val at: Long, val place: Int, val endsAt: Long? = null) : RacerFrame

    /** Somebody has joined the running free ride. */
    @Serializable
    @SerialName("joined")
    data class Joined(val driver: RacerDriverDto) : RacerFrame

    @Serializable
    @SerialName("left")
    data class Left(val userId: String) : RacerFrame

    /** The line has reached somebody, they are out. */
    @Serializable
    @SerialName("caught")
    data class Caught(val userId: String, val at: Long) : RacerFrame

    /** Off a shortcut. The driver goes on standing at [x] and [place], with the new [epoch], unless they are out. */
    @Serializable
    @SerialName("fell")
    data class Fell(
        val userId: String,
        val at: Long,
        val epoch: Int,
        val x: Double,
        val place: Double,
        val protectedUntil: Long? = null,
        /** After it. */
        val health: Int? = null,
        val isOut: Boolean = false,
    ) : RacerFrame

    @Serializable
    @SerialName("car")
    data class Car(val userId: String, val model: Int, val paint: Int) : RacerFrame

    /** The running match for who joins or comes back. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val startsAt: Long,
        val mode: RacerMode,
        val finish: Double? = null,
        val lanes: Int = NORMAL_LANES,
        val impact: CrashImpact = CrashImpact.HARD,
        /** The number that all bends and hills come from. */
        val road: Long = 0,
        val curves: RoadCurves = RoadCurves.NONE,
        /** Whether there is a handbrake to drift with. */
        val drift: Boolean = false,
        /** False: only ramp trucks stand on the road in this race. */
        val hasTraffic: Boolean = true,
        /** False: the land beside the road is open. */
        val hasRails: Boolean = true,
        val surface: RoadSurface = RoadSurface.ASPHALT,
        val chaser: RacerChaserDto? = null,
        /** Null until somebody has finished, or without an end. */
        val endsAt: Long? = null,
        val drivers: List<RacerDriverDto> = emptyList(),
        val vehicles: List<RacerVehicleDto> = emptyList(),
        /** The ids of the hay that is gone already. */
        val burst: List<Int> = emptyList(),
        val epoch: Int = 0,
    ) : RacerFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val winnerIds: List<String> = emptyList(), val standings: List<RacerStandingDto> = emptyList()) : RacerFrame
}

/** The line behind the field, see [RacerChaser]. */
@Serializable
data class RacerChaserDto(val place: Double, val speed: Double, val gain: Double)

/** [place] is the way along the road. */
@Serializable
data class RacerDriverDto(
    val userId: String,
    val x: Double,
    val place: Double,
    val speed: Double,
    val sideways: Double = 0.0,
    val model: Int = 0,
    val paint: Int = 0,
    /** Null: as at the start. */
    val health: Int? = null,
    val blinker: BlinkerSide = BlinkerSide.OFF,
    val boostUntil: Long? = null,
    val protectedUntil: Long? = null,
    val outAt: Long? = null,
    val finishedAt: Long? = null,
    val lastNumber: Int = 0,
    val turn: Double = 0.0,
    val turnSpeed: Double = 0.0,
    val drift: Int = 0,
    val wheelie: Double = 0.0,
    /** How high above the road or the land the car is, in meters. */
    val air: Double? = null,
)

/** Its times count from the start of the race. */
@Serializable
data class RacerVehicleDto(
    val id: Int,
    /** As text: a kind only a later version of the app knows must not lose all the others. */
    val kind: String,
    val isOncoming: Boolean = false,
    val lane: Int,
    val at: Long,
    val place: Double,
    val speed: Double,
    val change: RacerLaneChangeDto? = null,
    val look: Int = 0,
    val grumpy: Boolean = false,
    val hasHazards: Boolean = false,
    /** Only for a wreck: whose car it was. */
    val driverId: String? = null,
    val aside: RacerAsideDto? = null,
    val slide: RacerSlideDto? = null,
)

@Serializable
data class RacerLaneChangeDto(val at: Long, val to: Int, val lasts: Long = LANE_CHANGE_MS)

@Serializable
data class RacerAsideDto(val at: Long, val from: Double, val to: Double)

@Serializable
data class RacerSlideDto(val at: Long, val fromX: Double, val toX: Double, val fromTurns: Double = 0.0, val toTurns: Double, val lasts: Long)

/** [place] is the rank. */
@Serializable
data class RacerStandingDto(
    val userId: String,
    val place: Int,
    val metres: Int = 0,
    val millis: Long? = null,
    val rams: Int = 0,
    val closePasses: Int = 0,
    val isOut: Boolean = false,
)

/** App to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface RacerInput {
    @Serializable
    @SerialName("drive")
    data class Drive(
        val number: Int,
        val epoch: Int,
        val at: Long,
        val x: Double,
        val place: Double,
        val speed: Double,
        val sideways: Double,
        val steer: Double,
        val gas: Boolean,
        val brake: Boolean,
        val turn: Double,
        val turnSpeed: Double,
        val handbrake: Boolean,
        /** 1 to the right, -1 to the left, 0: none. */
        val drift: Int,
        /** How far the front wheel of a motorcycle is up, in radians. */
        val wheelie: Double,
        /** How high above the ground the car is in a jump, in meters. */
        val air: Double,
        /** The number of the [Trick] in the air. */
        val trick: Int,
    ) : RacerInput

    @Serializable
    @SerialName("hit")
    data class Hit(val epoch: Int, val at: Long, val kind: HitKind, val id: Int?) : RacerInput

    @Serializable
    @SerialName("fell")
    data class Fell(val epoch: Int, val at: Long) : RacerInput

    @Serializable
    @SerialName("backOnRoad")
    data class BackOnRoad(val epoch: Int, val at: Long) : RacerInput

    @Serializable
    @SerialName("horn")
    data class Horn(val at: Long, val isOn: Boolean) : RacerInput

    @Serializable
    @SerialName("boost")
    data class Boost(val at: Long) : RacerInput

    @Serializable
    @SerialName("blinker")
    data class Blinker(val side: BlinkerSide) : RacerInput

    @Serializable
    @SerialName("car")
    data class Car(val model: Int, val paint: Int) : RacerInput
}

fun RacerMove.toInput(): RacerInput = when (this) {
    is RacerMove.Drive -> report.toInput(number, epoch)
    is RacerMove.Hit -> RacerInput.Hit(epoch, at, kind, id)
    is RacerMove.Fall -> RacerInput.Fell(epoch, at)
    is RacerMove.BackOnRoad -> RacerInput.BackOnRoad(epoch, at)
    is RacerMove.LightHorn -> RacerInput.Horn(at, isOn)
    is RacerMove.Boost -> RacerInput.Boost(at)
    is RacerMove.Blink -> RacerInput.Blinker(side)
    is RacerMove.ChooseCar -> RacerInput.Car(look.model, look.paint)
}

private fun CarReport.toInput(number: Int, epoch: Int) = RacerInput.Drive(
    number = number,
    epoch = epoch,
    at = at,
    x = state.x,
    place = state.place,
    speed = state.speed,
    sideways = state.sideways,
    steer = controls.steer,
    gas = controls.hasGas,
    brake = controls.hasBrake,
    turn = state.turn,
    turnSpeed = state.turnSpeed,
    handbrake = controls.hasHandbrake,
    drift = state.drift,
    wheelie = state.wheelie,
    air = airHeight ?: 0.0,
    trick = state.trick.ordinal,
)

/** [now]: the server's clock, a snapshot doesn't tell from when it is. */
fun RacerMatch?.after(frame: RacerFrame, now: Long): RacerMatch {
    val before = this ?: RacerMatch()
    return when (frame) {
        is RacerFrame.Start -> matchOf(frame.overview(), frame.drivers, frame.vehicles, reportedAt = frame.startsAt)
        is RacerFrame.Snapshot -> matchOf(frame.overview(), frame.drivers, frame.vehicles, reportedAt = maxOf(frame.startsAt, now))
            .copy(burstHay = frame.burst.toSet(), epoch = frame.epoch, events = before.events + RacerEvent.Renewed)
        is RacerFrame.Traffic -> before.withVehicles(frame.vehicles)
        is RacerFrame.Changed -> before.withVehicles(frame.vehicles)
        is RacerFrame.Driven -> before.copy(reports = before.reports + (frame.userId to frame.toReport()))
        is RacerFrame.Hit -> before
            .withStatus(frame.userId) { it.copy(protectedUntil = frame.protectedUntil ?: 0).damaged(frame.health, frame.at.takeIf { frame.isOut }, frame.wreckId) }
            .withoutHay(frame)
            .afterEvent(RacerEvent.Hit(frame.userId, frame.at, frame.kind, frame.id, frame.strength, frame.isOut))
        is RacerFrame.Ram -> before
            .withStatus(frame.fromId) { it.damaged(frame.fromHealth) }
            .withStatus(frame.toId) { it.damaged(frame.toHealth, frame.at.takeIf { frame.isOut }, frame.wreckId) }
            .afterEvent(RacerEvent.Ram(frame.fromId, frame.toId, frame.at, frame.sideways, frame.forward, frame.ownSideways, frame.ownForward, frame.turning, frame.counts, frame.isOut))
        is RacerFrame.Horn -> before.afterEvent(RacerEvent.LightHorn(frame.userId, frame.isOn))
        is RacerFrame.Boost -> before.withStatus(frame.userId) { it.copy(boostUntil = frame.until) }.afterEvent(RacerEvent.Boost(frame.userId))
        is RacerFrame.Blinker -> before.withStatus(frame.userId) { it.copy(blinker = frame.side) }
        is RacerFrame.Jam -> before.copy(jams = before.jams + TrafficJam(frame.from, frame.to, frame.isOncoming))
        is RacerFrame.Corrected -> before.copy(epoch = frame.epoch).afterEvent(RacerEvent.Corrected(frame.epoch, frame.toReport(), frame.protectedUntil))
        is RacerFrame.Finished -> before
            .withStatus(frame.userId) { it.copy(finishedAt = frame.at, finishPlace = frame.place) }
            .endingAt(frame.endsAt)
            .afterEvent(RacerEvent.Finished(frame.userId, frame.at, frame.place))
        is RacerFrame.Caught -> before.withStatus(frame.userId) { it.copy(outAt = frame.at, isCaught = true) }.afterEvent(RacerEvent.Caught(frame.userId, frame.at))
        is RacerFrame.Fell -> before.afterFall(frame)
        is RacerFrame.Joined -> before.afterJoin(frame.driver, now)
        is RacerFrame.Left -> before.afterLeaving(frame.userId)
        is RacerFrame.Car -> before.withStatus(frame.userId) { it.copy(look = CarLook(frame.model, frame.paint), health = carOf(frame.model).health) }
        is RacerFrame.MatchEnd -> before.copy(overview = before.overview.copy(end = RacerEnd(frame.winnerIds, frame.standings.map { it.toStanding() })))
    }
}

private fun RacerFrame.Start.overview() = overviewOf(startsAt, mode, finish, lanes, impact, road, curves, drift, hasTraffic, hasRails, chaser, endsAt, surface)

private fun RacerFrame.Snapshot.overview() = overviewOf(startsAt, mode, finish, lanes, impact, road, curves, drift, hasTraffic, hasRails, chaser, endsAt, surface)

/**
 * What the start and the snapshot tell about the race itself, without its drivers.
 * Keywords: overview, start, snapshot, race, settings, map
 */
private fun overviewOf(
    startsAt: Long,
    mode: RacerMode,
    finish: Double?,
    lanes: Int,
    impact: CrashImpact,
    road: Long,
    curves: RoadCurves,
    hasDrift: Boolean,
    hasTraffic: Boolean,
    hasRails: Boolean,
    chaser: RacerChaserDto?,
    endsAt: Long?,
    surface: RoadSurface,
) = RacerOverview(startsAt, mode, finish, lanes.coerceIn(1, MOST_LANES), impact, road, curves, hasDrift, hasTraffic, chaser?.run { RacerChaser(place, speed, gain) }, endsAt, hasRails = hasRails, surface = surface)

/**
 * A new match. [reportedAt]: from when the places of the [drivers] are, on the server's clock.
 * Keywords: match, start, snapshot, drivers, vehicles, map
 */
private fun matchOf(overview: RacerOverview, drivers: List<RacerDriverDto>, vehicles: List<RacerVehicleDto>, reportedAt: Long) = RacerMatch(
    overview = overview.copy(drivers = drivers.map { it.toStatus() }),
    reports = drivers.associate { it.userId to CarReport(reportedAt, CarState(it.x, it.place, it.speed, it.sideways, it.turn, it.turnSpeed, it.drift, it.wheelie), airHeight = it.air) },
    vehicles = vehicles.associate { it.id to it.toVehicle() },
    lastNumbers = drivers.associate { it.userId to it.lastNumber },
)

/**
 * With one more driver, or the same one anew.
 * Keywords: join, driver, add, free ride
 */
private fun RacerMatch.afterJoin(driver: RacerDriverDto, now: Long): RacerMatch = copy(
    overview = overview.copy(drivers = overview.drivers.filter { it.userId != driver.userId } + driver.toStatus()),
    reports = reports + (driver.userId to CarReport(maxOf(overview.startsAt, now), CarState(driver.x, driver.place, driver.speed, driver.sideways, driver.turn, driver.turnSpeed, driver.drift, driver.wheelie), airHeight = driver.air)),
    lastNumbers = lastNumbers + (driver.userId to driver.lastNumber),
).afterEvent(RacerEvent.Joined(driver.userId))

private fun RacerMatch.afterLeaving(userId: String) =
    copy(overview = overview.copy(drivers = overview.drivers.filter { it.userId != userId }), reports = reports - userId).afterEvent(RacerEvent.Left(userId))

/** [endsAt] null: nothing new. */
private fun RacerMatch.endingAt(endsAt: Long?) = copy(overview = overview.copy(endsAt = endsAt ?: overview.endsAt))

private fun RacerMatch.afterEvent(event: RacerEvent) = copy(events = events + event)

/**
 * Somebody is off a shortcut. Who is out stays where they were.
 * Keywords: fall, shortcut, bridge, back, report, status
 */
private fun RacerMatch.afterFall(fall: RacerFrame.Fell): RacerMatch {
    val report = CarReport(fall.at, CarState(fall.x, fall.place, speed = 0.0, sideways = 0.0))
    return withStatus(fall.userId) { it.copy(protectedUntil = fall.protectedUntil ?: 0).damaged(fall.health, fall.at.takeIf { fall.isOut }) }
        .copy(reports = if (fall.isOut) reports else reports + (fall.userId to report))
        .afterEvent(RacerEvent.Fell(fall.userId, fall.epoch, report, fall.isOut))
}

/**
 * The hay of this [hit] is gone from now on, other hits change nothing.
 * Keywords: hay, bale, burst, hit, gone, remember
 */
private fun RacerMatch.withoutHay(hit: RacerFrame.Hit) = if (hit.kind == HitKind.HAY && hit.id != null) copy(burstHay = burstHay + hit.id) else this

private fun RacerMatch.withVehicles(vehicles: List<RacerVehicleDto>) = copy(vehicles = this.vehicles + vehicles.associate { it.id to it.toVehicle() })

private fun RacerMatch.withStatus(userId: String, change: (DriverStatus) -> DriverStatus) =
    copy(overview = overview.copy(drivers = overview.drivers.map { if (it.userId == userId) change(it) else it }))

private fun DriverStatus.damaged(health: Int?, outAt: Long? = null, wreckId: Int? = null) =
    copy(health = health ?: this.health, outAt = outAt ?: this.outAt, wreckId = wreckId ?: this.wreckId)

private fun RacerFrame.Driven.toReport() = CarReport(at, CarState(x, place, speed, sideways, turn, turnSpeed, drift, wheelie, Trick.entries.getOrElse(trick) { Trick.NONE }), Controls(steer, hasGas = gas, hasBrake = brake, hasHandbrake = handbrake), airHeight = air)

private fun RacerFrame.Corrected.toReport() = CarReport(at, CarState(x, place, speed, sideways = 0.0, turn, turnSpeed, drift, wheelie))

private fun RacerDriverDto.toStatus() = DriverStatus(
    userId = userId,
    look = CarLook(model, paint),
    health = health ?: carOf(model).health,
    blinker = blinker,
    boostUntil = boostUntil ?: 0,
    protectedUntil = protectedUntil ?: 0,
    outAt = outAt,
    finishedAt = finishedAt,
)

private fun RacerVehicleDto.toVehicle() = Vehicle(
    id = id,
    kind = VehicleKind.entries.find { it.name == kind } ?: VehicleKind.VAN,
    isOncoming = isOncoming,
    lane = lane,
    at = at,
    place = place,
    speed = speed,
    change = change?.let { LaneChange(it.at, it.to, it.lasts) },
    look = look,
    grumpy = grumpy,
    hasHazards = hasHazards,
    driverId = driverId,
    aside = aside?.let { Aside(it.at, it.from, it.to) },
    slide = slide?.let { Slide(it.at, it.fromX, it.toX, it.fromTurns, it.toTurns, it.lasts.coerceAtLeast(1)) },
)

private fun RacerStandingDto.toStanding() = RacerStanding(userId, place, metres, millis, rams, closePasses, isOut)
