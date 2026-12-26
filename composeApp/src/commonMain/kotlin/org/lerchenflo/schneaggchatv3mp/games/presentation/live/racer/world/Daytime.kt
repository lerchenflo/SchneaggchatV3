package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import io.github.erkko68.filament.compose.scene.PostProcessing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.NightLook
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.PhotoLook
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMood
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.VehicleLights

private val Day = StageMood(
    sun = LightColor(Color(0xFFFFEBCB), 4.4f),
    ambient = LightColor(Color(0xFFBCD8F8), 0.95f),
    ground = LightColor(Color(0xFF8E9A78), 0.5f),
    zenith = LightColor(Color(0xFF3B82D6)),
    horizon = LightColor(Color(0xFFD5E6F2)),
    mountains = LightColor(Color(0xFF5A7896)),
    mountainHeight = 1f,
    clouds = 0.8f,
    hazeStart = 60f,
    hazeDensity = 0.0048f,
    haze = LightColor(Color(0xFFBFD6EA), 0.92f),
    // From behind on the right: the trees there throw their shadows ahead over the own lanes
    sunDirection = Point3(-0.64f, -0.46f, -0.62f).normalized(),
)

private val Evening = StageMood(
    sun = LightColor(Color(0xFFFFAE70), 3.4f),
    ambient = LightColor(Color(0xFFB0C0EE), 0.8f),
    ground = LightColor(Color(0xFF70727E), 0.4f),
    zenith = LightColor(Color(0xFF2F63B4), 1f),
    horizon = LightColor(Color(0xFFFFCBA0), 0.95f),
    mountains = LightColor(Color(0xFF46598E), 0.9f),
    mountainHeight = 1f,
    clouds = 0.9f,
    hazeStart = 55f,
    hazeDensity = 0.0045f,
    haze = LightColor(Color(0xFFA9A3C0), 0.8f),
    // Low above the mountains ahead
    sunDirection = Point3(-0.57f, -0.25f, 0.78f).normalized(),
    sunInHaze = 12f,
)

/** [front], [rear], [brake] and [signal]: how bright the lamps of a car are, [windows]: those of the houses where somebody is at home. */
internal enum class Daytime(val mood: StageMood, val look: PostProcessing, val hasBeams: Boolean, val windows: Float, val front: Float, val rear: Float, val brake: Float, val signal: Float) {
    DAY(Day, PhotoLook, hasBeams = false, windows = 0f, front = 2.2f, rear = 0.45f, brake = 7f, signal = 7f),
    EVENING(Evening, NightLook, hasBeams = true, windows = 5f, front = 9f, rear = 2.2f, brake = 9f, signal = 12f),
    ;

    fun lights(isBraking: Boolean = false, isFlashing: Boolean = false, signal: Signal = Signal.NONE) = VehicleLights(
        front = if (isFlashing) FLASH else front,
        rear = if (isBraking) brake else rear,
        left = if (signal.isLeft) this.signal else SIGNAL_OFF,
        right = if (signal.isRight) this.signal else SIGNAL_OFF,
        isBraking = isBraking,
    )

    companion object {
        private const val FLASH = 16f
        private const val SIGNAL_OFF = 0.05f

        /** The same for everybody in a race. */
        fun of(startsAt: Long): Daytime = entries[(startsAt / 1000 % entries.size).toInt()]
    }
}
