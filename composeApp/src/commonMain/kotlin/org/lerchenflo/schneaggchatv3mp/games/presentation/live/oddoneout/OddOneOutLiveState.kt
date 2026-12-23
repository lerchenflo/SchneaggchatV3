package org.lerchenflo.schneaggchatv3mp.games.presentation.live.oddoneout

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddOneOutRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddOneOutTap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddStanding

@Stable
data class OddOneOutLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the first round is announced. */
    val match: OddOneOutRace? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** The last tap sent; it counts for its round only. */
    val sentTap: OddOneOutTap? = null,
) {
    /** Null for who only watches. */
    val ownStanding: OddStanding? get() = match?.standings?.find { it.userId == ownUserId }

    val ownTapIndex: Int? get() = sentTap?.takeIf { it.round == match?.round?.number }?.index ?: match?.ownTapIndex

    /** The own tap when it was not the odd tile. */
    val wrongTapIndex: Int? get() = ownTapIndex?.takeIf { it != match?.round?.grid?.oddIndex }

    val canTap: Boolean get() = ownStanding != null && ownTapIndex == null && match?.result == null && match?.winnerIds == null
}

sealed interface OddOneOutLiveAction {
    /** The tiles of [round] are on the screen now, the reaction time runs from here. */
    data class OnGridShown(val round: Int) : OddOneOutLiveAction
    data class OnTileClick(val index: Int) : OddOneOutLiveAction
    data object OnPlayAgainClick : OddOneOutLiveAction
    data object OnBackToLobbyClick : OddOneOutLiveAction
}
