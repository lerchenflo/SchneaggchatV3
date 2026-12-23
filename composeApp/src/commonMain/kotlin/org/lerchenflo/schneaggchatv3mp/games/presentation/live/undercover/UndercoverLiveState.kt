package org.lerchenflo.schneaggchatv3mp.games.presentation.live.undercover

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverLivePhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverLivePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverMatch

@Stable
data class UndercoverLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the words are dealt. */
    val match: UndercoverMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** The clue or guess being written; it stays after a refusal, so it can be changed. */
    val typed: String = "",
    /** Whom the user wants to vote out, not sent yet. */
    val chosenUserId: String? = null,
) {
    /** Null for who only watches. */
    val ownPlayer: UndercoverLivePlayer? get() = match?.player(ownUserId)

    /** True in the clues, and for a voted out Mr. White who may guess. */
    val isOwnTurn: Boolean get() = match?.currentPlayerId == ownUserId

    val canVote: Boolean
        get() = match?.phase == UndercoverLivePhase.VOTING && ownPlayer?.isAlive == true && ownUserId !in match.votedUserIds

    /** A new step ends what was written or chosen for the one before. */
    fun withMatch(newMatch: UndercoverMatch?): UndercoverLiveState {
        if (newMatch?.step == match?.step) return copy(match = newMatch)
        return copy(match = newMatch, typed = "", chosenUserId = null)
    }
}

sealed interface UndercoverLiveAction {
    data class OnTextChange(val text: String) : UndercoverLiveAction

    /** Sends the clue, or Mr. White's guess. */
    data object OnSendClick : UndercoverLiveAction
    data class OnPlayerClick(val userId: String) : UndercoverLiveAction
    data object OnVoteClick : UndercoverLiveAction
    data object OnPlayAgainClick : UndercoverLiveAction
    data object OnBackToLobbyClick : UndercoverLiveAction
}
