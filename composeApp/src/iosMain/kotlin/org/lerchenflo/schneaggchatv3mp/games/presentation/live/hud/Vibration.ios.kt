package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreHaptics.CHHapticEngine
import platform.CoreHaptics.CHHapticEvent
import platform.CoreHaptics.CHHapticEventParameter
import platform.CoreHaptics.CHHapticEventParameterIDHapticIntensity
import platform.CoreHaptics.CHHapticEventParameterIDHapticSharpness
import platform.CoreHaptics.CHHapticEventTypeHapticContinuous
import platform.CoreHaptics.CHHapticPattern
import kotlin.time.DurationUnit

/** Between a dull rumble (0) and a sharp click (1). */
private const val SHARPNESS = 0.4f

@Composable
internal actual fun rememberVibrationMotor(): VibrationMotor {
    val motor = remember { HapticMotor() }
    DisposableEffect(motor) { onDispose { motor.stop() } }
    return motor
}

@OptIn(ExperimentalForeignApi::class)
private class HapticMotor : VibrationMotor {
    // Null on an iPad and in the simulator, they can't vibrate
    private val engine = if (CHHapticEngine.capabilitiesForHardware().supportsHaptics) newEngine() else null

    init {
        // Starting takes a moment, too long for the first crash
        engine?.startAndReturnError(null)
    }

    /** Kotlin throws where iOS gives no engine back. */
    private fun newEngine(): CHHapticEngine? = runCatching { CHHapticEngine(andReturnError = null) }.getOrNull()?.apply { playsHapticsOnly = true }

    override fun play(vibration: Vibration) {
        val engine = engine ?: return
        // Does nothing while it runs. It stops with every trip to another app
        if (!engine.startAndReturnError(null)) return
        val pattern = vibration.toPattern() ?: return
        engine.createPlayerWithPattern(pattern, error = null)?.startAtTime(0.0, error = null)
    }

    fun stop() {
        engine?.stopWithCompletionHandler(null)
    }

    private fun Vibration.toPattern(): CHHapticPattern? {
        val event = CHHapticEvent(
            eventType = CHHapticEventTypeHapticContinuous,
            parameters = listOf(
                CHHapticEventParameter(parameterID = CHHapticEventParameterIDHapticIntensity, value = strength),
                CHHapticEventParameter(parameterID = CHHapticEventParameterIDHapticSharpness, value = SHARPNESS),
            ),
            relativeTime = 0.0,
            duration = length.toDouble(DurationUnit.SECONDS),
        )
        return runCatching { CHHapticPattern(events = listOf(event), parameters = emptyList<Any>(), error = null) }.getOrNull()
    }
}
