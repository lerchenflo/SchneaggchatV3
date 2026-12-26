package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

private const val MAX_AMPLITUDE = 255

@Composable
internal actual fun rememberVibrationMotor(): VibrationMotor {
    val context = LocalContext.current
    return remember(context) { vibrationMotor(context) }
}

private fun vibrationMotor(context: Context): VibrationMotor {
    val vibrator = context.vibrator()
    val isAllowed = ContextCompat.checkSelfPermission(context, Manifest.permission.VIBRATE) == PackageManager.PERMISSION_GRANTED
    if (vibrator == null || !vibrator.hasVibrator() || !isAllowed) return VibrationMotor { }
    return VibrationMotor { vibrator.playInGame(it.toEffect(hasStrengths = vibrator.hasAmplitudeControl())) }
}

private fun Context.vibrator(): Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) getSystemService(VibratorManager::class.java)?.defaultVibrator
    else getSystemService(Vibrator::class.java)

private fun Vibration.toEffect(hasStrengths: Boolean): VibrationEffect {
    val amplitude = if (hasStrengths) (strength * MAX_AMPLITUDE).roundToInt().coerceIn(1, MAX_AMPLITUDE) else VibrationEffect.DEFAULT_AMPLITUDE
    return VibrationEffect.createOneShot(length.inWholeMilliseconds, amplitude)
}

/** Named as a part of the game: as an answer to a touch, Android leaves it out when touch vibration is off. */
@RequiresPermission(Manifest.permission.VIBRATE)
private fun Vibrator.playInGame(effect: VibrationEffect) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
    } else {
        @Suppress("DEPRECATION")
        vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
    }
}
