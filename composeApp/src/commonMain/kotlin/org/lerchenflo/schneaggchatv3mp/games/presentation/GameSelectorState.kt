package org.lerchenflo.schneaggchatv3mp.games.presentation

import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveOverview

enum class SelectorTab { SOLO, MULTIPLAYER, TOOLS }

data class GameSelectorState(
    // Kept here and not in the screen: a game covers the list, and the open tab must still be there afterwards
    val selectedTab: SelectorTab = SelectorTab.SOLO,
    /** Searches the games and tools of all tabs and the online games. */
    val searchQuery: String = "",
    /** The app-wide difficulty of the next run. */
    val selectedDifficulty: GameDifficulty = GameDifficulty.MEDIUM,
    val soloGames: List<GameScreenElement> = emptyList(),
    val multiplayerGames: List<GameScreenElement> = emptyList(),
    val tools: List<GameScreenElement> = emptyList(),
    /** The game whose highscores dialog is open. */
    val highscoreGame: GameId? = null,
    val showGlobalRanking: Boolean = false,
    /** Null while the server has not answered. */
    val liveOverview: LiveOverview? = null,
) {
    /** The results of the search are shown instead of the tabs. */
    val isSearching: Boolean get() = searchQuery.isNotBlank()
}

sealed interface GameSelectorAction {
    data class OnSelectTab(val tab: SelectorTab) : GameSelectorAction
    data class OnSearchChange(val query: String) : GameSelectorAction
    data class OnSelectDifficulty(val difficulty: GameDifficulty) : GameSelectorAction
    data class OnShowHighscores(val game: GameId) : GameSelectorAction
    data object OnHideHighscores : GameSelectorAction
    data object OnShowGlobalRanking : GameSelectorAction
    data object OnHideGlobalRanking : GameSelectorAction
}
