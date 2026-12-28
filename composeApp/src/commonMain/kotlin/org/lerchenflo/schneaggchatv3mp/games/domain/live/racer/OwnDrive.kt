package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarReport
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DriverStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMove

/** The server and the others hear of the own car this often. */
private const val REPORT_INTERVAL_MILLIS = 80L

/** Hammering the button is told no faster than this, the server drops more than five in a second. */
private const val HORN_PAUSE_MILLIS = 200L

/** A held light horn is told again, so that those who come into its reach hear of it. */
private const val HORN_HELD_MILLIS = 500L

/** As with the light horn: whoever hammers the buttons is told a bit later. */
private const val BLINKER_PAUSE_MILLIS = 200L

/** A shaky hand touches the rail again and again. Without a pause this long it is still the same touch. */
private const val RAIL_LEFT_AFTER_MILLIS = 300L

/** No vehicle farther away can be touched before the next picture. */
private const val NEAR_METERS = 120.0

/**
 * The own car is driven on this phone: steering, hits and close passes count at once and are then told to the server with [send].
 * Only what others do to the car comes from there.
 */
class OwnDrive(
    status: DriverStatus,
    report: CarReport,
    startsAt: Long,
    private val rules: RaceRules,
    private val finish: Double?,
    private var epoch: Int,
    private var number: Int,
    private val send: (RacerMove) -> Unit,
    private val tell: (RacerHappening) -> Unit,
) : Drive(status, startsAt) {

    private var car = RacerCar(report.state, values, report.millis(), rules)
    override val state: CarState get() = car.state
    override val controls: Controls get() = car.controls

    private var reportedAt = 0L
    private var railTouchedAt: Long? = null

    override val hornLight = HornLight()
    private var isHornHeld = false
    private var isHornTold = false
    private var hornToldAt: Long? = null

    private val blinkerSwitch = BlinkerSwitch(status.blinker)
    override val chosenBlinker: BlinkerSide get() = blinkerSwitch.chosen
    private var toldBlinker = status.blinker
    private var blinkerToldAt: Long? = null

    /** From 0 to 1. */
    val boostFill: Double get() = car.boostFill

    // In the shared file "never yet" is 0, which would still be ahead during the countdown
    override fun isSpinning(now: Long): Boolean = now > 0 && car.isSpinning(now)

    override fun isBoosting(now: Long): Boolean = now > 0 && car.isBoosting(now)

    override fun isProtected(now: Long): Boolean = now > 0 && car.isProtected(now)

    // ── Inputs ──

    fun control(controls: Controls) {
        car.controls = controls
    }

    fun holdLightHorn(isHeld: Boolean, now: Long) {
        isHornHeld = isHeld
        if (hornLight.switch(isHornHeld, now)) tell(RacerHappening.LightHorn(userId))
        tellHorn(now)
    }

    private fun tellHorn(now: Long) {
        if (!isHornHeld) {
            if (isHornTold && isDriving) send(RacerMove.LightHorn(startsAt + now, isOn = false))
            isHornTold = false
            return
        }
        val pause = if (isHornTold) HORN_HELD_MILLIS else HORN_PAUSE_MILLIS
        if (hornToldAt.let { it != null && now - it < pause }) return
        isHornTold = true
        hornToldAt = now
        send(RacerMove.LightHorn(startsAt + now, isOn = true))
    }

    fun boost(now: Long) {
        if (!isDriving || !car.boost()) return
        tell(RacerHappening.Boost(userId))
        send(RacerMove.Boost(startsAt + now))
    }

    /** Also before the start. */
    fun blink(button: BlinkerSide, now: Long) {
        if (!isDriving) return
        blinkerSwitch.press(button, state.x)
        tellBlinker(now)
    }

    private fun tellBlinker(now: Long) {
        val before = blinkerToldAt
        if (blinker == toldBlinker || before != null && now - before < BLINKER_PAUSE_MILLIS) return
        toldBlinker = blinker
        blinkerToldAt = now
        send(RacerMove.Blink(blinker))
    }

    // ── Driving ──

    fun advance(now: Long, traffic: Collection<Vehicle>) {
        val wasBoostReady = car.boostFill >= 1
        val near = traffic.filter { it.placeAt(now) - state.place in -NEAR_METERS..NEAR_METERS }
        val events = car.advance(now, near)
        blinkerSwitch.follow(state.x)
        tellBlinker(now)
        tellHorn(now)
        events.closePasses.forEach { tell(RacerHappening.CloseCall(it.vehicle, it.gap)) }
        if (!wasBoostReady && car.boostFill >= 1) tell(RacerHappening.BoostReady)
        if (now - reportedAt >= REPORT_INTERVAL_MILLIS) report()
        events.hits.forEach(::meet)
        if (finish != null && state.place >= finish && isDriving) crossLine()
    }

    /**
     * Over the line: the car goes on along the road by itself, but nothing counts any more.
     * Keywords: finish, roll, coast, autopilot, road, after
     */
    fun coast(now: Long) {
        car.controls = Controls(steer = wheelFor(state, sideways = 0.0, bend = rules.shortcuts.bendAt(state.place, state.x), car = values))
        car.advance(now, emptyList())
    }

    private fun report() {
        reportedAt = car.time
        send(RacerMove.Drive(++number, epoch, CarReport(startsAt + car.time, car.state, car.controls)))
    }

    private fun meet(hit: Hit) {
        if (hit.kind == HitKind.RAIL && isStillAtRail(hit.at)) return
        tell(RacerHappening.Hit(userId, hit.kind, hit.id, hit.strength))
        send(RacerMove.Hit(epoch, startsAt + hit.at, hit.kind, hit.id))
        if (isDeadly(hit.kind, hit.strength, rules.impact)) getOut(hit.at)
    }

    private fun isStillAtRail(at: Long): Boolean {
        val before = railTouchedAt
        railTouchedAt = at
        return before != null && at - before < RAIL_LEFT_AFTER_MILLIS
    }

    /** The server works out the exact moment from the reports before and after the line. */
    private fun crossLine() {
        report()
        finishedAt = car.time
        tell(RacerHappening.Finished(userId))
    }

    private fun getOut(at: Long, isCaught: Boolean = false) {
        outAt = at
        tell(RacerHappening.Out(userId, isCaught))
    }

    // ── From the server ──

    /** Until the start the driver may still take another car. */
    override fun follow(status: DriverStatus) {
        val before = values
        super.follow(status)
        if (values === before || car.time > 0) return
        val controls = car.controls
        car = RacerCar(car.state, values, car.time, rules).also { it.controls = controls }
    }

    /** [turning]: the car starts to slide with it, see [turningBy]. */
    fun getPushed(sideways: Double, forward: Double, turning: Double = 0.0) = car.pushed(sideways, forward, turning)

    /** The server counts the health, so only it knows when a hit or a ram was one too many. It also decides whom the line has caught. */
    fun onDestroyed(at: Long, isCaught: Boolean) {
        if (outAt == null) getOut(at, isCaught)
    }

    fun putTo(report: CarReport, epoch: Int, lastNumber: Int, now: Long) {
        this.epoch = epoch
        number = maxOf(number, lastNumber)
        car.putTo(report.state, minOf(report.millis(), now))
    }
}
