package org.lerchenflo.schneaggchatv3mp.games.presentation.honeycomb

sealed interface HoneycombAction {
    data object StartGame : HoneycombAction
    data object StopGame : HoneycombAction
    data object LeaveGame : HoneycombAction
    data object TogglePause : HoneycombAction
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
