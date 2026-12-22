package org.lerchenflo.schneaggchatv3mp.games.presentation.honeycomb

import androidx.compose.runtime.Immutable
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HONEYCOMB_HINT_PENALTY_MILLIS
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombBoard
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction

@Immutable
data class HoneycombState(
    val board: HoneycombBoard? = null,
    /** One cell after a tap, several after painting over them. */
    val selectedCells: Set<Int> = emptySet(),
    val isGenerating: Boolean = false,
    val isGameStarted: Boolean = false,
    val isPaused: Boolean = false,
    val isSolved: Boolean = false,
    val elapsedMillis: Long = 0L,
    val hintsUsed: Int = 0,
    val canUndo: Boolean = false,
    /** What the puzzle on screen is played on; [selectedDifficulty] may already be another one. */
    val difficulty: GameDifficulty = GameDifficulty.MEDIUM,
    /** Picked for the next puzzle. */
    val selectedDifficulty: GameDifficulty = GameDifficulty.MEDIUM,
) {
    /** Play time plus the hint penalty: what the result shows (and later the leaderboard ranks). */
    val totalMillis: Long get() = elapsedMillis + hintsUsed * HONEYCOMB_HINT_PENALTY_MILLIS

    val isPlaying: Boolean get() = isGameStarted && !isPaused && !isSolved

    /** The selected cell when it is the only one: just that one takes a number. */
    val singleSelectedCell: Int? get() = selectedCells.singleOrNull()

    val canClearSelected: Boolean
        get() = isPlaying && board != null && selectedCells.any { !board.isLocked(it) }

    fun canEnterNumber(number: Int): Boolean {
        val cell = singleSelectedCell ?: return false
        return isPlaying && board != null && !board.isLocked(cell) && number <= board.puzzle.areaSize(cell)
    }

    fun canNote(number: Int): Boolean =
        isPlaying && board != null && board.cellsForNote(selectedCells, number).isNotEmpty()
}

sealed interface HoneycombAction {
    data class Common(val action: CommonGameAction) : HoneycombAction
    /** Picks the difficulty of the next puzzle. */
    data class SelectDifficulty(val difficulty: GameDifficulty) : HoneycombAction
    /** Selects only this cell. */
    data class SelectCell(val cell: Int) : HoneycombAction
    /** Adds the cells the finger was dragged over to the selection. */
    data class PaintCells(val cells: Set<Int>) : HoneycombAction
    data class EnterNumber(val number: Int) : HoneycombAction
    data class ToggleMaybe(val number: Int) : HoneycombAction
    data class ToggleNotHere(val number: Int) : HoneycombAction
    data object ClearCells : HoneycombAction
    data object Undo : HoneycombAction
    data object Hint : HoneycombAction
}
