package org.lerchenflo.schneaggchatv3mp.games.presentation.live.wordle

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRaceMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRacer
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WORDLE_WORD_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLanguage

@Stable
data class WordleRaceState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the first round is announced. */
    val match: WordleRaceMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    /** The row being typed; a full one stays until the server has answered with its colors. */
    val typed: String = "",
) {
    /** Null for who only watches. */
    val ownRacer: WordleRacer? get() = match?.racers?.find { it.userId == ownUserId }

    val otherRacers: List<WordleRacer> get() = match?.racersByProgress.orEmpty().filter { it.userId != ownUserId }

    val canType: Boolean get() = ownRacer?.isDone == false && match?.result == null && typed.length < WORDLE_WORD_LENGTH

    val solvedCount: Int get() = match?.racers.orEmpty().count { it.isSolved }

    /** Decides which letters the keyboard has where. */
    val language: WordleLanguage
        get() = if (lobby?.settings?.get("language") == "EN") WordleLanguage.ENGLISH else WordleLanguage.GERMAN
}

sealed interface WordleRaceAction {
    data class OnLetterClick(val letter: Char) : WordleRaceAction
    data object OnBackspaceClick : WordleRaceAction
    data object OnPlayAgainClick : WordleRaceAction
    data object OnBackToLobbyClick : WordleRaceAction
}
