package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Vehicle

/** From here on parts fly off, and the car goes all the way around. */
internal const val HARD_FROM = 0.55f
internal const val MIDDLE_FROM = 0.25f

/**
 * One car touches something.
 *
 * @param strength from 0 for a touch to 1 for the hardest hit.
 * @param turns which way both of them turn: 1 all to the left, -1 all to the right, 0 when they hit in the middle.
 */
internal class Crash(val kind: HitKind, val strength: Float, val turns: Float) {
    val isAlongSide: Boolean get() = kind == HitKind.SCRAPE || kind == HitKind.RAIL
    val isHard: Boolean get() = !isAlongSide && strength >= HARD_FROM
}

/** [before]: the car a picture ago. [vehicle] is null at the rail. */
internal fun crashOf(hit: RacerHappening.Hit, before: CarState, vehicle: Vehicle?, now: Long): Crash {
    val aside = if (vehicle == null) -before.x else before.x - vehicle.xAt(now)
    return Crash(hit.kind, hit.strength.toFloat(), turns = (aside / CAR_WIDTH).coerceIn(-1.0, 1.0).toFloat())
}
