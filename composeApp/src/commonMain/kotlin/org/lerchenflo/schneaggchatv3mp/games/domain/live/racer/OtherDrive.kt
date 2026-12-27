package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarReport
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DriverStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.FadingOffset
import kotlin.math.exp

/** What the news change is made up for within a few pictures instead of jumping. Along the road slower, nobody rolls backwards. */
private const val CATCH_UP_SIDEWAYS_MILLIS = 90.0
private const val CATCH_UP_ALONG_MILLIS = 300.0

/** Without news the car goes on as before for this long. */
private const val LONGEST_GUESS_MILLIS = 2_000L

/** While the button is held the news of it come every half a second. */
private const val HORN_GOES_OUT_AFTER_MILLIS = 900L

/** Follows what the server tells about somebody else. Between the reports the car goes on as its driver steered last. */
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

    private var sidewaysOffset = FadingOffset(0.0, since = 0, CATCH_UP_SIDEWAYS_MILLIS)
    private var alongOffset = FadingOffset(0.0, since = 0, CATCH_UP_ALONG_MILLIS)
    private var spinUntil = 0L
    override val hornLight = HornLight(HORN_GOES_OUT_AFTER_MILLIS)

    override fun isSpinning(now: Long): Boolean = now < spinUntil

    fun follow(next: CarReport, now: Long) {
        if (next === report) return
        val shown = shownAt(now)
        report = next
        val told = guessAt(now)
        sidewaysOffset = FadingOffset(shown.x - told.x, since = now, CATCH_UP_SIDEWAYS_MILLIS)
        alongOffset = FadingOffset(shown.place - told.place, since = now, CATCH_UP_ALONG_MILLIS)
    }

    fun advance(now: Long) {
        if (outAt == null) state = shownAt(now)
    }

    /** In meters, only in the picture and only until the next [advance]. */
    fun drawAside(sideways: Double, along: Double) {
        val limit = railX(rules.lanes) - CAR_WIDTH / 2
        state = state.copy(x = (state.x + sideways).coerceIn(-limit, limit), place = state.place + along)
    }

    fun spin(at: Long, strength: Double) {
        spinUntil = at + spinMillis(strength, rules.impact)
    }

    private fun shownAt(now: Long): CarState = guessAt(now).let {
        it.copy(x = it.x + sidewaysOffset.at(now), place = it.place + alongOffset.at(now))
    }

    private fun guessAt(now: Long): CarState {
        val seconds = (now - report.millis()).coerceIn(0, LONGEST_GUESS_MILLIS) / 1000.0
        val from = report.state
        val speed = speedAfter(from.speed, seconds, controls.hasGas, controls.hasBrake, isBoosting(now), values, lowestSpeed(now, rules.isPaceRising))
        val wanted = sidewaysFor(controls.steer, speed, values)
        val delayed = exp(-seconds / STEER_DELAY)
        val x = from.x + wanted * seconds + (from.sideways - wanted) * STEER_DELAY * (1 - delayed)
        val limit = railX(rules.lanes) - CAR_WIDTH / 2
        return CarState(
            x = x.coerceIn(-limit, limit),
            place = from.place + (from.speed + speed) / 2 * seconds,
            speed = speed,
            sideways = wanted + (from.sideways - wanted) * delayed,
        )
    }
}
