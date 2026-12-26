package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import androidx.compose.ui.graphics.Color

private val Confetti = ParticleLook(life = 1.6f, gravity = 7f, spin = 7f, aside = 3.2f, slowestUp = 3f, fastestUp = 7.5f, sizeAt = { minOf(1f, 3f * (1f - it)) })
private val ConfettiColors = listOf(Color(0xFFFF4D5E), Color(0xFF2FA8FF), Color(0xFF38C95C), Color(0xFFFFD740))
private const val PER_BURST = 8
private const val PAUSE = 0.1f

/** For the winner: colorful paper that is thrown up on both sides, again and again. */
internal class ConfettiRain(stage: RunnerStage, private val height: Float, private val aside: Float) {
    private val colors = ConfettiColors.map { ParticlesView(stage, stage.mesh(confettiShape(it)), Confetti) }
    private var sinceBurst = 0f
    private var burstCount = 0

    fun throwOver(x: Float, z: Float, seconds: Float) {
        sinceBurst += seconds
        if (sinceBurst < PAUSE) return
        sinceBurst = 0f
        burstCount++
        val side = if (burstCount % 2 == 0) aside else -aside
        colors[burstCount / 2 % colors.size].burst(PER_BURST, x + side, height, z, forwardSpeed = 0f)
    }

    fun show(seconds: Float) = colors.forEach { it.show(seconds) }
}

private fun confettiShape(color: Color): MeshShape = meshShape {
    box(Point3.Zero, 0.24f, 0.15f, 0.03f, color, glow = 0.35f)
}
