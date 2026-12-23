package org.lerchenflo.schneaggchatv3mp.games.presentation.live.whowroteit

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoText
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoWroteItMatch

const val WHO_TEXT_MAX_LENGTH = 200

@Stable
data class WhoWroteItState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the first round starts. */
    val match: WhoWroteItMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    val typed: String = "",
    /** The text the server has; null while the user still writes or changes it. */
    val sentText: String? = null,
    /** Text id to user. */
    val guesses: Map<String, String> = emptyMap(),
    val isDone: Boolean = false,
    /** The text whose author is being chosen. */
    val openTextId: String? = null,
    /** After the last round everybody reads the solution as long as they like. */
    val hasReadSolution: Boolean = false,
) {
    val isPlayer: Boolean get() = ownUserId in match?.playerIds.orEmpty()

    val isHost: Boolean get() = lobby?.hostId == ownUserId

    /** Everything the own player has to find an author for. */
    val foreignTexts: List<WhoText> get() = match?.texts.orEmpty().filter { it.id != match?.ownTextId }

    val candidateIds: List<String> get() = match?.authorIds.orEmpty().filter { it != ownUserId }

    val isAllAssigned: Boolean get() = foreignTexts.all { it.id in guesses }

    val canAssign: Boolean get() = isPlayer && match?.phase == WhoPhase.GUESS && !isDone

    /** [userId] wrote [textId]: gone from every other text, and the next open text is up. */
    fun withGuess(textId: String, userId: String): WhoWroteItState {
        val newGuesses = guesses.filterValues { it != userId } + (textId to userId)
        return copy(guesses = newGuesses, openTextId = foreignTexts.find { it.id !in newGuesses }?.id)
    }
}

sealed interface WhoWroteItAction {
    data class OnTextChange(val text: String) : WhoWroteItAction
    data object OnSendTextClick : WhoWroteItAction
    data object OnChangeTextClick : WhoWroteItAction
    data class OnTextCardClick(val textId: String) : WhoWroteItAction
    data class OnAuthorClick(val textId: String, val userId: String) : WhoWroteItAction
    data class OnDoneClick(val isDone: Boolean) : WhoWroteItAction
    data object OnNextClick : WhoWroteItAction
    data object OnPlayAgainClick : WhoWroteItAction
    data object OnBackToLobbyClick : WhoWroteItAction
}
