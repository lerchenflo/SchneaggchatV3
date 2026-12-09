package org.lerchenflo.schneaggchatv3mp.games.presentation.honeycomb

sealed interface HoneycombAction {
    data object StartGame : HoneycombAction
    data object StopGame : HoneycombAction
    data object LeaveGame : HoneycombAction
    data object TogglePause : HoneycombAction
    data class SelectCell(val cell: Int) : HoneycombAction
    data class EnterNumber(val number: Int) : HoneycombAction
    data class ToggleMaybe(val number: Int) : HoneycombAction
    data class ToggleNotHere(val number: Int) : HoneycombAction
    data object ClearCell : HoneycombAction
    data object Undo : HoneycombAction
    data object Hint : HoneycombAction
}
