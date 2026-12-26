package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Drive
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Follower
import kotlin.math.abs

/** Shorter than the pause between two taps, so that quick ones are still seen one by one. */
private const val FLASH_MILLIS = 160L

/** One flash for each tap. [since]: when the driver flashed the lights, null: never. */
internal fun isFlashing(now: Long, since: Long?): Boolean = since != null && now - since in 0 until FLASH_MILLIS

/** What the orange lamps tell the others. */
internal enum class Signal(val isLeft: Boolean = false, val isRight: Boolean = false) {
    NONE,
    LEFT(isLeft = true),
    RIGHT(isRight = true),
    HAZARDS(isLeft = true, isRight = true),
}

internal const val SIGNAL_BLINK_MILLIS = 340L

internal fun BlinkerSide.toSignal(): Signal = when (this) {
    BlinkerSide.OFF -> Signal.NONE
    BlinkerSide.LEFT -> Signal.LEFT
    BlinkerSide.RIGHT -> Signal.RIGHT
    BlinkerSide.HAZARD -> Signal.HAZARDS
}

/** While somebody brakes as hard as possible. */
private const val QUICK_BLINK_MILLIS = SIGNAL_BLINK_MILLIS / 3

/** The rhythm of a signal. It counts from when this phone hears of it, so it always begins with light. */
internal class Blinker {
    private var signal = Signal.NONE
    private var blinkMillis = SIGNAL_BLINK_MILLIS
    private var since = 0L

    /** Which lamps are lit at this moment. */
    fun lit(wanted: Signal, now: Long, isQuick: Boolean = false): Signal {
        val wantedMillis = if (isQuick) QUICK_BLINK_MILLIS else SIGNAL_BLINK_MILLIS
        if (wanted != signal || wantedMillis != blinkMillis) {
            signal = wanted
            blinkMillis = wantedMillis
            since = now
        }
        return if ((now - since) / blinkMillis % 2 == 0L) signal else Signal.NONE
    }
}

/** In meters per second, slower or shorter is only keeping the lane. */
private const val MOVES_ASIDE_FROM = 2.0
private const val MOVES_ASIDE_AFTER_MILLIS = 120L
private const val KEPT_ON_MILLIS = SIGNAL_BLINK_MILLIS * 2

/** Blinks by itself towards the side the car moves to, and a moment longer. */
internal class LaneChangeSignal {
    private var signal = Signal.NONE
    private var side = Signal.NONE
    private var movesSince = 0L
    private var lastMovedAt = 0L

    /** [sideways]: the speed of the car to the right. */
    fun follow(sideways: Double, now: Long): Signal {
        val movesTo = if (abs(sideways) < MOVES_ASIDE_FROM) Signal.NONE else if (sideways < 0) Signal.LEFT else Signal.RIGHT
        if (movesTo != side) movesSince = now
        side = movesTo
        if (side != Signal.NONE && now - movesSince >= MOVES_ASIDE_AFTER_MILLIS) {
            signal = side
            lastMovedAt = now
        }
        if (now - lastMovedAt > KEPT_ON_MILLIS) signal = Signal.NONE
        return signal
    }
}

private const val FULL_BRAKE_AFTER_MILLIS = 400L

/** In meters per second, 130 km/h. */
private const val FULL_BRAKE_FROM = 36.0

/** In meters per second, each second. At the lowest speed the pedal does nothing any more. */
private const val REALLY_SLOWER = 5f
private const val SLOWNESS_SECONDS = 0.12f
private const val FLICKER_MILLIS = 110L
private const val WARNS_AT_LEAST_MILLIS = 2_000L

/** Whoever brakes hard flickers at the rear, and the hazard lights go on until there is gas again, quicker as long as the car brakes hard. */
internal class BrakeLights {
    private val slowing = Follower(SLOWNESS_SECONDS)
    private var speedBefore: Double? = null
    private var brakesSince: Long? = null
    private var hardSince: Long? = null
    private var warnsSince: Long? = null

    var isLit = false
        private set
    val isWarning: Boolean get() = warnsSince != null
    val isBrakingHard: Boolean get() = hardSince != null

    fun follow(drive: Drive, now: Long, seconds: Float) {
        val speed = drive.shown.speed
        if (seconds > 0f) slowing.follow((((speedBefore ?: speed) - speed) / seconds).toFloat(), seconds)
        speedBefore = speed
        brakesSince = if (drive.controls.hasBrake) brakesSince ?: now else null
        hardSince = if (isHard(speed, now)) hardSince ?: now else null
        warnsSince = if (hardSince != null) warnsSince ?: now else warnsSince?.takeUnless { drive.controls.hasGas && now - it > WARNS_AT_LEAST_MILLIS }
        isLit = brakesSince != null && hardSince.let { it == null || (now - it) / FLICKER_MILLIS % 2 == 1L }
    }

    private fun isHard(speed: Double, now: Long): Boolean {
        val isLongEnough = now - (brakesSince ?: return false) >= FULL_BRAKE_AFTER_MILLIS
        return isLongEnough && slowing.value > REALLY_SLOWER && (hardSince != null || speed > FULL_BRAKE_FROM)
    }
}
