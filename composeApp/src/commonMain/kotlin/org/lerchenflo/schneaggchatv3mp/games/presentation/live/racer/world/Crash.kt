package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CAR_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Obstacle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.REAR_HARDEST
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Vehicle
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles.CarDamage
import kotlin.math.abs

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

/** [before]: the car a picture ago. [vehicle] and [obstacle] are null at the rail. */
internal fun crashOf(hit: RacerHappening.Hit, before: CarState, vehicle: Vehicle?, obstacle: Obstacle?, now: Long): Crash {
    val other = vehicle?.xAt(now) ?: obstacle?.x
    val aside = if (other == null) -before.x else before.x - other
    return Crash(hit.kind, hit.strength.toFloat(), turns = (aside / CAR_WIDTH).coerceIn(-1.0, 1.0).toFloat())
}

/** As a crash from behind that is this much faster, in meters per second. */
private const val HEAD_ON_DENT = 40f
private const val LOG_DENT = 10f

/** How deep a side is dented, in meters. */
private const val SCRAPE_DENT = 0.05f
private const val RAIL_DENT = 0.03f

/** For each meter per second that a ram pushes aside. */
private const val RAM_DENT = 0.012f

/** A ram from behind passes on this much of the difference of the speeds, see ram in RacerHits.kt. */
private const val RAM_PASSED_ON = 0.7f

/** The harder the hit, the deeper. A HEAD_ON is always fast, but whoever survives it was only hit at an edge. */
internal fun CarDamage.take(crash: Crash) = when (crash.kind) {
    HitKind.HEAD_ON -> hitFront(HEAD_ON_DENT, aside = -crash.turns)
    HitKind.REAR, HitKind.TREE -> hitFront(crash.strength * REAR_HARDEST.toFloat(), aside = -crash.turns)
    HitKind.LOG -> hitFront(crash.strength * LOG_DENT, aside = -crash.turns)
    HitKind.SCRAPE -> hitSide(side = if (crash.turns < 0f) 1 else -1, SCRAPE_DENT)
    HitKind.RAIL -> hitSide(side = if (crash.turns < 0f) 1 else -1, RAIL_DENT)
}

/** [aside]: where the other car is, from -1 (left) to 1 (right). */
internal fun CarDamage.takeRam(ram: RacerHappening.Ram, aside: Float, isRammed: Boolean) {
    val faster = ram.forward.toFloat() / RAM_PASSED_ON
    when {
        faster <= 0f -> hitSide(side = if (aside < 0f) -1 else 1, abs(ram.sideways).toFloat() * RAM_DENT)
        isRammed -> hitRear(faster, aside)
        else -> hitFront(faster, aside)
    }
}
