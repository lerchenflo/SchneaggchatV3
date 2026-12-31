package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarReport
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DriverStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMove
import kotlin.math.hypot

/** The server and the others hear of the own car this often. */
private const val REPORT_INTERVAL_MILLIS = 80L

/** In meters: with more than this beyond what it can drive the place of a car has jumped over the line. */
private const val JUMP_AT_LINE = 0.5

/** Hammering the button is told no faster than this, the server drops more than five in a second. */
private const val HORN_PAUSE_MILLIS = 200L

/** A held light horn is told again, so that those who come into its reach hear of it. */
private const val HORN_HELD_MILLIS = 500L

/** As with the light horn: whoever hammers the buttons is told a bit later. */
private const val BLINKER_PAUSE_MILLIS = 200L

/** The answer to a fall never takes this long, unless the server saw none. */
private const val LONGEST_FALL_MILLIS = 3_000L

/** Whoever stays this close to one spot off the road for so long is stuck. */
private const val STUCK_WITHIN = 3.0
private const val STUCK_AFTER_MILLIS = 3_000L

/** Whoever had done this share of a trick in the last picture and has not fallen off has made it. */
private const val TRICK_TOLD_FROM = 0.5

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
    /** On a free ride the driver takes another car whenever they like. */
    private val canChangeCar: Boolean = false,
) : Drive(status, startsAt) {

    private var car = carAt(report.state, report.millis())
    override val state: CarState get() = car.state
    override val controls: Controls get() = car.controls

    private var reportedAt = 0L

    override val hornLight = HornLight()
    private var isHornHeld = false
    private var isHornTold = false
    private var hornToldAt: Long? = null

    private val blinkerSwitch = BlinkerSwitch(status.blinker)
    override val chosenBlinker: BlinkerSide get() = blinkerSwitch.chosen
    private var toldBlinker = status.blinker
    private var blinkerToldAt: Long? = null

    /** Where the car has been since [stuckSince], null: not off the road. */
    private var stuckAt: CarState? = null
    private var stuckSince = 0L

    /** Off the road and hardly moving for a while: then the driver can ask to be put back. */
    var isStuck = false
        private set

    override val airHeight: Double get() = car.heightAboveRoad
    override val rampHeight: Double get() = car.rampHeight
    override val trickShare: Double get() = car.trickShare

    /** Whether a trick can begin right now, null: this car can't do any. */
    val canTrick: Boolean? get() = car.canTrick.takeIf { values.isMotorcycle }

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

    /** Only for a motorcycle in the air, see [RacerCar.trick]. */
    fun trick() {
        if (isDriving) car.trick()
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
        fellAt?.let { return goOnAfterFall(it, now) }
        val wasBoostReady = car.boostFill >= 1
        val before = state.place
        val trick = state.trick
        val trickShare = car.trickShare
        val startedAt = car.time
        val near = traffic.filter { it.placeAt(now) - state.place in -NEAR_METERS..NEAR_METERS }
        val events = car.advance(now, near)
        blinkerSwitch.follow(state.x)
        followStuck(now)
        tellBlinker(now)
        tellHorn(now)
        events.closePasses.forEach { tell(RacerHappening.CloseCall(it.vehicle, it.gap)) }
        if (state.trick == Trick.NONE && trickShare >= TRICK_TOLD_FROM && !car.isSpinning(car.time)) tell(RacerHappening.TrickDone(trick))
        if (!wasBoostReady && car.boostFill >= 1) tell(RacerHappening.BoostReady)
        if (now - reportedAt >= REPORT_INTERVAL_MILLIS) report()
        events.hits.forEach(::meet)
        events.fellAt?.let(::fall)
        if (finish != null && isDriving && isOverLine(before, finish, seconds = (car.time - startedAt) / 1000.0)) crossLine()
    }

    /**
     * Watches whether the car has stayed near one spot off the road.
     * Keywords: stuck, offroad, land, standing, button
     */
    private fun followStuck(now: Long) {
        val before = stuckAt
        val isOnLand = isDriving && rules.groundOf(state) == CarGround.LAND
        if (!isOnLand || before == null || hypot(state.place - before.place, state.x - before.x) > STUCK_WITHIN) {
            stuckAt = state.takeIf { isOnLand }
            stuckSince = now
        }
        isStuck = isOnLand && now - stuckSince >= STUCK_AFTER_MILLIS
    }

    /** The server puts the car onto the road and tells where with a correction. */
    fun backOnRoad(now: Long) {
        if (!isStuck) return
        stuckSince = now
        isStuck = false
        send(RacerMove.BackOnRoad(epoch, startsAt + now))
    }

    /**
     * Whether the car has just driven over the line at [finish], from the place [before] in so many [seconds]. Out on the land the nearest place of the road can jump
     * over the line, that is no finish: there the server counts the way on.
     * Keywords: finish, line, cross, place, jump, hairpin
     */
    private fun isOverLine(before: Double, finish: Double, seconds: Double): Boolean =
        before < finish && state.place >= finish && state.place - before <= values.boostSpeed * maxOf(1.0, rules.shortcuts.gainAt(state.place, state.x)) * seconds + JUMP_AT_LINE

    /**
     * Over the line: the car goes on along the road by itself, but nothing counts any more. Until the server knows of the finish it still gets reports, one alone can be lost.
     * [isOver]: the whole race.
     * Keywords: finish, roll, coast, autopilot, road, after, report
     */
    fun coast(now: Long, isOver: Boolean) {
        car.isSteeredByHand = false
        car.controls = Controls(steer = wheelFor(state, sideways = 0.0, bend = rules.shortcuts.bendAt(state.place, state.x), car = values))
        car.advance(now, emptyList())
        if (!isOver && finishedAt != null && status.finishedAt == null && now - reportedAt >= REPORT_INTERVAL_MILLIS) report()
    }

    private fun report() {
        reportedAt = car.time
        send(RacerMove.Drive(++number, epoch, CarReport(startsAt + car.time, car.state, car.controls, airHeight)))
    }

    private fun meet(hit: Hit) {
        countCrash(hit.kind)
        if (hit.kind == HitKind.HAY) hit.id?.let(rules.land::burst)
        tell(RacerHappening.Hit(userId, hit.kind, hit.id, hit.strength))
        send(RacerMove.Hit(epoch, startsAt + hit.at, hit.kind, hit.id))
        if (isDeadly(hit.kind, hit.strength, rules.impact)) getOut(hit.at)
    }

    // ── Falling off a shortcut ──

    /** Where the server says the car goes on after a fall, and its new epoch. */
    private class WayBack(val state: CarState, val epoch: Int)

    private var wayBack: WayBack? = null

    /**
     * The car fell off a shortcut [at] this moment, in milliseconds since the start. With HARD crashes the race is over for it.
     * Keywords: fall, shortcut, bridge, jump, report, out
     */
    private fun fall(at: Long) {
        fellAt = at
        tell(RacerHappening.Fell(userId))
        send(RacerMove.Fall(epoch, startsAt + at))
        if (rules.impact == CrashImpact.HARD) getOut(at)
    }

    /**
     * Where the car stands again. It is seen falling for [FALL_MS] first.
     * Keywords: fall, back, server, epoch, shortcut
     */
    fun returnTo(state: CarState, epoch: Int) {
        wayBack = WayBack(state, epoch)
    }

    /**
     * Puts the car back on the road when it has been falling long enough. Without an answer of the server it waits a bit longer and starts by itself then,
     * the server corrects that if it has to.
     * Keywords: fall, back, road, wait, shortcut, protect
     */
    private fun goOnAfterFall(since: Long, now: Long) {
        val back = wayBack
        if (now < since + if (back != null) FALL_MS else LONGEST_FALL_MILLIS) return
        val start = back?.state ?: rules.shortcuts.at(state.place)?.let { CarState(laneX(rules.lanes - 1), it.from, speed = 0.0, sideways = 0.0) } ?: state
        epoch = back?.epoch ?: epoch
        car.putTo(start, now, protectedUntil = maxOf(status.protectedUntil - startsAt, 0))
        wayBack = null
        fellAt = null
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

    /** Until the start, and all through a free ride, the driver may still take another car. */
    override fun follow(status: DriverStatus) {
        val before = values
        super.follow(status)
        if (values === before || car.time > 0 && !canChangeCar) return
        val controls = car.controls
        car = carAt(car.state, car.time).also { it.controls = controls }
    }

    /**
     * A new car for the driver of this phone, [at] milliseconds since the start.
     * Keywords: car, create, own, driver, hand, start
     */
    private fun carAt(state: CarState, at: Long) = RacerCar(state, values, at, rules).also { it.isSteeredByHand = true }

    /** [turning]: the car starts to slide with it, see [turningBy]. */
    fun getPushed(sideways: Double, forward: Double, turning: Double = 0.0) = car.pushed(sideways, forward, turning)

    /** The server counts the health, so only it knows when a hit or a ram was one too many. It also decides whom the line has caught. */
    fun onDestroyed(at: Long, isCaught: Boolean) {
        if (outAt == null) getOut(at, isCaught)
    }

    fun putTo(report: CarReport, epoch: Int, lastNumber: Int, now: Long, protectedUntil: Long? = null) {
        this.epoch = epoch
        number = maxOf(number, lastNumber)
        wayBack = null
        fellAt = null
        // The server has the car before the line: then it is not over
        if (finish != null && status.finishedAt == null && report.state.place < finish) {
            finishedAt = null
            car.isSteeredByHand = true
        }
        // A boost that the server refused, after a lost connection, ends here: with it the car would soon be wrong again
        val at = minOf(report.millis(), now)
        if (protectedUntil == null) car.putTo(report.state, at, boostUntil = status.boostUntil - startsAt)
        else car.putTo(report.state, at, boostUntil = status.boostUntil - startsAt, protectedUntil = protectedUntil - startsAt)
    }
}
