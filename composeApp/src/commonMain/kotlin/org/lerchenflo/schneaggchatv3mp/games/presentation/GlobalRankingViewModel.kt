package org.lerchenflo.schneaggchatv3mp.games.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GlobalRankingEntry
import org.lerchenflo.schneaggchatv3mp.games.domain.LeaderboardPeriod

data class GlobalRankingState(
    val selectedPeriod: LeaderboardPeriod = LeaderboardPeriod.YEARLY,
    val entries: List<GlobalRankingEntry> = emptyList(),
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
)

sealed interface GlobalRankingAction {
    data object OnOpen : GlobalRankingAction
    data object OnClose : GlobalRankingAction
    data class OnSelectPeriod(val period: LeaderboardPeriod) : GlobalRankingAction
    /** Reloads the current period after a failed request. */
    data object OnRetry : GlobalRankingAction
}

/** Loads the leaderboard over all games for the global ranking dialog. */
class GlobalRankingViewModel(
    private val repository: GameHighscoreRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(GlobalRankingState())
    val state = _state.asStateFlow()

    private var loadJob: Job? = null

    fun onAction(action: GlobalRankingAction) {
        when (action) {
            GlobalRankingAction.OnOpen -> load()
            GlobalRankingAction.OnClose -> reset()
            is GlobalRankingAction.OnSelectPeriod -> {
                if (action.period == _state.value.selectedPeriod) return
                _state.update { it.copy(selectedPeriod = action.period) }
                load()
            }
            GlobalRankingAction.OnRetry -> load()
        }
    }

    /** This ViewModel outlives the dialog: without this the next opening would first show the old list. */
    private fun reset() {
        loadJob?.cancel()
        _state.value = GlobalRankingState()
    }

    private fun load() {
        val period = _state.value.selectedPeriod
        // Switching periods quickly must not let an older response win
        loadJob?.cancel()
        _state.update { it.copy(entries = emptyList(), isLoading = true, hasError = false) }
        loadJob = viewModelScope.launch {
            val result = repository.getGlobalRanking(period)
            _state.update {
                when (result) {
                    is DataResult.Success -> it.copy(entries = result.data, isLoading = false)
                    is DataResult.Error -> it.copy(isLoading = false, hasError = true)
                }
            }
        }
    }
}
