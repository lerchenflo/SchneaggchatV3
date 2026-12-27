package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlinkerSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Drive
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.KMH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world.color
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/** Often enough for the eye. With every picture would compose the controls sixty times a second. */
private val READ_INTERVAL = 100.milliseconds

/** Without a finish the line shows the way between the last and the first car, at least this many meters. */
private const val SHORTEST_ROUTE = 300.0

/** In meters: early enough to brake. */
private const val SHARP_BEND_TOLD_BEFORE = 320.0

/** What the numbers and buttons over the picture show of the car the camera follows. */
@Immutable
internal data class RacerNumbers(
    val kmh: Int = 0,
    /** Without the boost. */
    val topKmh: Int = 0,
    /** What is left of the car, from 0 to 1. */
    val health: Float = 1f,
    val rank: Int = 1,
    val drivers: Int = 1,
    /** To the finish, without one those that are done. */
    val metres: Int = 0,
    /** From 0 to 1. */
    val boostFill: Float = 0f,
    val isBoosting: Boolean = false,
    /** Switched on by hand. */
    val blinker: BlinkerSide = BlinkerSide.OFF,
    val isJamAhead: Boolean = false,
    val sharpBend: SharpBendAhead? = null,
    val route: List<RouteDot> = emptyList(),
)

/** [metres]: until there, in steps of ten. */
@Immutable
internal data class SharpBendAhead(val isRight: Boolean, val metres: Int)

/** Somebody on the way. [share]: from 0 at its begin to 1. */
@Immutable
internal data class RouteDot(val userId: String, val share: Float, val color: Color, val isOut: Boolean)

@Composable
internal fun rememberRacerNumbers(race: RacerRace, followedId: String?): State<RacerNumbers> =
    produceState(initialValue = race.numbersOf(followedId), race, followedId) {
        while (true) {
            value = race.numbersOf(followedId)
            delay(READ_INTERVAL)
        }
    }

private fun RacerRace.numbersOf(userId: String?): RacerNumbers {
    val drive = userId?.let(::find) ?: return RacerNumbers()
    val ranked = ranked()
    val own = own?.takeIf { it === drive }
    val place = drive.state.place
    return RacerNumbers(
        kmh = if (drive.outAt == null) (drive.state.speed / KMH).roundToInt() else 0,
        topKmh = (drive.values.topSpeed / KMH).roundToInt(),
        health = drive.healthShare,
        rank = ranked.indexOf(drive) + 1,
        drivers = ranked.size,
        metres = (finish?.let { it - place } ?: place).toInt().coerceAtLeast(0),
        boostFill = own?.boostFill?.toFloat() ?: 0f,
        isBoosting = drive.isBoosting(now),
        blinker = drive.blinker,
        isJamAhead = isJamAheadOf(drive),
        sharpBend = if (drive.isDriving && drive.state.isOnRoad(rules.lanes)) sharpBendAfter(place) else null,
        route = routeOf(ranked),
    )
}

private fun RacerRace.sharpBendAfter(place: Double): SharpBendAhead? = road.nextTightBend(place, SHARP_BEND_TOLD_BEFORE)?.takeIf { it.isSharp }
    ?.let { SharpBendAhead(isRight = it.side > 0, metres = ((it.from - place) / 10).toInt() * 10) }

private fun RacerRace.routeOf(ranked: List<Drive>): List<RouteDot> {
    val places = ranked.map { it.state.place }
    val end = finish ?: places.max()
    val begin = if (mode == RacerMode.FINISH) 0.0 else minOf(places.min(), end - SHORTEST_ROUTE)
    // The first ones are drawn over the others
    return ranked.asReversed().map { drive ->
        RouteDot(
            userId = drive.userId,
            share = ((drive.state.place - begin) / (end - begin)).toFloat().coerceIn(0f, 1f),
            color = lookOf(drive).color,
            isOut = drive.outAt != null,
        )
    }
}
