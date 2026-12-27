package org.lerchenflo.schneaggchatv3mp.games.domain.live.racer

import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarReport
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DriverStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.FadingOffset
import kotlin.math.abs
import kotlin.math.exp

/** What the news change is made up for within a few pictures instead of jumping. Along the road slower, nobody rolls backwards. */
private const val CATCH_UP_SIDEWAYS_MILLIS = 90.0
private const val CATCH_UP_ALONG_MILLIS = 300.0

/** A car that slides is worked out in such steps. */
private const val SLIDE_STEP_SECONDS = 0.02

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

    /** The sideways speed of the newest report: what comes from the wheel, and what others or the rail do to the car. */
    private var steered = report.state.sideways
    private var push = 0.0

    /** The part of [push] that goes on, as long as the car leans on something. The rest fades. */
    private var heldPush = 0.0

    private var sidewaysOffset = FadingOffset(0.0, since = 0, CATCH_UP_SIDEWAYS_MILLIS)
    private var alongOffset = FadingOffset(0.0, since = 0, CATCH_UP_ALONG_MILLIS)
    private var turnOffset = FadingOffset(0.0, since = 0, CATCH_UP_SIDEWAYS_MILLIS)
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
        turnOffset = FadingOffset(shown.turn - told.turn, since = now, CATCH_UP_SIDEWAYS_MILLIS)
    }

    /** The reports only tell the whole sideways speed. Without this a car that steers into another one swings with every report. */
    private fun findPush(next: CarReport) {
        val seconds = (next.at - report.at).coerceAtLeast(1) / 1000.0
        val wanted = wantedSideways(next.state, next.controls)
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
        val limit = mostX(state)
        state = state.copy(x = (state.x + sideways).coerceIn(-limit, limit), place = state.place + along)
    }

    fun spin(at: Long, strength: Double) {
        spinUntil = at + spinMillis(strength, rules.impact)
    }

    private fun shownAt(now: Long): CarState = guessAt(now).let {
        it.copy(x = it.x + sidewaysOffset.at(now), place = it.place + alongOffset.at(now), turn = it.turn + turnOffset.at(now))
    }

    private fun guessAt(now: Long): CarState {
        val seconds = (now - report.millis()).coerceIn(0, LONGEST_GUESS_MILLIS) / 1000.0
        val from = report.state
        if (from.isSliding) return slideOn(from, seconds, now)
        val speed = speedAfter(from.speed, seconds, controls.hasGas, controls.hasBrake, isBoosting(now), values, lowestSpeed(now, rules.isPaceRising))
        val wanted = sidewaysFor(controls.steer, speed, values)
        val delayed = exp(-seconds / STEER_DELAY)
        val faded = exp(-seconds / PUSH_FADE)
        val x = from.x + (wanted + heldPush) * seconds + (steered - wanted) * STEER_DELAY * (1 - delayed) + (push - heldPush) * PUSH_FADE * (1 - faded)
        val limit = mostX(from)
        return CarState(
            x = x.coerceIn(-limit, limit),
            place = from.place + (from.speed + speed) / 2 * seconds,
            speed = speed,
            sideways = wanted + (steered - wanted) * delayed + heldPush + (push - heldPush) * faded,
        )
    }

    /** As the phone of its driver works it out, see [RacerCar]. In between the tires may hold again. */
    private fun slideOn(from: CarState, seconds: Double, now: Long): CarState {
        val lowest = lowestSpeed(now, rules.isPaceRising)
        var car = from
        var byWheel = steered
        var byOthers = push
        var left = seconds
        while (left > 0) {
            val step = minOf(left, SLIDE_STEP_SECONDS)
            left -= step
            val turning = if (car.isSliding) turnAfter(car.turn, car.turnSpeed, controls.steer, car.speed, bend = 0.0, step) else Turning(0.0, 0.0)
            val hasGas = controls.hasGas && abs(turning.turn) < RacerCar.SLIDE_HAS_GAS
            val rolling = speedAfter(car.speed, step, hasGas, controls.hasBrake, isBoosting(now), values, lowest)
            val speed = speedInSlide(rolling, turning.turn, step, lowest)
            val wanted = wantedSideways(car.copy(speed = speed), controls)
            byWheel = wanted + (byWheel - wanted) * exp(-step / STEER_DELAY)
            byOthers *= exp(-step / PUSH_FADE)
            val sideways = byWheel + byOthers
            car = CarState(car.x + sideways * step, car.place + (car.speed + speed) / 2 * step, speed, sideways, turning.turn, turning.turnSpeed)
        }
        val limit = mostX(car)
        return car.copy(x = car.x.coerceIn(-limit, limit))
    }

    private fun wantedSideways(car: CarState, controls: Controls): Double =
        if (car.isSliding) sidewaysInSlide(controls.steer, car.speed, car.turn, values) else sidewaysFor(controls.steer, car.speed, values)

    private fun mostX(car: CarState): Double = railX(rules.lanes) - car.widthOf(values) / 2
}
