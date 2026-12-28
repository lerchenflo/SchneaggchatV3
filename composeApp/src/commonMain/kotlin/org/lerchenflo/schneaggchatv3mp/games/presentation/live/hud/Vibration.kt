package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** [strength] from 0 to 1. A phone that knows only one strength tells them apart by their length. */
internal data class Vibration(val strength: Float, val length: Duration) {
    /** [share] of the way to [stronger]. */
    fun towards(stronger: Vibration, share: Float) =
        Vibration(strength = strength + (stronger.strength - strength) * share, length = length + (stronger.length - length) * share.toDouble())

    companion object {
        /** Hardly felt: one of many in a row, like coins. */
        val TOUCH = Vibration(strength = 0.2f, length = 12.milliseconds)
        /** Something passed closely, a step was taken. */
        val TICK = Vibration(strength = 0.4f, length = 20.milliseconds)
        /** Something good: picked up, ready, it is the own turn. */
        val CONFIRM = Vibration(strength = 0.6f, length = 40.milliseconds)
        /** Touched something on the way. */
        val SCRAPE = Vibration(strength = 0.5f, length = 80.milliseconds)
        /** Somebody or something pushed the player around, or time runs out. */
        val PUSH = Vibration(strength = 0.75f, length = 180.milliseconds)
        val CRASH = Vibration(strength = 1f, length = 450.milliseconds)
    }
}

/** The motor of the device. */
internal fun interface VibrationMotor {
    /** Ends a vibration that still runs. */
    fun play(vibration: Vibration)
}

/** Does nothing on a device that can't vibrate. Doesn't depend on the system's vibration for touches. */
@Composable
internal expect fun rememberVibrationMotor(): VibrationMotor

@Composable
internal fun rememberVibrator(): GameVibrator {
    val motor = rememberVibrationMotor()
    return remember(motor) { GameVibrator(motor) }
}

/** Lets a strong vibration end before a weaker one, else a tick would cut a crash short. */
internal class GameVibrator(private val motor: VibrationMotor, private val time: TimeSource = TimeSource.Monotonic) {
    private var running: Vibration? = null
    private var start = time.markNow()

    fun play(vibration: Vibration) {
        val stronger = running?.takeIf { it.strength > vibration.strength && start.elapsedNow() < it.length }
        if (stronger != null) return
        running = vibration
        start = time.markNow()
        motor.play(vibration)
    }
}
