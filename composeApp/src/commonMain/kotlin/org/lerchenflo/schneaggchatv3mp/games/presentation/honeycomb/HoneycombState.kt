package org.lerchenflo.schneaggchatv3mp.games.presentation.honeycomb

import androidx.compose.runtime.Immutable
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombBoard

/** Every hint adds this much to the final time. */
const val HONEYCOMB_HINT_PENALTY_MILLIS = 30_000L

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
