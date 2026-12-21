package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.domain.onError
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.app.toUiText
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SCHNEAGGGUESS_DAILY_REGION_ID
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRepository
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository

/**
 * The region picker. Opening it while today's daily is not finished goes straight into the daily
 * (plan decision 45): the daily always comes first, region games after it.
 */
class SchneaggguessSelectorViewModel(
    private val repository: SchneaggguessRepository,
    private val settingsRepository: SettingsRepository,
    private val navigator: Navigator,
) : ViewModel() {

    private val _state = MutableStateFlow(SchneaggguessSelectorState())
    val state = _state.asStateFlow()

    private var leaderboardJob: Job? = null

    private var hasCheckedDaily = false

    init {
        observeMapStyle()
        loadRegions()
        loadConquestTiers()
    }

    fun onAction(action: SchneaggguessSelectorAction) {
        when (action) {
            SchneaggguessSelectorAction.OnRetryClick -> {
                loadRegions()
                loadConquestTiers()
            }
            is SchneaggguessSelectorAction.OnMapRegionClick -> selectRegion(action.regionId)
            is SchneaggguessSelectorAction.OnListRegionClick -> selectFromList(action.regionId)
            SchneaggguessSelectorAction.OnRegionSheetDismiss -> _state.update { it.copy(selectedRegionId = null) }
            is SchneaggguessSelectorAction.OnPlayClick -> {
                _state.update { it.copy(selectedRegionId = null) }
                openGame(regionId = action.regionId)
            }
            SchneaggguessSelectorAction.OnLeaderboardRetryClick -> _state.value.selectedRegionId?.let(::loadRegionLeaderboard)
            SchneaggguessSelectorAction.OnRegionListClick -> _state.update { it.copy(isRegionListOpen = true) }
            SchneaggguessSelectorAction.OnRegionListDismiss -> _state.update { it.copy(isRegionListOpen = false) }
            is SchneaggguessSelectorAction.OnRegionSearchChange -> _state.update { it.copy(regionSearchQuery = action.query) }
            SchneaggguessSelectorAction.OnCameraFitHandled -> _state.update { it.copy(cameraFit = null) }
        }
    }

    private fun observeMapStyle() {
        viewModelScope.launch {
            settingsRepository.getMapStyleSettingFlow().collect { style ->
                _state.update { it.copy(mapStyle = style) }
            }
        }
    }

    private fun loadRegions() {
        _state.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            repository.getRegions()
                .onSuccess { regions ->
                    _state.update { it.copy(isLoading = false, regionsByLevel = regions.groupedByLevel()) }
                    openDailyIfUnfinished(regions)
                }
                .onError { error ->
                    _state.update { it.copy(isLoading = false, loadError = error.toUiText()) }
                }
        }
    }

    // Without the overview every region just stays grey, so a failure is not worth an error
    private fun loadConquestTiers() {
        viewModelScope.launch {
            repository.getRegionOverview().onSuccess { overviews ->
                _state.update { state ->
                    state.copy(
                        regionOverviews = overviews.associateBy { it.regionId },
                        conquestTiers = overviews.associate { it.regionId to it.conquestTier },
                    )
                }
            }
        }
    }

    // Starting the daily is what uses it up, so the game screen asks the server again and gets the same attempt
    private suspend fun openDailyIfUnfinished(regions: List<SchneaggguessRegion>) {
        if (hasCheckedDaily) return
        hasCheckedDaily = true
        val dailyRegion = regions.firstOrNull { it.id == SCHNEAGGGUESS_DAILY_REGION_ID } ?: return
        repository.startDaily(dailyRegion).onSuccess { attempt ->
            if (!attempt.scoreSubmitted && !attempt.game.isFinished) openGame(regionId = null)
        }
    }

    private fun openGame(regionId: String?) {
        viewModelScope.launch { navigator.navigate(Route.SchneaggguessGame(regionId = regionId)) }
    }

    private fun selectRegion(regionId: String) {
        _state.update { it.copy(selectedRegionId = regionId) }
        loadRegionLeaderboard(regionId)
    }

    // The World has no outline to move the camera to, it is only selected
    private fun selectFromList(regionId: String) {
        _state.update { state ->
            val outline = state.regionsByLevel.values.flatten().firstOrNull { it.id == regionId }?.outline
            state.copy(isRegionListOpen = false, cameraFit = outline?.flatMap { it.border })
        }
        selectRegion(regionId)
    }

    // A region tapped while the previous board still loads must not get that board
    private fun loadRegionLeaderboard(regionId: String) {
        leaderboardJob?.cancel()
        _state.update { it.copy(regionLeaderboard = schneaggguessBoardState(isLoading = true)) }
        leaderboardJob = viewModelScope.launch {
            repository.getRegionLeaderboard(regionId)
                .onSuccess { entries ->
                    _state.update { it.copy(regionLeaderboard = it.regionLeaderboard.copy(isLoading = false, entries = entries)) }
                }
                .onError {
                    _state.update { it.copy(regionLeaderboard = it.regionLeaderboard.copy(isLoading = false, hasError = true)) }
                }
        }
    }
}

private fun List<SchneaggguessRegion>.groupedByLevel() =
    sortedBy { it.level }.groupBy { it.level }
