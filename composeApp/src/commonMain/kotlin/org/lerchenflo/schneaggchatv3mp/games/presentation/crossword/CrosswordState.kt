package org.lerchenflo.schneaggchatv3mp.games.presentation.crossword

import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordGame
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordLanguage

sealed interface CrosswordAction {
    data class SelectLanguage(val language: CrosswordLanguage) : CrosswordAction
    /** The screen became visible; the clock only runs while someone is looking at it. */
    data object EnterGame : CrosswordAction
    /** Screen is leaving (back, rotation, tab switch): keep the progress for the next visit. */
    data object LeaveGame : CrosswordAction
    /** Throw the current grid away and load a fresh random one. */
    data object NewPuzzle : CrosswordAction
    /** Clear the entered letters and the clock, keeping the same grid. */
    data object RestartGame : CrosswordAction
    data class CellTapped(val index: Int) : CrosswordAction
    data class KeyPressed(val letter: Char) : CrosswordAction
    data object Backspace : CrosswordAction
    data object NextClue : CrosswordAction
    data object PreviousClue : CrosswordAction
    data object CheckPuzzle : CrosswordAction
}

data class CrosswordState(
    /** Null until a language was picked. */
    val game: CrosswordGame? = null,
    val elapsedMillis: Long = 0L,
)
