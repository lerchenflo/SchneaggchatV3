package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.domain.onError
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.app.toUiText
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SCHNEAGGGUESS_DAILY_REGION_ID
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SCHNEAGGGUESS_SAVE_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegionSaveSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessSnapshot
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoresState
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.utilities.format.getCurrentTimeMillisLong

/**
 * The region picker. Opening it while today's daily is not finished goes straight into the daily
 * (plan decision 45): the daily always comes first, region games after it. An unfinished region
 * game is offered as 'Continue'; starting another region drops it after a confirm (decision 42).
 * Today's daily and its ranking are always shown with the map (decision 87).
 */
class SchneaggguessSelectorViewModel(
    private val repository: SchneaggguessRepository,
    private val settingsRepository: SettingsRepository,
    private val gameSaveRepository: GameSaveRepository,
    private val userIdentityRepository: UserIdentityRepository,
    private val navigator: Navigator,
) : ViewModel() {

    private val _state = MutableStateFlow(SchneaggguessSelectorState())
    val state = _state.asStateFlow()

    private var leaderboardJob: Job? = null

    private var hasCheckedDaily = false

    /** The unfinished daily waits until the explain screen is closed (user, 2026-12-22). */
    private var opensDailyAfterExplanation = false
    private var dailyJob: Job? = null

    init {
        observeMapStyle()
        observeSavedGame()
        observeKings()
        observeRegions()
        refreshRegions()
    }

    fun onAction(action: SchneaggguessSelectorAction) {
        when (action) {
            SchneaggguessSelectorAction.OnRetryClick -> {
                refreshRegions()
                loadConquestTiers()
            }
            SchneaggguessSelectorAction.OnMapClick -> _state.update { it.copy(isMapHintShown = false) }
            is SchneaggguessSelectorAction.OnMapRegionClick -> selectRegion(action.regionId)
            is SchneaggguessSelectorAction.OnListRegionClick -> selectFromList(action.regionId)
            SchneaggguessSelectorAction.OnRegionSheetDismiss -> _state.update { it.copy(selectedRegionId = null) }
            is SchneaggguessSelectorAction.OnPlayClick -> startRegion(action.regionId)
            SchneaggguessSelectorAction.OnContinueClick -> _state.value.savedGame?.let { openGame(it.regionId) }
            SchneaggguessSelectorAction.OnNewGameConfirm -> startConfirmedRegion()
            SchneaggguessSelectorAction.OnNewGameDismiss -> _state.update { it.copy(regionToConfirm = null) }
            SchneaggguessSelectorAction.OnOpenDailyClick -> openDaily()
            SchneaggguessSelectorAction.OnDailyCornerClick -> _state.update { it.copy(isDailyRankingOpen = true, isMapHintShown = false) }
            SchneaggguessSelectorAction.OnDailyRankingDismiss -> _state.update { it.copy(isDailyRankingOpen = false) }
            SchneaggguessSelectorAction.OnDailyRankingRetryClick -> loadDailyRanking()
            SchneaggguessSelectorAction.OnScreenResumed -> {
                // A game may have just changed the best players and the own places
                loadConquestTiers()
                refreshDaily()
            }
            is SchneaggguessSelectorAction.OnVisibleLevelChange -> _state.update { it.copy(visibleLevel = action.level) }
            SchneaggguessSelectorAction.OnLeaderboardRetryClick -> _state.value.selectedRegionId?.let(::loadRegionLeaderboard)
            SchneaggguessSelectorAction.OnRegionListClick -> _state.update { it.copy(isRegionListOpen = true) }
            SchneaggguessSelectorAction.OnRegionListDismiss -> _state.update { it.copy(isRegionListOpen = false) }
            is SchneaggguessSelectorAction.OnRegionSearchChange -> _state.update { it.copy(regionSearchQuery = action.query) }
            SchneaggguessSelectorAction.OnCameraFitHandled -> _state.update { it.copy(cameraFit = null) }
            SchneaggguessSelectorAction.OnExplanationDismiss -> dismissExplanation()
        }
    }

    // Follows the save, so the card is right again when the player comes back from a game
    private fun observeSavedGame() {
        viewModelScope.launch {
            gameSaveRepository
                .observe(SchneaggguessRegionSaveSlot, SchneaggguessSnapshot.serializer(), SCHNEAGGGUESS_SAVE_VERSION)
                .collect { save ->
                    val game = save?.data?.game
                        ?.takeUnless { it.isFinished || it.hasExpiredPhotos(getCurrentTimeMillisLong()) }
                    _state.update { it.copy(savedGame = game) }
                }
        }
    }

    // Like group members: friends from the users table, strangers looked up once and kept for a few days
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeKings() {
        viewModelScope.launch {
            _state
                .map { it.kingUserIdsByRegion to it.regionOverviews }
                .distinctUntilChanged()
                .flatMapLatest { (kingIds, overviews) ->
                    userIdentityRepository.observeUsers(kingIds.values.toSet()).map { identities ->
                        kingIds.mapNotNull { (regionId, userId) ->
                            val identity = identities[userId] ?: return@mapNotNull null
                            val bestScore = overviews[regionId]?.kingScore ?: 0L
                            regionId to SchneaggguessKing(identity, bestScore)
                        }.toMap()
                    }
                }
                .collect { kings -> _state.update { it.copy(kings = kings) } }
        }
    }

    private fun startRegion(regionId: String) {
        _state.update { it.copy(selectedRegionId = null) }
        val savedRegionId = _state.value.savedGame?.regionId
        if (savedRegionId != null && savedRegionId != regionId) {
            _state.update { it.copy(regionToConfirm = regionId) }
        } else {
            openGame(regionId)
        }
    }

    private fun startConfirmedRegion() {
        val regionId = _state.value.regionToConfirm ?: return
        _state.update { it.copy(regionToConfirm = null) }
        gameSaveRepository.clearAsync(SchneaggguessRegionSaveSlot)
        openGame(regionId)
    }

    private fun observeMapStyle() {
        viewModelScope.launch {
            settingsRepository.getMapStyleSettingFlow().collect { style ->
                _state.update { it.copy(mapStyle = style) }
            }
        }
    }

    // The stored list shows the map at once, a newer one from the server replaces it
    private fun observeRegions() {
        viewModelScope.launch {
            repository.observeRegions().collect { regions ->
                _state.update { it.copy(isLoading = false, loadError = null, regionsByLevel = regions.groupedByLevel()) }
                openDailyIfUnfinished()
            }
        }
    }

    // With a list on the map a failed check is not worth an error
    private fun refreshRegions() {
        _state.update { it.copy(isLoading = it.regionsByLevel.isEmpty(), loadError = null) }
        viewModelScope.launch {
            repository.refreshRegions().onError { error ->
                _state.update {
                    if (it.regionsByLevel.isEmpty()) it.copy(isLoading = false, loadError = error.toUiText()) else it
                }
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

    private fun openDailyIfUnfinished() {
        if (hasCheckedDaily) return
        hasCheckedDaily = true
        loadDaily(openIfUnfinished = true)
    }

    // Back from the daily (or the app back after midnight): the daily shows its new state
    private fun refreshDaily() {
        if (!hasCheckedDaily || dailyJob?.isActive == true) return
        loadDaily(openIfUnfinished = false)
    }

    // Starting the daily is what uses it up, so the game screen asks the server again and gets the same attempt
    private fun loadDaily(openIfUnfinished: Boolean) {
        val dailyRegion = _state.value.regionsByLevel.values.flatten().firstOrNull { it.id == SCHNEAGGGUESS_DAILY_REGION_ID } ?: return
        dailyJob = viewModelScope.launch {
            repository.startDaily(dailyRegion).onSuccess { attempt ->
                _state.update { it.copy(daily = SchneaggguessDailyCard(game = attempt.game, isOver = attempt.isOver)) }
                loadDailyRanking()
                if (!attempt.isOver && openIfUnfinished) openDailyOnceExplained()
            }
        }
    }

    // The ranking on screen stays while a newer one loads
    private fun loadDailyRanking() {
        val day = _state.value.daily?.game?.dailyDay ?: return
        updateDailyRanking { it.copy(isLoading = it.entries.isEmpty(), hasError = false) }
        viewModelScope.launch {
            repository.getDailyRanking(day)
                .onSuccess { entries -> updateDailyRanking { it.copy(isLoading = false, entries = entries) } }
                .onError { updateDailyRanking { it.copy(isLoading = false, hasError = it.entries.isEmpty()) } }
        }
    }

    private fun updateDailyRanking(change: (HighscoresState) -> HighscoresState) =
        _state.update { it.copy(dailyRanking = change(it.dailyRanking)) }

    private fun openDaily() {
        _state.update { it.copy(isDailyRankingOpen = false) }
        openGame(regionId = null)
    }

    private fun openDailyOnceExplained() {
        if (_state.value.isExplanationShown) opensDailyAfterExplanation = true else openGame(regionId = null)
    }

    private fun dismissExplanation() {
        _state.update { it.copy(isExplanationShown = false) }
        if (opensDailyAfterExplanation) {
            opensDailyAfterExplanation = false
            openGame(regionId = null)
        }
    }

    private fun openGame(regionId: String?) {
        viewModelScope.launch { navigator.navigate(Route.SchneaggguessGame(regionId = regionId)) }
    }

    private fun selectRegion(regionId: String) {
        _state.update { it.copy(selectedRegionId = regionId, isMapHintShown = false) }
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
