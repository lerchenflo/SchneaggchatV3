package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerEnd
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ConfettiRain
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Follower
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import kotlin.math.exp

private const val BRAKE_MILLIS = 450f
private const val CAMERA_SECONDS = 0.4f
private const val CONFETTI_HEIGHT = 2.6f
private const val CONFETTI_ASIDE = 2.8f

/** The end of a race: everybody rolls to a stop, the podium comes up, the camera flies around it and confetti rains. */
internal class Finale(stage: RunnerStage, end: RunnerEnd, private val endedAt: Long) {
    val podium = Podium(stage, end.standings)
    val winnerId: String? = end.standings.firstOrNull()?.userId
    private val confetti = ConfettiRain(stage, CONFETTI_HEIGHT, CONFETTI_ASIDE)
    private val front = Follower(CAMERA_SECONDS)
    private var seconds = 0f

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
        if (podium.share == 1f) confetti.throwOver(x = 0f, z, passedSeconds)
        confetti.show(passedSeconds)
    }
}
