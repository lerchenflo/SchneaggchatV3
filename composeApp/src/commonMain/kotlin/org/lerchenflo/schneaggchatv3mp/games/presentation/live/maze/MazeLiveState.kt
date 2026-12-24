package org.lerchenflo.schneaggchatv3mp.games.presentation.live.maze

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeActor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazePosition
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OTHERS_LATE_MILLIS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OwnWalk

@Stable
data class MazeLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the first round is announced. */
    val match: MazeMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** Null for who only watches. */
    val ownWalk: OwnWalk<MazeDirection>? = null,
) {
    /** Null for who only watches. */
    val ownActor: MazeActor? get() = match?.actors?.find { it.userId == ownUserId }

    val runners: List<MazeActor> get() = match?.actors.orEmpty().filter { it.isRunner }

    /** The time to show [actor] at: the own one is never late. */
    fun shownTime(actor: MazeActor, now: Long): Long = if (actor.userId == ownUserId) now else now - OTHERS_LATE_MILLIS

    /** Null: not in the maze. */
    fun positionOf(actor: MazeActor, now: Long): MazePosition? {
        val shownTime = shownTime(actor, now)
        if (match?.isShown(actor, shownTime) != true) return null
        return ownPosition(now).takeIf { actor.userId == ownUserId } ?: match.positionOf(actor, shownTime)
    }

    private fun ownPosition(now: Long): MazePosition? {
        val walk = ownWalk ?: return null
        val walking = ownActor?.let { match?.walkingOf(it, now) } ?: return walk.place
        return walk.at(now, walking)
    }
}

sealed interface MazeLiveAction {
    data class OnSteer(val direction: MazeDirection) : MazeLiveAction
    data object OnPlayAgainClick : MazeLiveAction
    data object OnBackToLobbyClick : MazeLiveAction
}
