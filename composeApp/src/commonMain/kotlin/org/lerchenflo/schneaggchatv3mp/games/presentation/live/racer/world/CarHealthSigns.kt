package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.LOW_HEALTH
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.PICTURE_RADIUS
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageThing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import kotlin.math.cos
import kotlin.math.sin

private const val BAR_WIDTH = 1.5f
private const val BAR_HEIGHT = 0.2f
private const val BAR_RIM = 0.05f
private const val BAR_DEPTH = 0.02f

/** Between the picture of the driver and the bar. */
private const val BAR_GAP = 0.1f

private val EmptyColor = Color(0xFF1C2024)
private val HealthyColor = Color(0xFF3CC95A)
private val LowColor = Color(0xFFE5352B)

/** Above the picture of a driver how much their car can still take. Only for damaged cars, the road stays calm. */
internal class CarHealthSigns(private val stage: RunnerStage) {
    private class Bar(val empty: StageThing, val healthy: StageThing, val low: StageThing)

    private val emptyMesh = barMesh(BAR_WIDTH + BAR_RIM * 2, BAR_HEIGHT + BAR_RIM * 2, EmptyColor)
    private val healthyMesh = barMesh(BAR_WIDTH, BAR_HEIGHT, HealthyColor)
    private val lowMesh = barMesh(BAR_WIDTH, BAR_HEIGHT, LowColor)
    private val bars = HashMap<String, Bar>()

    private fun barMesh(width: Float, height: Float, color: Color) = stage.mesh(meshShape { box(Point3.Zero, width, height, BAR_DEPTH, color, glow = 1f) })

    /** [size]: as in [signSize], [health]: from 0 to 1, [turn]: to whoever sees it. */
    fun show(userId: String, car: DriverFigure, size: Float, health: Float, turn: Float) {
        val bar = bars.getOrPut(userId) {
            Bar(stage.add(emptyMesh, castsShadow = false), stage.add(healthyMesh, castsShadow = false), stage.add(lowMesh, castsShadow = false))
        }
        val isLow = health < LOW_HEALTH
        bar.empty.isShown = size > 0f
        bar.healthy.isShown = size > 0f && !isLow
        bar.low.isShown = size > 0f && isLow
        val y = car.signsFrom + (PICTURE_RADIUS * 2 + BAR_GAP) * size
        bar.empty.moveTo(car.x, y, car.z, turn = turn, scaleX = size)
        val left = if (isLow) bar.low else bar.healthy
        // A bit in front, it empties to the left
        val aside = -BAR_WIDTH * size * (1 - health) / 2
        val before = BAR_DEPTH * size
        left.moveTo(car.x + cos(turn) * aside + sin(turn) * before, y + BAR_RIM * size, car.z - sin(turn) * aside + cos(turn) * before, turn = turn, scaleX = size * health, scaleY = size, scaleZ = size)
    }

    fun hide(userId: String) {
        val bar = bars[userId] ?: return
        listOf(bar.empty, bar.healthy, bar.low).forEach { it.isShown = false }
    }
}
