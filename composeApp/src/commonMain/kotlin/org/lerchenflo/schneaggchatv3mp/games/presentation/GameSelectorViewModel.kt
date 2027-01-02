package org.lerchenflo.schneaggchatv3mp.games.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficultyRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveOverview

private val OVERVIEW_INTERVAL = 20.seconds

/** The start page of the games: which tab, difficulty and dialog is open. The games themselves are [selectorGames]. */
class GameSelectorViewModel(
    private val difficultyRepository: GameDifficultyRepository,
    private val liveGamesRepository: LiveGamesRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        GameSelectorState(
            selectedDifficulty = difficultyRepository.selected.value,
            soloGames = selectorGames.filterNot { it.isMultiplayer },
            multiplayerGames = selectorGames.filter { it.isMultiplayer },
            tools = selectorTools,
        )
    )
    /** Only somebody who looks at the page asks the server for [GameSelectorState.liveOverview]. */
    val state = combine(_state, liveOverview()) { state, overview -> state.copy(liveOverview = overview) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), _state.value)

    init {
        // The start and game over screens change it too
        viewModelScope.launch {
            difficultyRepository.selected.collect { difficulty ->
                _state.update { it.copy(selectedDifficulty = difficulty) }
            }
        }
    }

    fun onAction(action: GameSelectorAction) {
        when (action) {
            is GameSelectorAction.OnSelectTab -> _state.update { it.copy(selectedTab = action.tab) }
            is GameSelectorAction.OnSearchChange -> _state.update { it.copy(searchQuery = action.query) }
            is GameSelectorAction.OnSelectDifficulty -> difficultyRepository.select(action.difficulty)
            is GameSelectorAction.OnShowHighscores -> _state.update { it.copy(highscoreGame = action.game) }
            GameSelectorAction.OnHideHighscores -> _state.update { it.copy(highscoreGame = null) }
            GameSelectorAction.OnShowGlobalRanking -> _state.update { it.copy(showGlobalRanking = true) }
            GameSelectorAction.OnHideGlobalRanking -> _state.update { it.copy(showGlobalRanking = false) }
        }
    }

    private fun liveOverview(): Flow<LiveOverview?> = flow {
        while (true) {
            emit(liveGamesRepository.loadOverview())
            delay(OVERVIEW_INTERVAL)
        }
    }.onStart { emit(state.value.liveOverview) }

    // sharedDevice already marks exactly the games several people play on one phone
    private val GameScreenElement.isMultiplayer: Boolean get() = gameId?.sharedDevice == true
}
