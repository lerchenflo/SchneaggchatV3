package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Follower
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ParticlesView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import kotlin.math.exp

private const val BRAKE_MILLIS = 450f
private const val CAMERA_SECONDS = 0.4f
private const val CONFETTI_PER_BURST = 8
private const val CONFETTI_PAUSE = 0.1f
private const val CONFETTI_HEIGHT = 2.6f
private const val CONFETTI_ASIDE = 2.8f

/** The end of a race: everybody rolls to a stop, the podium comes up, the camera flies around it and confetti rains. */
internal class Finale(stage: RunnerStage, end: RunnerEnd, private val endedAt: Long) {
    val podium = Podium(stage, end.standings)
    val winnerId: String? = end.standings.firstOrNull()?.userId
    private val confetti = WorldColors.confetti.map { ParticlesView(stage, stage.mesh(confettiShape(it)), Confetti) }
    private val front = Follower(CAMERA_SECONDS)
    private var seconds = 0f
    private var sinceBurst = 0f
    private var burstCount = 0

    /** From 0 behind the winner to 1 in front of the podium. */
    val frontShare: Float get() = front.value

    /** The time of the race to show: it runs out within a moment. */
    fun slowedDown(passedSeconds: Float): Long {
        seconds += passedSeconds
        return endedAt + (BRAKE_MILLIS * (1f - exp(-seconds * 1000 / BRAKE_MILLIS))).toLong()
    }

    fun show(z: Float, passedSeconds: Float) {
        front.follow(1f, passedSeconds)
        podium.show(z, passedSeconds)
        if (podium.share == 1f) throwConfetti(z, passedSeconds)
        confetti.forEach { it.show(passedSeconds) }
    }

    private fun throwConfetti(z: Float, passedSeconds: Float) {
        sinceBurst += passedSeconds
        if (sinceBurst < CONFETTI_PAUSE) return
        sinceBurst = 0f
        burstCount++
        val side = if (burstCount % 2 == 0) CONFETTI_ASIDE else -CONFETTI_ASIDE
        confetti[burstCount / 2 % confetti.size].burst(CONFETTI_PER_BURST, side, CONFETTI_HEIGHT, z, forwardSpeed = 0f)
    }
}
