package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DriverStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.HappeningLog
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMove
import kotlin.math.floor

/** Whoever queues up brings the end of a jam closer, so a bit early. */
private const val JAM_WARNING_SECONDS = 6.0

/** Everything that moves in one race. The pictures move it on with [advance]. */
class RacerRace(private var match: RacerMatch, private val ownUserId: String, serverNow: Long, private val send: (RacerMove) -> Unit) {
    val startsAt: Long = match.overview.startsAt
    val mode: RacerMode = match.overview.mode
    val finish: Double? = match.overview.finish

    val rules = RaceRules(isPaceRising = match.overview.mode == RacerMode.LAST_DRIVER, match.overview.lanes, match.overview.impact)

    /** Since the start of the race, before it negative. In whole milliseconds, that is how hits are counted on both sides. */
    var now = serverNow - startsAt
        private set

    /** The part of a millisecond after [now]: at 240 km/h it is up to 7 cm, enough to see it. */
    private var sinceNow = 0.0

    val happenings = HappeningLog<RacerHappening> { now }
    val traffic = Traffic()
    private val contacts = PlayerContacts()

    private val drivesById = LinkedHashMap<String, Drive>()
    val drives: Collection<Drive> get() = drivesById.values

    /** Null for who only watches. */
    val own: OwnDrive? get() = drivesById[ownUserId] as? OwnDrive

    val isOver: Boolean get() = match.overview.end != null
    private var seenEvents = match.events.count

    init {
        traffic.follow(match.vehicles, now)
        match.overview.drivers.forEach(::enter)
    }

    fun find(userId: String): Drive? = drivesById[userId]

    fun lookOf(drive: Drive): CarLook = match.overview.looks[drive.userId] ?: drive.status.look

    private fun enter(status: DriverStatus) {
        val report = match.reports[status.userId] ?: return
        drivesById[status.userId] = if (status.userId == ownUserId) {
            OwnDrive(status, report, startsAt, rules, finish, match.epoch, ownLastNumber, send, happenings::add)
        } else {
            OtherDrive(status, report, startsAt, rules)
        }
    }

    private val ownLastNumber: Int get() = match.lastNumbers[ownUserId] ?: 0

    // ── From the server ──

    /** Whether [drive] gets to a jam on the own side within a few seconds. */
    fun isJamAheadOf(drive: Drive): Boolean = drive.isDriving && match.jams.any { jam ->
        !jam.isOncoming && jam.from - drive.state.place in 0.0..drive.state.speed * JAM_WARNING_SECONDS
    }

    fun follow(next: RacerMatch) {
        match = next
        traffic.follow(next.vehicles, now)
        next.overview.drivers.forEach { status -> drivesById[status.userId]?.follow(status) }
        drives.forEach { drive -> if (drive is OtherDrive) next.reports[drive.userId]?.let { drive.follow(it, now) } }
        next.events.after(seenEvents).forEach(::show)
        seenEvents = next.events.count
    }

    private fun show(event: RacerEvent) {
        when (event) {
            is RacerEvent.Hit -> showHit(event)
            is RacerEvent.Ram -> showRam(event)
            is RacerEvent.LightHorn -> showLightHorn(event)
            is RacerEvent.Boost -> if (event.userId != ownUserId) happenings.add(RacerHappening.Boost(event.userId))
            is RacerEvent.Finished -> showFinish(event)
            is RacerEvent.Corrected -> own?.putTo(event.report, event.epoch, ownLastNumber, now)
            RacerEvent.Renewed -> renew()
        }
    }

    /** The own one shines already. */
    private fun showLightHorn(event: RacerEvent.LightHorn) {
        val drive = drivesById[event.userId] as? OtherDrive ?: return
        if (drive.hornLight.switch(event.isOn, now)) happenings.add(RacerHappening.LightHorn(event.userId))
    }

    private fun showHit(event: RacerEvent.Hit) {
        when (val drive = drivesById[event.userId]) {
            // This phone has shown its own hits already
            is OwnDrive -> Unit
            is OtherDrive -> {
                happenings.add(RacerHappening.Hit(event.userId, event.kind, event.vehicleId, event.strength))
                if (event.kind == HitKind.REAR) drive.spin(event.at - startsAt, event.strength)
            }
            null -> Unit
        }
        if (event.isOut) destroy(event.userId, event.at - startsAt)
    }

