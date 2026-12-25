package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageCamera
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.mix

internal const val COIN_FLIGHT_SECONDS = 0.38f
private const val MOST_AT_ONCE = 16
private const val TURNS = 9f

/** Where the number of coins is on the screen, and how far in front of the camera they get there. */
private const val COUNTER_ACROSS = -0.82f
private const val COUNTER_UPWARDS = 0.72f
private const val COUNTER_DISTANCE = 3f
private const val SIZE_AT_COUNTER = 0.2f

/** Coins on their way from the road to their number. */
internal class CoinFlight(stage: RunnerStage, coinMesh: StageMesh) {
    private class Flight(var from: Point3 = Point3.Zero, var age: Float = COIN_FLIGHT_SECONDS)

    private val crowd = stage.addCrowd(coinMesh, MOST_AT_ONCE, castsShadow = false)
    private val flights = List(MOST_AT_ONCE) { Flight() }
    private var next = 0

    fun start(from: Point3) {
        val flight = flights[next]
        next = (next + 1) % MOST_AT_ONCE
        flight.from = from
        flight.age = 0f
    }

    fun show(seconds: Float, camera: StageCamera) {
        crowd.thing.isShown = flights.any { it.age < COIN_FLIGHT_SECONDS }
        if (!crowd.thing.isShown) return
        val counter = camera.pointAt(COUNTER_ACROSS, COUNTER_UPWARDS, COUNTER_DISTANCE)
        flights.forEachIndexed { index, flight ->
            flight.age += seconds
            val share = flight.age / COIN_FLIGHT_SECONDS
            if (share >= 1f) return@forEachIndexed crowd.hide(index)
            // Slow at first, then it is pulled in
            val way = share * share
            crowd.place(
                index,
                mix(flight.from.x, counter.x, way), mix(flight.from.y, counter.y, way), mix(flight.from.z, counter.z, way),
                turn = flight.age * TURNS,
                scale = mix(1f, SIZE_AT_COUNTER, way),
            )
        }
        crowd.commit()
    }
}
