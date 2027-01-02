package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlin.test.Test
import kotlin.test.assertEquals

private const val MAP_SIZE = 10

class OwnSnailPredictionTest {
    private val map = IoMap(MAP_SIZE, radius = 5.0, tiles = List(MAP_SIZE * MAP_SIZE) { IoTile.GRASS }, regionIds = emptyList(), regions = emptyList())
    private val tuning = IoTuning(tickMillis = 66, speed = 5.0, turnRate = 6.28, boostFactor = 1.6, hillFactor = 1.0, respawnMillis = 3_000)

    @Test
    fun aFrameTimeThatGoesBackDoesNotMoveTheSnail() {
        val prediction = OwnSnailPrediction(map, tuning)
        prediction.correct(IoSnail(slot = 0, x = 5.0, y = 5.0, angle = 0.0, isProtected = false, isBoosted = false))
        prediction.advance(targetAngle = 1.0, frameMillis = -0.000001)
        assertEquals(IoPose(5.0, 5.0, 0.0), prediction.pose)
    }
}
