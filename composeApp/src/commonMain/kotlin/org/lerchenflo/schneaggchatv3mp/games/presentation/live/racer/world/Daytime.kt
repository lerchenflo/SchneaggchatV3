package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import io.github.erkko68.filament.compose.scene.PostProcessing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.NightLook
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.PhotoLook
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
    sun = LightColor(Color(0xFFFFCBA2), 1.35f),
    ambient = LightColor(Color(0xFFB0C4F0), 0.9f),
    ground = LightColor(Color(0xFF70727E), 0.4f),
    zenith = LightColor(Color(0xFF2F63B4), 1f),
    horizon = LightColor(Color(0xFFFFCBA0), 0.95f),
    mountains = LightColor(Color(0xFF46598E), 0.9f),
    mountainHeight = 1f,
    clouds = 0.9f,
    hazeStart = 55f,
    hazeDensity = 0.0045f,
    haze = LightColor(Color(0xFFA9A3C0), 0.8f),
)

/** [front], [rear], [brake] and [signal]: how bright the lamps of a car are. */
internal enum class Daytime(val mood: StageMood, val look: PostProcessing, val hasBeams: Boolean, val front: Float, val rear: Float, val brake: Float, val signal: Float) {
    DAY(Day, PhotoLook, hasBeams = false, front = 2.2f, rear = 0.45f, brake = 2.4f, signal = 3f),
    EVENING(Evening, NightLook, hasBeams = true, front = 9f, rear = 2.2f, brake = 5f, signal = 5f),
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
