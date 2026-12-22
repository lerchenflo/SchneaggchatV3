package org.lerchenflo.schneaggchatv3mp.games.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficultyRepository

/** The start page of the games: which tab, difficulty and dialog is open. The games themselves are [selectorGames]. */
class GameSelectorViewModel(
    private val difficultyRepository: GameDifficultyRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        GameSelectorState(
            selectedDifficulty = difficultyRepository.selected.value,
            soloGames = selectorGames.filterNot { it.isMultiplayer },
            multiplayerGames = selectorGames.filter { it.isMultiplayer },
            tools = selectorTools,
        )
    )
    val state = _state.asStateFlow()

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
            is GameSelectorAction.OnSelectDifficulty -> difficultyRepository.select(action.difficulty)
            is GameSelectorAction.OnShowHighscores -> _state.update { it.copy(highscoreGame = action.game) }
            GameSelectorAction.OnHideHighscores -> _state.update { it.copy(highscoreGame = null) }
            GameSelectorAction.OnShowGlobalRanking -> _state.update { it.copy(showGlobalRanking = true) }
            GameSelectorAction.OnHideGlobalRanking -> _state.update { it.copy(showGlobalRanking = false) }
        }
    }

    // sharedDevice already marks exactly the games several people play on one phone
    private val GameScreenElement.isMultiplayer: Boolean get() = gameId?.sharedDevice == true
}
