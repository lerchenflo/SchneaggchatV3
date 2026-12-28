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

/** The way of a car is worked out in such steps. */
private const val STEP_SECONDS = 0.02

/** Without news the car goes on as before for this long. */
private const val LONGEST_GUESS_MILLIS = 2_000L

/** In meters per second: less than this comes from the bend, not from others. */
private const val HARDLY_PUSHED = 1.0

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

    /** The sideways speed of the newest report: what comes from the wheel and the bend as in [RacerCar], and what others or the rail do to the car. */
    private var steered = Steered(wheel = report.state.sideways - report.state.speed * rules.shortcuts.directionAt(report.state.place, report.state.x))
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
        val shortcuts = rules.shortcuts
        val direction = shortcuts.directionAt(next.state.place, next.state.x)
        val directionBefore = shortcuts.directionAt(report.state.place, report.state.x) + shortcuts.turnBetween(report.state.place, next.state.place, next.state.x)
        val bend = shortcuts.bendAt(next.state.place, next.state.x) + (direction - directionBefore) / (next.state.speed * seconds)
        steered = byWheelAfter(steered, next.state, next.controls, bend, seconds)
        val left = exp(-seconds / PUSH_FADE)
        val before = push
        push = next.state.sideways - next.state.speed * direction - steered.sideways
        if (before == 0.0 && abs(push) < HARDLY_PUSHED) {
            steered = steered.copy(drift = steered.drift + push)
            push = 0.0
        }
        val goal = (push - before * left) / (1 - left)
        // A single ram is only in one of the two reports
        heldPush = if (push > 0) goal.coerceIn(0.0, minOf(push, maxOf(before, 0.0))) else goal.coerceIn(maxOf(push, minOf(before, 0.0)), 0.0)
    }

    fun advance(now: Long) {
        if (outAt == null) state = shownAt(now)
    }

    /** In meters, only in the picture and only until the next [advance]. */
    fun drawAside(sideways: Double, along: Double) {
        state = state.copy(x = state.x + sideways, place = state.place + along).heldAt(state)
    }

    fun spin(at: Long, strength: Double) {
        spinUntil = at + spinMillis(strength, rules.impact)
    }

    private fun shownAt(now: Long): CarState = guessAt(now).let {
        it.copy(x = it.x + sidewaysOffset.at(now), place = it.place + alongOffset.at(now), turn = it.turn + turnOffset.at(now)).heldAt(it)
    }

    /** Goes on from the last report as the phone of its driver works it out, see [RacerCar]. */
    private fun guessAt(now: Long): CarState {
        val lowest = rules.lowestAt(now, report.state.place)
        val held = if (report.state.isSliding) 0.0 else heldPush
        val shortcuts = rules.shortcuts
        var car = report.state
        var byWheel = steered
        var direction = shortcuts.directionAt(car.place, car.x)
        var byOthers = push
        var left = (now - report.millis()).coerceIn(0, LONGEST_GUESS_MILLIS) / 1000.0
        while (left > 0) {
            val seconds = minOf(left, STEP_SECONDS)
            left -= seconds
            val bend = shortcuts.bendAt(car.place, car.x)
            val turned = shortcuts.directionAt(car.place, car.x)
            val turning = if (car.isSliding) turnAfter(car.turn, car.turnSpeed, controls.steer, car.speed, bend, seconds) else Turning(0.0, 0.0)
            val hasGas = controls.hasGas && abs(turning.turn) < RacerCar.SLIDE_HAS_GAS
            val rolling = speedAfter(car.speed, seconds, hasGas, controls.hasBrake, isBoosting(now), values, lowest, slope = rules.road.slopeAt(car.place))
            val speed = speedInSlide(rolling, turning.turn, seconds, lowest)
            byWheel = byWheelAfter(byWheel, car.copy(speed = speed), controls, bend + (turned - direction) / (speed * seconds), seconds)
            byOthers = held + (byOthers - held) * exp(-seconds / PUSH_FADE)
            val place = car.place + (car.speed + speed) / 2 * seconds * shortcuts.gainAt(car.place, car.x)
            direction = turned + shortcuts.turnBetween(car.place, place, car.x)
            val sideways = byWheel.sideways + speed * direction + byOthers
            car = CarState(car.x + sideways * seconds, place, speed, sideways, turning.turn, turning.turnSpeed).heldAt(car)
        }
        return car
    }

    /** What the sideways speed [before] becomes, without what others do to the car. */
    private fun byWheelAfter(before: Steered, car: CarState, controls: Controls, bend: Double, seconds: Double): Steered {
        if (!car.isSliding) return steeredAfter(before, controls.steer, car.speed, bend, values, seconds)
        val wanted = sidewaysInSlide(controls.steer, car.speed, car.turn, values)
        return Steered(wheel = wanted + (before.sideways - wanted) * exp(-seconds / STEER_DELAY))
    }

    /** Between the edges of the road or of the shortcut where the car was [before]. */
    private fun CarState.heldAt(before: CarState): CarState {
        val room = rules.shortcuts.roomAt(place, before.x)
        val half = widthOf(values) / 2
        return copy(x = x.coerceIn(room.left + half, room.right - half))
    }
}
