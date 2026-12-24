package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tower

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerBar
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerDrop
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerMatch

/** Longer than a tap usually takes from one device to the other, much shorter than the pause between two bars. */
private const val OTHERS_DELAY_MILLIS = 400L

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

    val isOwnTurn: Boolean get() = match?.bar?.userId == ownUserId

    /** The bar the own player can let go now. */
    val ownBar: TowerBar? get() = match?.bar?.takeIf { it.userId == ownUserId && it.turn != sentDrop?.turn }

    /**
     * How much later the bar is shown than it is. The others' taps take a moment to arrive: this way they
     * are here before the bar has passed the place, and it needn't jump back. The own bar is never late.
     */
    val barDelayMillis: Long get() = if (isOwnTurn) 0 else OTHERS_DELAY_MILLIS

    fun fallsOf(userId: String): Int = match?.standings?.find { it.userId == userId }?.falls ?: 0
}

sealed interface TowerLiveAction {
    data class OnDrop(val drop: TowerDrop) : TowerLiveAction
    data object OnPlayAgainClick : TowerLiveAction
    data object OnBackToLobbyClick : TowerLiveAction
}
