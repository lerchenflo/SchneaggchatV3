package org.lerchenflo.schneaggchatv3mp.games.data.live

import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarReport
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DriverStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerOverview
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Controls
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LANE_CHANGE_MS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LaneChange
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Vehicle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.VehicleKind
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

/** Vollgas, server to app. */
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
    ) : RacerFrame

    @Serializable
    @SerialName("hit")
    data class Hit(
        val userId: String,
        val at: Long,
        val kind: HitKind,
        val id: Int? = null,
        val protectedUntil: Long? = null,
        val lives: Int? = null,
        val isOut: Boolean = false,
    ) : RacerFrame

    @Serializable
    @SerialName("ram")
    data class Ram(
        val fromId: String,
        val toId: String,
        val sideways: Double = 0.0,
        val forward: Double = 0.0,
        val ownSideways: Double = 0.0,
        val ownForward: Double = 0.0,
    ) : RacerFrame

    @Serializable
    @SerialName("horn")
    data class Horn(val userId: String) : RacerFrame

    @Serializable
    @SerialName("boost")
    data class Boost(val userId: String, val until: Long) : RacerFrame

    /** Only to who sent a report that can't be. */
    @Serializable
    @SerialName("corrected")
    data class Corrected(val epoch: Int, val at: Long, val x: Double, val place: Double, val speed: Double) : RacerFrame

    /** [place] is the rank. */
    @Serializable
    @SerialName("finished")
    data class Finished(val userId: String, val at: Long, val place: Int) : RacerFrame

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
        val drivers: List<RacerDriverDto> = emptyList(),
        val vehicles: List<RacerVehicleDto> = emptyList(),
        val epoch: Int = 0,
    ) : RacerFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val winnerIds: List<String> = emptyList(), val standings: List<RacerStandingDto> = emptyList()) : RacerFrame
}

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
    /** Null in FINISH. */
    val lives: Int? = null,
    val boostUntil: Long? = null,
    val protectedUntil: Long? = null,
    val outAt: Long? = null,
    val finishedAt: Long? = null,
    val lastNumber: Int = 0,
)

/** Its times count from the start of the race. */
@Serializable
data class RacerVehicleDto(
    val id: Int,
    val kind: VehicleKind,
    val isOncoming: Boolean = false,
    val lane: Int,
    val at: Long,
    val place: Double,
    val speed: Double,
    val change: RacerLaneChangeDto? = null,
    val look: Int = 0,
)

@Serializable
data class RacerLaneChangeDto(val at: Long, val to: Int, val lasts: Long = LANE_CHANGE_MS)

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
    ) : RacerInput

    @Serializable
    @SerialName("hit")
    data class Hit(val epoch: Int, val at: Long, val kind: HitKind, val id: Int?) : RacerInput

    @Serializable
    @SerialName("horn")
    data class Horn(val at: Long) : RacerInput

    @Serializable
    @SerialName("boost")
    data class Boost(val at: Long) : RacerInput

    @Serializable
    @SerialName("car")
    data class Car(val model: Int, val paint: Int) : RacerInput
}

fun RacerMove.toInput(): RacerInput = when (this) {
    is RacerMove.Drive -> report.toInput(number, epoch)
    is RacerMove.Hit -> RacerInput.Hit(epoch, at, kind, vehicleId)
    is RacerMove.LightHorn -> RacerInput.Horn(at)
    is RacerMove.Boost -> RacerInput.Boost(at)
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
)

