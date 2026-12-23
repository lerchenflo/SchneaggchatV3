package org.lerchenflo.schneaggchatv3mp.games.presentation.live.swipe

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeMatch

/** What the user has swiped in [round] so far. */
data class OwnSwipes(val round: Int, val directions: List<MazeDirection>)

@Stable
data class SwipeState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the first round is announced. */
    val match: SwipeMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    val swipes: OwnSwipes? = null,
) {
    val isPlayer: Boolean get() = match != null && ownUserId in match.playerIds

    val isAlive: Boolean get() = match != null && ownUserId in match.aliveIds

    val ownSwipes: List<MazeDirection> get() = swipes?.takeIf { it.round == match?.round?.number }?.directions.orEmpty()

    val hasAnswered: Boolean
        get() = match?.round != null && (ownUserId in match.answeredIds || ownSwipes.size >= match.round.swipesNeeded)

    val canSwipe: Boolean get() = isAlive && !hasAnswered && match?.roundEnd == null && match?.end == null
}

sealed interface SwipeAction {
    /** The arrow of [round] is on the screen now, the reaction time runs from here. */
    data class OnArrowShown(val round: Int) : SwipeAction
    data class OnSwipe(val direction: MazeDirection) : SwipeAction
    data object OnPlayAgainClick : SwipeAction
    data object OnBackToLobbyClick : SwipeAction
}
