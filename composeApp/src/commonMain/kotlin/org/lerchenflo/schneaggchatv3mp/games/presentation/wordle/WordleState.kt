package org.lerchenflo.schneaggchatv3mp.games.presentation.wordle

import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleGame
import org.lerchenflo.schneaggchatv3mp.games.domain.wordle.WordleLanguage

sealed interface WordleAction {
    data class SelectLanguage(val language: WordleLanguage) : WordleAction
    /** The screen became visible; the clock only runs while someone is looking at it. */
    data object EnterGame : WordleAction
    /** Screen is leaving (back, rotation, tab switch): keep the progress for the next visit. */
    data object LeaveGame : WordleAction
    /** Throw the current word away and start a fresh random one. */
    data object NewWord : WordleAction
    data class KeyPressed(val letter: Char) : WordleAction
    data object Backspace : WordleAction
    data object SubmitGuess : WordleAction
}

/** Why a submitted guess was rejected; shown above the board and shakes the row. */
enum class WordleInputError {
    TOO_SHORT,
}

data class WordleState(
    /** Null until a language was picked. */
    val game: WordleGame? = null,
    val elapsedMillis: Long = 0L,
    val inputError: WordleInputError? = null,
    /** Bumped on every rejection so the same error can re-trigger the shake. */
    val errorNonce: Int = 0,
)