/** [now]: the server's clock, a snapshot doesn't tell from when it is. */
fun RacerMatch?.after(frame: RacerFrame, now: Long): RacerMatch {
    val before = this ?: RacerMatch()
    return when (frame) {
        is RacerFrame.Start -> matchOf(frame.startsAt, frame.mode, frame.finish, frame.drivers, frame.vehicles, reportedAt = frame.startsAt)
        is RacerFrame.Snapshot -> matchOf(frame.startsAt, frame.mode, frame.finish, frame.drivers, frame.vehicles, reportedAt = maxOf(frame.startsAt, now))
            .copy(epoch = frame.epoch, events = before.events + RacerEvent.Renewed)
        is RacerFrame.Traffic -> before.withVehicles(frame.vehicles)
        is RacerFrame.Changed -> before.withVehicles(frame.vehicles)
        is RacerFrame.Driven -> before.copy(reports = before.reports + (frame.userId to frame.toReport()))
        is RacerFrame.Hit -> before
            .withStatus(frame.userId) { it.copy(lives = frame.lives, protectedUntil = frame.protectedUntil ?: 0, outAt = if (frame.isOut) frame.at else it.outAt) }
            .afterEvent(RacerEvent.Hit(frame.userId, frame.at, frame.kind, frame.id, frame.isOut))
        is RacerFrame.Ram -> before
            .afterEvent(RacerEvent.Ram(frame.fromId, frame.toId, frame.sideways, frame.forward, frame.ownSideways, frame.ownForward))
        is RacerFrame.Horn -> before.afterEvent(RacerEvent.LightHorn(frame.userId))
        is RacerFrame.Boost -> before.withStatus(frame.userId) { it.copy(boostUntil = frame.until) }.afterEvent(RacerEvent.Boost(frame.userId))
        is RacerFrame.Corrected -> before.copy(epoch = frame.epoch).afterEvent(RacerEvent.Corrected(frame.epoch, frame.toReport()))
        is RacerFrame.Finished -> before
            .withStatus(frame.userId) { it.copy(finishedAt = frame.at, finishPlace = frame.place) }
            .afterEvent(RacerEvent.Finished(frame.userId, frame.at, frame.place))
        is RacerFrame.Car -> before.withStatus(frame.userId) { it.copy(look = CarLook(frame.model, frame.paint)) }
        is RacerFrame.MatchEnd -> before.copy(overview = before.overview.copy(end = RacerEnd(frame.winnerIds, frame.standings.map { it.toStanding() })))
    }
}

private fun matchOf(
    startsAt: Long,
    mode: RacerMode,
    finish: Double?,
    drivers: List<RacerDriverDto>,
    vehicles: List<RacerVehicleDto>,
    reportedAt: Long,
) = RacerMatch(
    overview = RacerOverview(startsAt, mode, finish, drivers.map { it.toStatus() }),
    reports = drivers.associate { it.userId to CarReport(reportedAt, CarState(it.x, it.place, it.speed, it.sideways)) },
    vehicles = vehicles.associate { it.id to it.toVehicle() },
    lastNumbers = drivers.associate { it.userId to it.lastNumber },
)

private fun RacerMatch.afterEvent(event: RacerEvent) = copy(events = events + event)

private fun RacerMatch.withVehicles(vehicles: List<RacerVehicleDto>) = copy(vehicles = this.vehicles + vehicles.associate { it.id to it.toVehicle() })

private fun RacerMatch.withStatus(userId: String, change: (DriverStatus) -> DriverStatus) =
    copy(overview = overview.copy(drivers = overview.drivers.map { if (it.userId == userId) change(it) else it }))

private fun RacerFrame.Driven.toReport() = CarReport(at, CarState(x, place, speed, sideways), Controls(steer, hasGas = gas, hasBrake = brake))

private fun RacerFrame.Corrected.toReport() = CarReport(at, CarState(x, place, speed, sideways = 0.0))

private fun RacerDriverDto.toStatus() = DriverStatus(
    userId = userId,
    look = CarLook(model, paint),
    lives = lives,
    boostUntil = boostUntil ?: 0,
    protectedUntil = protectedUntil ?: 0,
    outAt = outAt,
    finishedAt = finishedAt,
)

private fun RacerVehicleDto.toVehicle() = Vehicle(id, kind, isOncoming, lane, at, place, speed, change?.let { LaneChange(it.at, it.to, it.lasts) }, look)

private fun RacerStandingDto.toStanding() = RacerStanding(userId, place, metres, millis, rams, closePasses, isOut)
