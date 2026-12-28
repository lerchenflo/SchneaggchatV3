package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.ButtonSide
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace

@Stable
data class RunnerLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    val isReconnecting: Boolean = false,
    /** Null until the start is announced. */
    val match: RunnerMatch? = null,
    /** The running match with everything that moves, null without one. */
    val race: RunnerRace? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** Whom somebody without an own runner looks at, until that one is out; null: the best one. */
    val chosenWatchedId: String? = null,
    val buttonSide: ButtonSide = ButtonSide.LEFT,
    /** Only for who has the developer settings on. */
    val showsFrameRate: Boolean = false,
) {
    /** Null for who only watches. */
    val own: RunnerStatus? get() = match?.statusOf(ownUserId)

    val isWatching: Boolean get() = own?.outAt != null || own == null

    /** Best first, whoever is out at the end. Their points are those that decide, as far as they have come by now. */
    val standings: List<RunnerStatus>
        get() {
            val bestFirst = when (match?.mode) {
                RunnerMode.POINTS -> compareByDescending<RunnerStatus> { it.points }
                else -> compareByDescending<RunnerStatus> { it.outAt ?: Long.MAX_VALUE }.thenByDescending { it.lives }.thenByDescending { it.points }
            }
            val runners = match?.runners.orEmpty().map { runner -> race?.find(runner.userId)?.let { runner.copy(points = race.pointsOf(it)) } ?: runner }
            return runners.sortedWith(bestFirst)
        }

    /** Fixed from the moment on in which the own runner is out: only who runs on can still be better. */
    val placeWhenOut: Int?
        get() {
            val ownOutAt = own?.outAt ?: return null
            return 1 + match?.runners.orEmpty().count { (it.outAt ?: Long.MAX_VALUE) > ownOutAt }
        }

    val watchedId: String?
        get() {
            val running = standings.filter { it.outAt == null }.map { it.userId }
            return chosenWatchedId?.takeIf { it in running } ?: running.firstOrNull()
        }

    /** Stays with whom one watches, otherwise the picture jumps each time somebody else gets the lead. */
    fun keepWatching(): RunnerLiveState = copy(chosenWatchedId = watchedId.takeIf { isWatching })

    val nextWatchedId: String?
        get() {
            val running = match?.runners.orEmpty().filter { it.outAt == null }.map { it.userId }
            return running.getOrNull(running.indexOf(watchedId) + 1) ?: running.firstOrNull()
        }
}

sealed interface RunnerLiveAction {
    /** [side]: -1 to the left, 1 to the right. */
    data class OnChangeLane(val side: Int) : RunnerLiveAction
    data object OnJump : RunnerLiveAction
    data object OnDuck : RunnerLiveAction
    data object OnPush : RunnerLiveAction

    /** Pushes too, but only when somebody can be hit. */
    data object OnRoadTap : RunnerLiveAction
    data object OnThrowSlime : RunnerLiveAction
    data object OnSwapSidesClick : RunnerLiveAction
    data object OnWatchNextClick : RunnerLiveAction
    data object OnPlayAgainClick : RunnerLiveAction
    data object OnBackToLobbyClick : RunnerLiveAction
}
