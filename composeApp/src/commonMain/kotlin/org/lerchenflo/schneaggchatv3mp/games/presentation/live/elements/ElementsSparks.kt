package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val MOST_SPARKS = 260
private const val GRAVITY = 14f

/** Embers, drops and glitter. The places for all of them are made once, a new one takes that of the oldest. In fields and seconds. */
internal class ElementsSparks {
    private val x = FloatArray(MOST_SPARKS)
    private val y = FloatArray(MOST_SPARKS)
    private val speedX = FloatArray(MOST_SPARKS)
    private val speedY = FloatArray(MOST_SPARKS)
    private val weight = FloatArray(MOST_SPARKS)
    private val sizes = FloatArray(MOST_SPARKS)
    private val life = FloatArray(MOST_SPARKS)
    private val left = FloatArray(MOST_SPARKS)
    private val colors = LongArray(MOST_SPARKS)
    private var next = 0

    /** To all sides at once. */
    fun burst(x: Float, y: Float, main: Color, light: Color, count: Int, speed: Float) = repeat(count) { index ->
        val angle = Random.nextFloat() * 2 * PI.toFloat()
        val way = speed * (0.35f + 0.65f * Random.nextFloat())
        add(x, y, cos(angle) * way, sin(angle) * way - speed * 0.4f, weight = 1f, size = 0.07f + 0.11f * Random.nextFloat(), life = 0.5f + 0.5f * Random.nextFloat(), if (index % 3 == 0) light else main)
    }

    /** What a figure leaves behind. [weight] below 0 rises. */
    fun trail(x: Float, y: Float, color: Color, weight: Float) =
        add(x + (Random.nextFloat() - 0.5f) * 0.5f, y, (Random.nextFloat() - 0.5f) * 0.8f, 0f, weight, size = 0.05f + 0.07f * Random.nextFloat(), life = 0.35f + 0.35f * Random.nextFloat(), color)

    private fun add(x: Float, y: Float, speedX: Float, speedY: Float, weight: Float, size: Float, life: Float, color: Color) {
        this.x[next] = x
        this.y[next] = y
        this.speedX[next] = speedX
        this.speedY[next] = speedY
        this.weight[next] = weight
        sizes[next] = size
        this.life[next] = life
        left[next] = life
        colors[next] = color.value.toLong()
        next = (next + 1) % MOST_SPARKS
    }

    fun advance(seconds: Float) {
        for (index in 0 until MOST_SPARKS) {
            if (left[index] <= 0f) continue
            left[index] -= seconds
            speedY[index] += GRAVITY * weight[index] * seconds
            x[index] += speedX[index] * seconds
            y[index] += speedY[index] * seconds
        }
    }

    fun draw(scope: DrawScope) = with(scope) {
        for (index in 0 until MOST_SPARKS) {
            if (left[index] <= 0f) continue
            val share = left[index] / life[index]
            drawCircle(Color(colors[index].toULong()), radius = sizes[index] * (0.4f + 0.6f * share), center = Offset(x[index], y[index]), alpha = share)
        }
    }
}
