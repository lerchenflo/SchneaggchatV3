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

private const val AT_RAIL = 0.05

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

    /** The sideways speed of the newest report: what comes from the wheel, and what others or the rail do to the car. */
    private var steered = report.state.sideways
    private var push = 0.0

    /** The part of [push] that goes on, as long as the car leans on something. The rest fades. */
    private var heldPush = 0.0

    private var sidewaysOffset = FadingOffset(0.0, since = 0, CATCH_UP_SIDEWAYS_MILLIS)
    private var alongOffset = FadingOffset(0.0, since = 0, CATCH_UP_ALONG_MILLIS)
    private var spinUntil = 0L
    override val hornLight = HornLight(HORN_GOES_OUT_AFTER_MILLIS)

    override fun isSpinning(now: Long): Boolean = now < spinUntil

    fun follow(next: CarReport, now: Long) {
        if (next === report) return
        val shown = shownAt(now)
        findPush(next)
        report = next
        val told = guessAt(now)
        sidewaysOffset = FadingOffset(shown.x - told.x, since = now, CATCH_UP_SIDEWAYS_MILLIS)
        alongOffset = FadingOffset(shown.place - told.place, since = now, CATCH_UP_ALONG_MILLIS)
    }

    /** The reports only tell the whole sideways speed. Without this a car that steers into another one swings with every report. */
    private fun findPush(next: CarReport) {
        val seconds = (next.at - report.at).coerceAtLeast(1) / 1000.0
        val wanted = sidewaysFor(next.controls.steer, next.state.speed, values)
        steered = wanted + (steered - wanted) * exp(-seconds / STEER_DELAY)
        val left = exp(-seconds / PUSH_FADE)
        val before = push
        push = next.state.sideways - steered
        val goal = (push - before * left) / (1 - left)
        // A single ram is only in one of the two reports
        heldPush = if (push > 0) goal.coerceIn(0.0, minOf(push, maxOf(before, 0.0))) else goal.coerceIn(maxOf(push, minOf(before, 0.0)), 0.0)
    }

    fun advance(now: Long) {
        if (outAt == null) state = shownAt(now)
    }

    /** In meters, only in the picture and only until the next [advance]. */
    fun drawAside(sideways: Double, along: Double) {
        val limit = railX(rules.lanes) - CAR_WIDTH / 2
        state = state.copy(x = (state.x + sideways).coerceIn(-limit, limit), place = state.place + along)
    }

    /** Nobody can push it farther to this [side], 1 is the right one. */
    fun isAtRail(side: Int): Boolean = side * state.x >= railX(rules.lanes) - CAR_WIDTH / 2 - AT_RAIL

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
        val faded = exp(-seconds / PUSH_FADE)
        val x = from.x + (wanted + heldPush) * seconds + (steered - wanted) * STEER_DELAY * (1 - delayed) + (push - heldPush) * PUSH_FADE * (1 - faded)
        val limit = railX(rules.lanes) - CAR_WIDTH / 2
        return CarState(
            x = x.coerceIn(-limit, limit),
            place = from.place + (from.speed + speed) / 2 * seconds,
            speed = speed,
            sideways = wanted + (steered - wanted) * delayed + heldPush + (push - heldPush) * faded,
        )
    }
}
