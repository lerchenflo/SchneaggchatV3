package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

private val Confetti = ParticleLook(life = 2.8f, gravity = 1.1f, spin = 6f, aside = 0.7f, slowestUp = -1.1f, fastestUp = 0.3f, sizeAt = { minOf(1f, 12f * it, 6f * (1f - it)) })
private val ConfettiColors = listOf(Color(0xFFFF4D5E), Color(0xFF2FA8FF), Color(0xFF38C95C), Color(0xFFFFD740))

/** So many are in the air at once as the crowds of all colors hold. */
private const val PAUSE = 1f / 64

private const val RAINS_WITHIN = 6f
private const val LOWEST = 0.8f
private const val HIGHEST = 5f

/** For the winner: colorful paper falls all around them and stays with them when they move on. */
internal class ConfettiRain(stage: RunnerStage) {
    private val colors = ConfettiColors.map { ParticlesView(stage, stage.mesh(confettiShape(it)), Confetti) }
    private val random = Random(0)
    private var sinceLast = 0f
    private var count = 0
    private var winnerZ: Float? = null

    /** [eye]: the camera, no paper covers its picture. */
    fun rainOver(x: Float, z: Float, seconds: Float, eye: Point3) {
        val moved = z - (winnerZ ?: z)
        winnerZ = z
        colors.forEach { it.show(seconds, carriedAlong = moved, clearAround = eye) }
        sinceLast += seconds
        while (sinceLast >= PAUSE) {
            sinceLast -= PAUSE
            drop(x, z)
        }
    }

    private fun drop(x: Float, z: Float) = colors[count++ % colors.size].burst(
        count = 1,
        x = x + random.between(-RAINS_WITHIN, RAINS_WITHIN),
        y = random.between(LOWEST, HIGHEST),
        z = z + random.between(-RAINS_WITHIN, RAINS_WITHIN),
        forwardSpeed = 0f,
    )
}

private fun Random.between(from: Float, to: Float) = from + nextFloat() * (to - from)

private fun confettiShape(color: Color): MeshShape = meshShape {
    box(Point3.Zero, 0.13f, 0.085f, 0.015f, color, glow = 0.35f)
}
