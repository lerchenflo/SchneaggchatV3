package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarReport
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DriverStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.FadingOffset
import kotlin.math.abs

/** What the news change is made up for within a few pictures instead of jumping. Along the road slower, nobody rolls backwards. */
private const val CATCH_UP_SIDEWAYS_MILLIS = 90.0
private const val CATCH_UP_ALONG_MILLIS = 300.0

/** Without news the car goes on as before for this long. */
private const val LONGEST_GUESS_MILLIS = 2_000L

/** While the button is held the news of it come every half a second. */
private const val HORN_GOES_OUT_AFTER_MILLIS = 900L

/** In meters. Whoever is put somewhere else is not drawn on the way there. */
private const val JUMPS_FROM = 40.0

/** Follows what the server tells about somebody else. Between the reports a [RacerCar] goes on as its driver steered last, by the same rules as on their phone. */
class OtherDrive(
    status: DriverStatus,
    private var report: CarReport,
    startsAt: Long,
    private val rules: RaceRules,
) : Drive(status, startsAt) {
    override var state: CarState = report.state
        private set
    override val chosenBlinker: BlinkerSide get() = status.blinker
    override val controls: Controls get() = report.controls

    private var car = RacerCar(report.state, values, report.millis(), rules)
    private var sidewaysOffset = FadingOffset(0.0, since = 0, CATCH_UP_SIDEWAYS_MILLIS)
    private var alongOffset = FadingOffset(0.0, since = 0, CATCH_UP_ALONG_MILLIS)
    private var turnOffset = FadingOffset(0.0, since = 0, CATCH_UP_SIDEWAYS_MILLIS)
    private var spinUntil = 0L

    /** The ramp trucks on the road right now. */
    private var ramps: Collection<Vehicle> = emptyList()
    override val hornLight = HornLight(HORN_GOES_OUT_AFTER_MILLIS)

    override fun isSpinning(now: Long): Boolean = now < spinUntil

    override val airHeight: Double get() = car.heightAboveRoad
    override val rampHeight: Double get() = car.rampHeight
    override val trickShare: Double get() = car.trickShare

    /** Until the start the driver may still take another car. */
    override fun follow(status: DriverStatus) {
        val before = values
        super.follow(status)
        if (values !== before) car = RacerCar(report.state, values, report.millis(), rules)
    }

    /**
     * Goes on from the [next] report. The drawn car slides to its new way instead of jumping there.
     * Keywords: report, news, follow, server, smooth, offset
     */
    fun follow(next: CarReport, now: Long) {
        if (next === report || isFalling(now)) return
        fellAt = null
        val shown = shownAt(now)
        report = next
        car.putTo(next.state, next.millis(), boostUntil = status.boostUntil - startsAt, toldHeight = next.airHeight)
        car.controls = next.controls
        val told = guessAt(now)
        // Onto a way or off it the numbers across change by far more than a car moves
        if (abs(shown.place - told.place) > JUMPS_FROM || abs(shown.x - told.x) > JUMPS_FROM) return stopSliding()
        sidewaysOffset = FadingOffset(shown.x - told.x, since = now, CATCH_UP_SIDEWAYS_MILLIS)
        alongOffset = FadingOffset(shown.place - told.place, since = now, CATCH_UP_ALONG_MILLIS)
        turnOffset = FadingOffset(wrapped(shown.turn - told.turn), since = now, CATCH_UP_SIDEWAYS_MILLIS)
    }

    private fun stopSliding() {
        sidewaysOffset = FadingOffset(0.0, since = 0, CATCH_UP_SIDEWAYS_MILLIS)
        alongOffset = FadingOffset(0.0, since = 0, CATCH_UP_ALONG_MILLIS)
        turnOffset = FadingOffset(0.0, since = 0, CATCH_UP_SIDEWAYS_MILLIS)
    }

    /**
     * The car falls off a shortcut from now on. For [FALL_MS] nothing new moves it.
     * Keywords: fall, bridge, shortcut, other, driver
     */
    fun fall(now: Long) {
        fellAt = now
    }

    private fun isFalling(now: Long): Boolean = fellAt.let { it != null && now < it + FALL_MS }

    /**
     * Drives on to [now]. [ramps]: the ramp trucks on the road, the car drives up on them as on the phone of its driver.
     * Keywords: advance, other, driver, ramp, now
     */
    fun advance(now: Long, ramps: Collection<Vehicle>) {
        this.ramps = ramps
        if (outAt == null && !isFalling(now)) state = shownAt(now)
    }

    /** In meters, only in the picture and only until the next [advance]. */
    fun drawAside(sideways: Double, along: Double) {
        state = state.copy(x = state.x + sideways, place = state.place + along).heldAt(state)
    }

    fun spin(at: Long, strength: Double) {
        spinUntil = at + spinMillis(strength, rules.impact)
    }

    private fun shownAt(now: Long): CarState = guessAt(now).let {
        it.copy(x = it.x + sidewaysOffset.at(now), place = it.place + alongOffset.at(now), turn = wrapped(it.turn + turnOffset.at(now))).heldAt(it)
    }

    /**
     * Where the car probably is [now], as the phone of its driver works it out. The traffic is left out, hits are told by the server.
     * Keywords: guess, extrapolate, predict, report, position, now
     */
    private fun guessAt(now: Long): CarState {
        car.advance(minOf(now, report.millis() + LONGEST_GUESS_MILLIS), emptyList(), ramps)
        return car.state
    }

    /** Between the edges of the road or of the shortcut where the car was [before]. */
    private fun CarState.heldAt(before: CarState): CarState {
        val room = rules.shortcuts.roomAt(place, before.x)
        val half = widthOf(values) / 2
        return copy(x = x.coerceIn(room.left + half, room.right - half))
    }
}
