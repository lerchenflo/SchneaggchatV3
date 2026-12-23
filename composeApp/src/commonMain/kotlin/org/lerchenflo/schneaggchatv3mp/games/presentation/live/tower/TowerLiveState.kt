package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tower

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerBar
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerDrop
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerMatch

@Stable
data class TowerLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the first tower starts. */
    val match: TowerMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** The last one sent; until the server answers, the bar already stands still. */
    val sentDrop: TowerDrop? = null,
) {
    val isPlayer: Boolean get() = ownUserId in match?.order.orEmpty()

    /** The bar the own player can let go now. */
    val ownBar: TowerBar? get() = match?.bar?.takeIf { it.userId == ownUserId && it.turn != sentDrop?.turn }

    fun fallsOf(userId: String): Int = match?.standings?.find { it.userId == userId }?.falls ?: 0
}

sealed interface TowerLiveAction {
    data object OnDrop : TowerLiveAction
    data object OnPlayAgainClick : TowerLiveAction
    data object OnBackToLobbyClick : TowerLiveAction
}
