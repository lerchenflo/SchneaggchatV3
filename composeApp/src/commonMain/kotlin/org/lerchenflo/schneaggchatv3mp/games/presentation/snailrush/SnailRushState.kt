package org.lerchenflo.schneaggchatv3mp.games.presentation.snailrush

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.RunnerLiveAction

/** What [SnailRushScreen] shows. The run itself moves inside of [race]. */
@Stable
data class SnailRushState(
    val ownUserId: String = "",
    /** Only the player, for the picture on the shell. */
    val users: Map<String, UserIdentity> = emptyMap(),
    /** Null until the first run is started. */
    val race: RunnerRace? = null,
    /** The newest one of [race]. */
    val match: RunnerMatch? = null,
    val isPaused: Boolean = false,
    /** After a pause: when the run goes on, in the time since the screen was opened. */
    val goesOnAt: Long? = null,
    /** Set a moment after the crash. */
    val result: SnailRushResult? = null,
) {
    /** Between the start and the crash, also in a pause. */
    val isRunning: Boolean get() = match?.statusOf(ownUserId)?.outAt == null && race != null
}

/** [timeMillis] without the countdown and the pauses. */
@Immutable
data class SnailRushResult(val score: Long, val timeMillis: Long)

sealed interface SnailRushAction {
    /** Also for another run. */
    data object OnStart : SnailRushAction

    /** The 3D picture is there, nobody has to run before they see something. */
    data object OnSceneShown : SnailRushAction
    data object OnPause : SnailRushAction
    data object OnResume : SnailRushAction
    data class OnSteer(val move: RunnerLiveAction) : SnailRushAction
}
