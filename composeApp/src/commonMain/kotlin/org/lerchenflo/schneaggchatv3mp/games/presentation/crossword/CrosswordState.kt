package org.lerchenflo.schneaggchatv3mp.games.presentation.crossword

import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordClue
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordGame
import org.lerchenflo.schneaggchatv3mp.games.domain.crossword.CrosswordLanguage

sealed interface CrosswordAction {
    /** Throws the current grid away and creates a fresh random one. */
    data class NewPuzzle(val language: CrosswordLanguage) : CrosswordAction
    /** The screen became visible; the clock only runs while someone is looking at it. */
    data object EnterGame : CrosswordAction
    /** Screen is leaving (back, rotation, tab switch): keep the progress for the next visit. */
    data object LeaveGame : CrosswordAction
    /** Clears the entered letters and the clock, keeping the same grid. */
    data object RestartGame : CrosswordAction
    data class Open(val overlay: CrosswordOverlay) : CrosswordAction
    data object CloseOverlay : CrosswordAction
    data class CellTapped(val index: Int) : CrosswordAction
    data class ClueTapped(val clue: CrosswordClue) : CrosswordAction
    data class KeyPressed(val letter: Char) : CrosswordAction
    data object Backspace : CrosswordAction
    data object NextClue : CrosswordAction
    data object PreviousClue : CrosswordAction
    data object CheckPuzzle : CrosswordAction
}

/** What lies above the puzzle. */
enum class CrosswordOverlay { ALL_CLUES, NEW_PUZZLE, RESTART }

data class CrosswordState(
    /** Null until a language was picked. */
    val game: CrosswordGame? = null,
    val elapsedMillis: Long = 0L,
    val isCreatingPuzzle: Boolean = false,
    val overlay: CrosswordOverlay? = null,
)
