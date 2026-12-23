package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blockfall

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallBattle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallFighter
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OwnBlockfallField
import org.lerchenflo.schneaggchatv3mp.games.domain.tetris.TetrisMove

@Stable
data class BlockfallLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the first pieces are there. */
    val match: BlockfallBattle? = null,
    /** Ahead of the server's version in [match]; null for who only watches. */
    val ownField: OwnBlockfallField? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
) {
    /** Null for who only watches. */
    val ownFighter: BlockfallFighter? get() = match?.fighters?.find { it.userId == ownUserId }

    val isPlaying: Boolean get() = ownField != null && ownFighter?.isOut == false

    /** Who is still in comes first. */
    val opponents: List<BlockfallFighter>
        get() = match?.fighters.orEmpty().filter { it.userId != ownUserId }.sortedBy { it.isOut }
}

sealed interface BlockfallLiveAction {
    data class OnMove(val move: TetrisMove) : BlockfallLiveAction
    data object OnPlayAgainClick : BlockfallLiveAction
    data object OnBackToLobbyClick : BlockfallLiveAction
}
