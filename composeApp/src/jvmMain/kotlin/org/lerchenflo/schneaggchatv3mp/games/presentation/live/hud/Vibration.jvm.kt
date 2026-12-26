package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import androidx.compose.runtime.Composable

private val NO_MOTOR = VibrationMotor { }

@Composable
internal actual fun rememberVibrationMotor(): VibrationMotor = NO_MOTOR
