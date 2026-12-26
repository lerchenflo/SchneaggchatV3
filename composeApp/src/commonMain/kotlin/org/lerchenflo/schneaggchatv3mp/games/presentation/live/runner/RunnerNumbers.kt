package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import org.lerchenflo.schneaggchatv3mp.games.domain.live.PushSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.Run
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import kotlin.time.Duration.Companion.milliseconds

/** Often enough for the eye. With every picture would compose the controls sixty times a second. */
private val READ_INTERVAL = 100.milliseconds

/** What the numbers and buttons over the picture show of the runner the camera follows. */
@Immutable
internal data class RunnerNumbers(
    val metres: Int = 0,
    val lives: Int = 0,
    val points: Int = 0,
    /** Of the [points] those that are not metres. */
    val earned: Int = 0,
    val coins: Int = 0,
    /** Where a push would throw somebody, null: nobody is near. */
    val pushSide: PushSide? = null,
    /** The server's time. */
    val pushReadyAt: Long = 0,
    val held: RunnerItem? = null,
    val effects: List<RunnerEffect> = emptyList(),
)

/** [endsAt] is the server's time. */
@Immutable
internal data class RunnerEffect(val item: RunnerItem, val endsAt: Long)

@Composable
internal fun rememberRunnerNumbers(race: RunnerRace, followedId: String?): State<RunnerNumbers> =
    produceState(initialValue = race.numbersOf(followedId), race, followedId) {
        while (true) {
            value = race.numbersOf(followedId)
            delay(READ_INTERVAL)
        }
    }

private fun RunnerRace.numbersOf(userId: String?): RunnerNumbers {
    val run = userId?.let(::find) ?: return RunnerNumbers()
    val ownRun = own?.takeIf { it === run }
    return RunnerNumbers(
        metres = metresOf(run),
        lives = run.status.lives,
        points = pointsOf(run),
        earned = run.status.points,
        coins = ownRun?.coins ?: run.status.coins,
        pushSide = ownRun?.let { pushTarget?.side },
        pushReadyAt = startsAt + (ownRun?.pushReadyAt ?: 0),
        held = run.status.held,
        effects = effectsOf(run),
    )
}

private fun RunnerRace.effectsOf(run: Run): List<RunnerEffect> = buildList {
    if (run.isShielded(now)) add(RunnerEffect(RunnerItem.SHIELD, run.status.shieldUntil))
    if (run.hasMagnet(now)) add(RunnerEffect(RunnerItem.MAGNET, run.status.magnetUntil))
    if (run.jumpsHigh(now)) add(RunnerEffect(RunnerItem.HIGH_JUMP, run.status.highJumpUntil))
    if (run.body.isFlying()) add(RunnerEffect(RunnerItem.PROPELLER, run.status.flyUntil))
    if (run.hasDoublePoints(now)) add(RunnerEffect(RunnerItem.DOUBLE_POINTS, run.status.doubleUntil))
}
