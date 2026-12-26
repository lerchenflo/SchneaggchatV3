package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsInput
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsPlay

@Stable
data class ElementsState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    val isReconnecting: Boolean = false,
    /** Null until the first level is announced. */
    val match: ElementsMatch? = null,
    /** The running start of a level with everything that moves. */
    val play: ElementsPlay? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
) {
    val isWatching: Boolean get() = play != null && play.own == null
    val wantsAgain: Boolean get() = ownUserId in match?.wantAgainIds.orEmpty()
    /** Without everybody a level may be impossible: then giving up only skips it. */
    val isTeamIncomplete: Boolean get() = match?.stoneIds.orEmpty().isNotEmpty()
    val wantsToGiveUp: Boolean get() = ownUserId in match?.giveUpIds.orEmpty()
}

sealed interface ElementsAction {
    data class OnSteer(val input: ElementsInput) : ElementsAction

    /** The whole team has to want it. */
    data class OnAgainClick(val isWanted: Boolean) : ElementsAction
    data class OnGiveUpClick(val isWanted: Boolean) : ElementsAction
    data object OnPlayAgainClick : ElementsAction
    data object OnBackToLobbyClick : ElementsAction
}