    private fun destroy(userId: String, at: Long) {
        when (val drive = drivesById[userId]) {
            is OwnDrive -> drive.onDestroyed(at)
            is OtherDrive -> if (drive.outAt == null) {
                drive.outAt = at
                happenings.add(RacerHappening.Out(userId))
            }
            null -> Unit
        }
    }

    private fun showRam(event: RacerEvent.Ram) {
        // The server pushes both the same way when it only gets two cars out of each other
        val isOnlyApart = event.ownSideways == -event.sideways && event.ownForward == -event.forward
        if (event.toId == ownUserId) pushOwn(Shove(event.sideways, event.forward), event.fromId, isOnlyApart)
        if (event.fromId == ownUserId) pushOwn(Shove(event.ownSideways, event.ownForward), event.toId, isOnlyApart)
        happenings.add(RacerHappening.Ram(event.fromId, event.toId, event.sideways, event.forward, isRealRam(event.sideways, event.forward, isOnlyApart)))
        if (event.isOut) destroy(event.toId, event.at - startsAt)
    }

    private fun pushOwn(ram: Shove, otherId: String, isOnlyApart: Boolean) {
        val rest = contacts.restOf(ram, otherId, isOnlyApart)
        own?.getPushed(rest.sideways, rest.forward)
    }

    private fun showFinish(event: RacerEvent.Finished) {
        val drive = drivesById[event.userId] ?: return
        if (drive.finishedAt == null) happenings.add(RacerHappening.Finished(event.userId))
        drive.finishedAt = event.at - startsAt
    }

    private fun renew() {
        match.overview.drivers.forEach { status ->
            val drive = drivesById[status.userId] ?: return@forEach enter(status)
            drive.outAt = status.outAt?.minus(startsAt)
            drive.finishedAt = status.finishedAt?.minus(startsAt)
            if (drive is OwnDrive) match.reports[status.userId]?.let { drive.putTo(it, match.epoch, ownLastNumber, now) }
        }
    }

    // ── Driving ──

    fun advance(serverNow: Double) {
        val time = maxOf(now + sinceNow, serverNow - startsAt)
        now = floor(time).toLong()
        sinceNow = time - now
        if (now >= 0) drive()
        // Before the start everybody stands still
        drives.forEach { it.showAfter(if (now >= 0) sinceNow else 0.0) }
    }

    private fun drive() {
        drives.forEach { drive ->
            when (drive) {
                is OwnDrive -> driveOwn(drive)
                is OtherDrive -> drive.advance(now)
            }
        }
        drivable?.let { own ->
            val shove = contacts.follow(own, drives.filterIsInstance<OtherDrive>().filter { it.isDriving }, now)
            if (shove.sideways != 0.0 || shove.forward != 0.0) own.getPushed(shove.sideways, shove.forward)
        }
        lastDriver?.let { traffic.forgetBehind(it.state.place, now) }
    }

    /** Where a vehicle is drawn at this moment. */
    fun shownPlaceOf(vehicle: Vehicle): Double = traffic.shownPlace(vehicle, now) + vehicle.velocityAt(now) * sinceNow / 1000

    private fun driveOwn(drive: OwnDrive) {
        if (drive.isDriving && !isOver) drive.advance(now, traffic.vehicles) else if (drive.outAt == null) drive.coast(now)
    }

    private val lastDriver: Drive? get() = drives.filter { it.isDriving }.minByOrNull { it.state.place }

    /** Best first: over the line, still driving, out. */
    fun ranked(): List<Drive> = drives.sortedWith(if (mode == RacerMode.FINISH) firstOverLine else lastOneDriving)

    // ── Inputs of the own driver ──

    private val drivable: OwnDrive? get() = own?.takeIf { it.isDriving && now >= 0 && !isOver }

    /** Counts from the first moment on when a pedal is held before the start. */
    fun control(controls: Controls) {
        own?.takeIf { it.isDriving }?.control(controls)
    }

    fun holdLightHorn(isHeld: Boolean) {
        own?.holdLightHorn(isHeld && drivable != null, now)
    }

    fun boost() {
        drivable?.boost(now)
    }

    /** [button]: the one for left, for right or for the hazard lights. */
    fun blink(button: BlinkerSide) {
        own?.blink(button, now)
    }

    private companion object {
        val firstOverLine = compareBy<Drive>({ it.finishedAt ?: Long.MAX_VALUE }, { it.outAt != null }).thenByDescending { it.state.place }
        val lastOneDriving = compareByDescending<Drive> { it.outAt ?: Long.MAX_VALUE }.thenByDescending { it.state.place }
    }
}
