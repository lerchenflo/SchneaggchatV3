package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageCamera
import kotlin.random.Random

private const val LINES = 26

/** Of the way from the first to the top speed: below that no wind is seen. */
private const val BEGINS_AT = 0.08f
private const val ALL_AT = 0.7f
private const val METERS_PER_SECOND = 75f
private const val FARTHEST = 70f

/** From the camera. Nobody wants a line over the snail, so they fly past at the sides. */
private const val NEAREST_ASIDE = 2.6f
private const val FARTHEST_ASIDE = 8f
private const val LOWEST = -2.6f
private const val HIGHEST = 4f

/** Lines of wind at the edges of the picture, the faster the more. */
internal class WindView(stage: RunnerStage) {
    private class Line {
        var ahead = 0f
        var aside = 0f
        var above = 0f
    }

    private val random = Random(0)
    private val crowd = stage.addCrowd(stage.mesh(windShape()), LINES, castsShadow = false)
    private val lines = List(LINES) { Line().also { putElsewhere(it, ahead = between(0f, FARTHEST)) } }

    /** [speedShare]: from 0 at the start to 1 at the top speed. */
    fun show(speedShare: Float, seconds: Float, camera: StageCamera) {
        val shown = (shareBetween(speedShare, BEGINS_AT, ALL_AT) * LINES).toInt()
        crowd.thing.isShown = shown > 0
        if (shown == 0) return
        lines.forEachIndexed { index, line ->
            line.ahead -= METERS_PER_SECOND * seconds
            if (line.ahead < 0f) putElsewhere(line, ahead = line.ahead + FARTHEST)
            if (index < shown) {
                crowd.place(index, camera.eye.x + line.aside, camera.eye.y + line.above, camera.eye.z - line.ahead)
            } else {
                crowd.hide(index)
            }
        }
        crowd.commit()
    }

    private fun putElsewhere(line: Line, ahead: Float) {
        line.ahead = ahead
        line.aside = between(NEAREST_ASIDE, FARTHEST_ASIDE) * if (random.nextBoolean()) 1 else -1
        line.above = between(LOWEST, HIGHEST)
    }

    private fun between(from: Float, to: Float) = from + random.nextFloat() * (to - from)
}
