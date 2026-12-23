package org.lerchenflo.schneaggchatv3mp.games.presentation.live.maze

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeActor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeMatch

@Stable
data class MazeLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the first round is announced. */
    val match: MazeMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
) {
    /** Null for who only watches. */
    val ownActor: MazeActor? get() = match?.actors?.find { it.userId == ownUserId }

    val runners: List<MazeActor> get() = match?.actors.orEmpty().filter { it.isRunner }
}

sealed interface MazeLiveAction {
    data class OnSteer(val direction: MazeDirection) : MazeLiveAction
    data object OnPlayAgainClick : MazeLiveAction
    data object OnBackToLobbyClick : MazeLiveAction
}
