package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerChaser
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LitThings
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape

private val Alarm = Color(0xFFD8232A)
private val Light = Color(0xFFF1F1EE)
private const val STRIPE = 1.1f
private const val LINE_DEEP = 1.6f
private const val LINE_HEIGHT = 0.03f
private const val POST_HEIGHT = 5f
private const val BANNER_HEIGHT = 0.9f

/** In meters from the followed car. */
private const val SHOWN_WITHIN = 330.0

/** The line of [RacerChaser] on the road: red and white like a barrier, between two posts with a banner over it. */
internal class ChaserLine(stage: RunnerStage, private val chaser: RacerChaser, lanes: Int) {
    private val thing = stage.add(stage.mesh(chaserShape(lanes)), stage.createLacquer(LightColor(1f, 1f, 1f)), litAs = LitThings.ROAD)

    /**
     * Moves the line to where it is so many [millis] after the start, if it can be seen from [place].
     * Keywords: line, chase, show, move, place, millis
     */
    fun show(place: Double, millis: Long) {
        val at = chaser.placeAt(millis)
        thing.isShown = millis > 0 && at in place - SHOWN_WITHIN..place + SHOWN_WITHIN
        thing.moveTo(0f, 0f, toWorldZ(at))
    }
}

/**
 * Its shape across a road with so many [lanes] for each direction, the front edge is at 0.
 * Keywords: line, mesh, shape, barrier, banner, red, white
 */
private fun chaserShape(lanes: Int): MeshShape = meshShape {
    val half = pavedHalf(lanes)
    val stripes = (half * 2 / STRIPE).toInt()
    val width = half * 2 / stripes
    for (number in 0 until stripes) {
        val color = if (number % 2 == 0) Alarm else Light
        val x = -half + (number + 0.5f) * width
        box(Point3(x, 0f, LINE_DEEP / 2), width, LINE_HEIGHT, LINE_DEEP, color)
        box(Point3(x, POST_HEIGHT - BANNER_HEIGHT, 0f), width, BANNER_HEIGHT, 0.12f, color)
    }
    for (side in listOf(-1f, 1f)) box(Point3(side * half, 0f, 0f), 0.25f, POST_HEIGHT, 0.25f, Alarm)
}
