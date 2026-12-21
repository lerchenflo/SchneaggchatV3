package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.AppLifecycleManager
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.map
import org.lerchenflo.schneaggchatv3mp.app.domain.onError
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.toUiText
import org.lerchenflo.schneaggchatv3mp.games.data.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.data.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SCHNEAGGGUESS_DAILY_REGION_ID
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SCHNEAGGGUESS_SAVE_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegionSaveSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessSnapshot
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector.schneaggguessBoardState
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.utilities.format.getCurrentTimeMillisLong
import kotlin.time.TimeSource

/**
 * One game of 5 rounds in [regionId], or today's daily when it is null. The round time only runs
 * while the photo is visible, no result is shown and the app is in front. An unfinished region
 * game is saved and resumed (the daily resumes from the server).
 */
class SchneaggguessGameViewModel(
    private val regionId: String?,
    private val repository: SchneaggguessRepository,
    private val gameHighscoreRepository: GameHighscoreRepository,
    private val gameSaveRepository: GameSaveRepository,
    private val settingsRepository: SettingsRepository,
    private val applicationScope: ApplicationScope,
) : ViewModel() {

    private val _state = MutableStateFlow(SchneaggguessGameState())
    val state = _state.asStateFlow()

    private val roundTimer = RoundTimer()

    private val saveSession = GameSaveSession(
        game = SchneaggguessRegionSaveSlot,
        serializer = SchneaggguessSnapshot.serializer(),
        schemaVersion = SCHNEAGGGUESS_SAVE_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )
    private var savedSnapshot: SchneaggguessSnapshot? = null

    /** The latest round / total upload; the daily ranking waits for it. */
    private var resultUploadJob: Job? = null

    init {
        observeMapStyle()
        saveSession.start(onRestore = { savedSnapshot = it.data }, onAppBackgrounded = ::onAppBackgrounded)
        observeAppResumed()
        startGame()
    }

    fun onAction(action: SchneaggguessGameAction) {
        when (action) {
            SchneaggguessGameAction.OnStartRetryClick -> startGame()
            SchneaggguessGameAction.OnPhotoLoaded -> onPhotoLoaded()
            SchneaggguessGameAction.OnPhotoLoadFailed -> {
                roundTimer.pause()
                _state.update { it.copy(isPhotoLoaded = false, photoLoadFailed = true) }
            }
            SchneaggguessGameAction.OnPhotoRetryClick -> _state.update {
                it.copy(photoLoadFailed = false, photoLoadAttempt = it.photoLoadAttempt + 1)
            }
            is SchneaggguessGameAction.OnMapClick -> placeGuess(action.position)
            SchneaggguessGameAction.OnGuessClick -> confirmGuess()
            SchneaggguessGameAction.OnNextRoundClick -> nextRound()
            SchneaggguessGameAction.OnDailyRankingRetryClick -> _state.value.game?.let(::loadDailyRanking)
        }
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        roundTimer.pause()
        persist()
    }

    private fun observeMapStyle() {
        viewModelScope.launch {
            settingsRepository.getMapStyleSettingFlow().collect { style ->
                _state.update { it.copy(mapStyle = style) }
            }
        }
    }

    private fun observeAppResumed() {
        viewModelScope.launch {
            AppLifecycleManager.appResumedEvent.collect { if (isRoundRunning()) roundTimer.resume() }
        }
    }

    private fun onAppBackgrounded() {
        roundTimer.pause()
        persist()
    }

    private fun startGame() {
        _state.update { it.copy(isStarting = true, startError = null) }
        viewModelScope.launch {
            when (val result = loadRegionAndStart()) {
                is DataResult.Success -> {
                    val started = result.data
                    val game = started.game
                    roundTimer.reset(alreadyElapsedMillis = started.roundElapsedMillis)
                    _state.update {
                        it.copy(isStarting = false, region = started.region, game = game, isGameOver = game.isFinished)
                    }
                    persist()
                    // A daily finished on another device (or before the app was closed) whose total never reached the server
                    if (game.isFinished && !started.scoreSubmitted) submitScore(game)
                    if (game.isFinished) loadDailyRanking(game)
                }
                is DataResult.Error -> _state.update { it.copy(isStarting = false, startError = result.error.toUiText()) }
            }
        }
    }

    private suspend fun loadRegionAndStart(): DataResult<StartedGame, DataError> {
        val regions = when (val result = repository.getRegions()) {
            is DataResult.Success -> result.data
            is DataResult.Error -> return result
        }
        val region = regions.firstOrNull { it.id == (regionId ?: SCHNEAGGGUESS_DAILY_REGION_ID) }
            ?: return DataResult.Error(DataError.NotFound())
        return if (regionId == null) {
            repository.startDaily(region).map { StartedGame(region, it.game, it.scoreSubmitted) }
        } else {
            resumableGame(region)?.let { DataResult.Success(it) }
                ?: repository.startGame(region).map { StartedGame(region, it, scoreSubmitted = false) }
        }
    }

    /** The saved game of this region, unless it is finished or its photo URLs have expired. */
    private suspend fun resumableGame(region: SchneaggguessRegion): StartedGame? {
        saveSession.restoreChecked.first { it }
        val saved = savedSnapshot ?: return null
        val game = saved.game
        if (game.regionId != region.id || game.isFinished || game.hasExpiredPhotos(getCurrentTimeMillisLong())) return null
        return StartedGame(region, game, scoreSubmitted = false, roundElapsedMillis = saved.roundElapsedMillis)
    }

    /**
     * Region games only: the daily lives on the server. A finished game is removed, another
     * region's saved game is replaced (the selector asked before starting this one).
     */
    private fun persist() {
        val game = _state.value.game ?: return
        if (game.isDaily) return
        saveSession.persist(
            SchneaggguessSnapshot(game, roundTimer.elapsedMillis()).takeUnless { game.isFinished }
        )
    }

    private fun isRoundRunning(): Boolean {
        val state = _state.value
        return state.game != null && state.isPhotoLoaded && state.resultRound == null && !state.isGameOver
    }

    private fun onPhotoLoaded() {
        _state.update { it.copy(isPhotoLoaded = true, photoLoadFailed = false) }
        if (isRoundRunning()) roundTimer.resume()
    }

    // Outside the played region a tap is ignored, the World takes any spot
    private fun placeGuess(position: LatLong) {
        val state = _state.value
        if (state.resultRound != null || state.region?.acceptsGuessAt(position) != true) return
        _state.update { it.copy(pendingGuess = position) }
    }

    private fun confirmGuess() {
        val state = _state.value
        val game = state.game ?: return
        val position = state.pendingGuess ?: return
        if (!state.canGuess) return

        val playedGame = game.withGuess(position, timeMillis = roundTimer.stop())
        _state.update { it.copy(game = playedGame, pendingGuess = null, resultRound = game.currentRound) }
        persist()
        uploadResults(playedGame)
    }

    // App-wide scope: leaving the screen right after Guess must not cancel the uploads. One chain, so
    // the daily's last round reaches the server before its total (both wait in the offline queue).
    private fun uploadResults(game: SchneaggguessGame) {
        resultUploadJob = applicationScope.launchOnMain {
            uploadDailyGuess(game)
            if (game.isFinished) gameHighscoreRepository.submitSchneaggguessScore(game)
        }
    }

    // Friends' pins and resuming on another device need every daily round on the server right away.
    private suspend fun uploadDailyGuess(game: SchneaggguessGame) {
        val day = game.dailyDay ?: return
        val guess = game.guesses.lastOrNull() ?: return
        repository.submitDailyGuess(day, guess)
    }

    private fun submitScore(game: SchneaggguessGame) {
        resultUploadJob = applicationScope.launchOnMain { gameHighscoreRepository.submitSchneaggguessScore(game) }
    }

    // Waits for the own total, so the ranking right after the last round already has the player in it
    // (without internet it only waits in the queue: then the own row is missing until the next visit)
    private fun loadDailyRanking(game: SchneaggguessGame) {
        val day = game.dailyDay ?: return
        _state.update { it.copy(dailyRanking = schneaggguessBoardState(isLoading = true)) }
        viewModelScope.launch {
            resultUploadJob?.join()
            repository.getDailyRanking(day)
                .onSuccess { entries ->
                    _state.update { it.copy(dailyRanking = it.dailyRanking?.copy(isLoading = false, entries = entries)) }
                }
                .onError {
                    _state.update { it.copy(dailyRanking = it.dailyRanking?.copy(isLoading = false, hasError = true)) }
                }
        }
    }

    private fun nextRound() {
        val game = _state.value.game ?: return
        if (game.isFinished) {
            _state.update { it.copy(resultRound = null, isGameOver = true) }
            loadDailyRanking(game)
            return
        }
        _state.update { it.copy(resultRound = null, isPhotoLoaded = false, photoLoadFailed = false) }
    }
}

private data class StartedGame(
    val region: SchneaggguessRegion,
    val game: SchneaggguessGame,
    val scoreSubmitted: Boolean,
    /** Time already spent on the current round of a resumed game. */
    val roundElapsedMillis: Long = 0L,
)

/** Sums the time a round's photo was really visible, across pauses. */
private class RoundTimer {
    private var pausedTotalMillis = 0L
    private var runningSince: TimeSource.Monotonic.ValueTimeMark? = null

    fun resume() {
        if (runningSince == null) runningSince = TimeSource.Monotonic.markNow()
    }

    fun pause() {
        runningSince?.let { pausedTotalMillis += it.elapsedNow().inWholeMilliseconds }
        runningSince = null
    }

    fun elapsedMillis(): Long = pausedTotalMillis + (runningSince?.elapsedNow()?.inWholeMilliseconds ?: 0L)

    /** Ends the round and returns its time; the next round starts from 0. */
    fun stop(): Long {
        pause()
        return pausedTotalMillis.also { pausedTotalMillis = 0L }
    }

    /** A new or resumed round, paused until its photo shows. */
    fun reset(alreadyElapsedMillis: Long) {
        pausedTotalMillis = alreadyElapsedMillis
        runningSince = null
    }
}
