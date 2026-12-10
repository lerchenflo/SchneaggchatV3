package org.lerchenflo.schneaggchatv3mp.games.presentation.honeycomb

import androidx.compose.runtime.Immutable
import org.lerchenflo.schneaggchatv3mp.games.domain.honeycomb.HoneycombBoard

/** Every hint adds this much to the final time. */
const val HONEYCOMB_HINT_PENALTY_MILLIS = 30_000L

@Immutable
data class HoneycombState(
    val board: HoneycombBoard? = null,
    val selectedCell: Int? = null,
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

    /** Highest number the selected cell takes (its area size); 0 without a selection. */
    val selectedAreaSize: Int get() = selectedCell?.let { cell -> board?.puzzle?.areaSize(cell) } ?: 0

    val canEditSelected: Boolean
        get() = isGameStarted && !isPaused && !isSolved &&
            selectedCell != null && board?.isLocked(selectedCell) == false
}
