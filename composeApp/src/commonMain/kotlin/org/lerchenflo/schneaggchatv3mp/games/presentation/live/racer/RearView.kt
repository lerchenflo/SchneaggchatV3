package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarBehind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Drive
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.LANE_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.VehicleKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.carsBehind
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.Vibration
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.rememberVibrator
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.isFlashing
import kotlin.math.abs

/** Flashed at is only who is this close ahead, in the same lane or the next one. */
private const val FLASHED_AT_METERS = 100.0
private const val FLASHED_AT_SIDEWAYS = 1.5 * LANE_WIDTH

/** The eye still sees a flash for a moment after it went out. */
private const val FLARE_FADES_SECONDS = 0.16f

private const val CAR_HEIGHT = 1.45

/** A car in the mirror, in meters. [color] is null for the traffic, [flare] is how bright its light horn shines right now, from 0 to 1. */
internal class MirroredCar(val width: Double, val height: Double, val gap: Double, val sideways: Double, val color: Color?, val flare: Float)

/** Who is behind the followed car, and how their light horn shines on it. Follows every picture: a flash is over after a moment. */
@Stable
internal class RearView(private val race: RacerRace, private val followedId: String?) {
    /** The farthest first. */
    var mirrored by mutableStateOf<List<MirroredCar>>(emptyList())
        private set

    /** Nobody looks into the mirror of a wreck. */
    var hasMirror by mutableStateOf(false)
        private set
    val glow = HornGlow()

    private val happenings = race.happenings.reader()
    private val flashedAt = HashMap<String, Long>()
    private val flares = HashMap<String, Float>()

    /** [onFlashedAt]: somebody new flashes at the followed car. */
    fun advance(seconds: Float, onFlashedAt: () -> Unit) {
        val followed = followedId?.let(race::find)
        val cars = followed?.let(race::carsBehind).orEmpty()
        happenings.readNew { happening -> if (happening is RacerHappening.LightHorn) onFlash(happening.userId, cars, onFlashedAt) }
        glow.advance(cars, race.now, seconds)
        hasMirror = followed?.isDriving == true && !race.isOver
        mirrored = cars.map { mirror(it, seconds) }
    }

    private fun onFlash(userId: String, cars: List<CarBehind>, onFlashedAt: () -> Unit) {
        flashedAt[userId] = race.now
        val flasher = cars.find { it.driver?.userId == userId } ?: return
        if (flasher.gap > FLASHED_AT_METERS || abs(flasher.sideways) > FLASHED_AT_SIDEWAYS) return
        val isNew = glow.flash(userId, race.now)
        if (isNew) onFlashedAt()
    }

    private fun mirror(car: CarBehind, seconds: Float) = MirroredCar(
        width = car.vehicle?.kind?.width ?: CAR_WIDTH,
        height = car.vehicle?.kind?.height ?: CAR_HEIGHT,
        gap = car.gap,
        sideways = car.sideways,
        color = car.driver?.let { race.lookOf(it).color },
        flare = car.driver?.let { flareOf(it, seconds) } ?: 0f,
    )

    private fun flareOf(driver: Drive, seconds: Float): Float {
        val before = flares[driver.userId] ?: 0f
        val flare = if (isFlashing(race.now, flashedAt[driver.userId])) 1f else (before - seconds / FLARE_FADES_SECONDS).coerceAtLeast(0f)
        flares[driver.userId] = flare
        return flare
    }
}

private val VehicleKind.height: Double
    get() = when (this) {
        VehicleKind.TRUCK, VehicleKind.COACH -> 3.4
        VehicleKind.VAN, VehicleKind.CAR_WITH_TRAILER -> 2.3
        VehicleKind.SMALL_CAR, VehicleKind.WRECK -> CAR_HEIGHT
    }

/** The phone vibrates shortly when somebody flashes at the own car. */
@Composable
internal fun rememberRearView(race: RacerRace, followedId: String?, ownUserId: String): RearView {
    val rearView = remember(race, followedId) { RearView(race, followedId) }
    val vibrator = rememberVibrator()
    val isOwn by rememberUpdatedState(followedId == ownUserId)
    LaunchedEffect(rearView, vibrator) {
        val vibrate = { if (isOwn) vibrator.play(Vibration.CONFIRM) }
        var last = withFrameNanos { it }
        while (true) withFrameNanos { nanos ->
            rearView.advance(seconds = (nanos - last) / 1e9f, onFlashedAt = vibrate)
            last = nanos
        }
    }
    return rearView
}
