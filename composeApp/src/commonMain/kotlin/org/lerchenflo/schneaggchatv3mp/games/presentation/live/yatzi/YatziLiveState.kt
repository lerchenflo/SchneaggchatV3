package org.lerchenflo.schneaggchatv3mp.games.presentation.live.yatzi

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziTable
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziCategory

@Stable
data class YatziLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the server sent the first table. */
    val match: YatziMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** The dice that stay with the next own roll. */
    val keptDice: Set<Int> = emptySet(),
    /** The turn a move was sent for; the answer has a higher one. */
    val sentTurn: Int? = null,
) {
    val table: YatziTable? get() = match?.table

    val isPlayer: Boolean get() = table?.seats.orEmpty().any { it.userId == ownUserId }

    val isOwnTurn: Boolean get() = table?.let { it.currentPlayerId == ownUserId && it.turn != sentTurn } == true
}

sealed interface YatziLiveAction {
    data class OnDieClick(val index: Int) : YatziLiveAction
    data object OnRollClick : YatziLiveAction
    data class OnCategoryClick(val category: YatziCategory) : YatziLiveAction
    data object OnPlayAgainClick : YatziLiveAction
    data object OnBackToLobbyClick : YatziLiveAction
}
