package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import kotlin.random.Random

/** Where lines of wind fly past somebody and how fast, in meters from there on. They keep a gap in the middle, so nothing important is behind them. */
internal class WindZone(
    val lines: Int,
    val metersPerSecond: Float,
    val farthestAhead: Float,
    val nearestAside: Float,
    val farthestAside: Float,
    val lowest: Float,
    val highest: Float,
)

/** Seen from the camera. */
internal val EdgeWind = WindZone(lines = 26, metersPerSecond = 75f, farthestAhead = 70f, nearestAside = 2.6f, farthestAside = 8f, lowest = -2.6f, highest = 4f)

/** Seen from behind a snail in its shell. */
internal val GroundWind = WindZone(lines = 12, metersPerSecond = 48f, farthestAhead = 17f, nearestAside = 0.8f, farthestAside = 2.4f, lowest = 0.12f, highest = 0.8f)

/** Lines of wind, they show how fast it goes. */
internal class WindView(stage: RunnerStage, private val zone: WindZone, line: MeshShape = windShape()) {
    private class Line {
        var ahead = 0f
        var aside = 0f
        var above = 0f
    }

    private val random = Random(0)
    private val crowd = stage.addCrowd(stage.mesh(line), zone.lines, castsShadow = false)
    private val lines = List(zone.lines) { Line().also { putElsewhere(it, ahead = between(0f, zone.farthestAhead)) } }

    /** [strength]: from 0 to 1, how many of the lines are seen. */
    fun show(strength: Float, seconds: Float, from: Point3) {
        val shown = (strength * zone.lines).toInt()
        crowd.thing.isShown = shown > 0
        if (shown == 0) return
        lines.forEachIndexed { index, line ->
            line.ahead -= zone.metersPerSecond * seconds
            if (line.ahead < 0f) putElsewhere(line, ahead = line.ahead + zone.farthestAhead)
            if (index < shown) {
                crowd.place(index, from.x + line.aside, from.y + line.above, from.z - line.ahead)
            } else {
                crowd.hide(index)
            }
        }
        crowd.commit()
    }

    private fun putElsewhere(line: Line, ahead: Float) {
        line.ahead = ahead
        line.aside = between(zone.nearestAside, zone.farthestAside) * if (random.nextBoolean()) 1 else -1
        line.above = between(zone.lowest, zone.highest)
    }

    private fun between(from: Float, to: Float) = from + random.nextFloat() * (to - from)
}
