package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMood
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.VehicleLights

private val Day = StageMood(
    sun = LightColor(Color(0xFFFFF0D8), 3.6f),
    ambient = LightColor(Color(0xFFC4DDF7), 1.05f),
    ground = LightColor(Color(0xFF8E9A78), 0.5f),
    zenith = LightColor(Color(0xFF3B82D6)),
    horizon = LightColor(Color(0xFFD5E6F2)),
    mountains = LightColor(Color(0xFF5A7896)),
    mountainHeight = 1f,
    clouds = 0.8f,
    hazeStart = 45f,
    hazeDensity = 0.0075f,
)

private val Evening = StageMood(
    sun = LightColor(Color(0xFFFFD0AC), 0.42f),
    ambient = LightColor(Color(0xFFA6B8E2), 0.42f),
    ground = LightColor(Color(0xFF70727E), 0.16f),
    zenith = LightColor(Color(0xFF2C4C8E), 0.55f),
    horizon = LightColor(Color(0xFFF3C3A0), 0.5f),
    mountains = LightColor(Color(0xFF33456E), 0.5f),
    mountainHeight = 1f,
    clouds = 0.6f,
    hazeStart = 90f,
    hazeDensity = 0.0025f,
)

/** [front], [rear], [brake] and [signal]: how bright the lamps of a car are. */
internal enum class Daytime(val mood: StageMood, val hasBeams: Boolean, val front: Float, val rear: Float, val brake: Float, val signal: Float) {
    DAY(Day, hasBeams = false, front = 0.9f, rear = 0.45f, brake = 2.4f, signal = 3f),
    EVENING(Evening, hasBeams = true, front = 6f, rear = 1.8f, brake = 5f, signal = 5f),
    ;

    fun lights(isBraking: Boolean = false, isFlashing: Boolean = false, isLeftOn: Boolean = false, isRightOn: Boolean = false) = VehicleLights(
        front = if (isFlashing) FLASH else front,
        rear = if (isBraking) brake else rear,
        left = if (isLeftOn) signal else SIGNAL_OFF,
        right = if (isRightOn) signal else SIGNAL_OFF,
    )

    companion object {
        private const val FLASH = 16f
        private const val SIGNAL_OFF = 0.25f

        /** The same for everybody in a race. */
        fun of(startsAt: Long): Daytime = entries[(startsAt / 1000 % entries.size).toInt()]
    }
}
