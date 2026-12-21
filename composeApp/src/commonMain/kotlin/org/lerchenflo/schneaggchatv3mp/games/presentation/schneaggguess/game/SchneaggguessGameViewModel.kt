package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.map
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.toUiText
import org.lerchenflo.schneaggchatv3mp.games.data.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SCHNEAGGGUESS_DAILY_REGION_ID
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRepository
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import kotlin.time.TimeSource

/**
 * One game of 5 rounds in [regionId], or today's daily when it is null. The round time only runs
 * while the photo is visible and no result is shown.
 */
class SchneaggguessGameViewModel(
    private val regionId: String?,
    private val repository: SchneaggguessRepository,
    private val gameHighscoreRepository: GameHighscoreRepository,
    private val settingsRepository: SettingsRepository,
    private val applicationScope: ApplicationScope,
) : ViewModel() {

    private val _state = MutableStateFlow(SchneaggguessGameState())
    val state = _state.asStateFlow()

    private val roundTimer = RoundTimer()

    init {
        observeMapStyle()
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
        }
    }

    private fun observeMapStyle() {
        viewModelScope.launch {
            settingsRepository.getMapStyleSettingFlow().collect { style ->
                _state.update { it.copy(mapStyle = style) }
            }
        }
    }

    private fun startGame() {
        _state.update { it.copy(isStarting = true, startError = null) }
        viewModelScope.launch {
            when (val result = loadRegionAndStart()) {
                is DataResult.Success -> {
                    val (region, game, scoreSubmitted) = result.data
                    _state.update {
                        it.copy(isStarting = false, region = region, game = game, isGameOver = game.isFinished)
                    }
                    // A daily finished on another device (or before the app was closed) whose total never reached the server
                    if (game.isFinished && !scoreSubmitted) submitScore(game)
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
            repository.startGame(region).map { StartedGame(region, it, scoreSubmitted = false) }
        }
    }

    private fun onPhotoLoaded() {
        _state.update { it.copy(isPhotoLoaded = true, photoLoadFailed = false) }
        if (_state.value.resultRound == null) roundTimer.resume()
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
        uploadDailyGuess(playedGame)
        if (playedGame.isFinished) submitScore(playedGame)
    }

    // Friends' pins and resuming on another device need every daily round on the server right away.
    // App-wide scope: leaving the screen right after Guess must not cancel the upload.
    private fun uploadDailyGuess(game: SchneaggguessGame) {
        val day = game.dailyDay ?: return
        val guess = game.guesses.lastOrNull() ?: return
        applicationScope.launchOnMain { repository.submitDailyGuess(day, guess) }
    }

    private fun submitScore(game: SchneaggguessGame) {
        applicationScope.launchOnMain { gameHighscoreRepository.submitSchneaggguessScore(game) }
    }

    private fun nextRound() {
        val game = _state.value.game ?: return
        if (game.isFinished) {
            _state.update { it.copy(resultRound = null, isGameOver = true) }
            return
        }
        _state.update { it.copy(resultRound = null, isPhotoLoaded = false, photoLoadFailed = false) }
    }
}

private data class StartedGame(
    val region: SchneaggguessRegion,
    val game: SchneaggguessGame,
    val scoreSubmitted: Boolean,
)

/** Sums the time a round's photo was really visible, across pauses. */
private class RoundTimer {
    private var elapsedMillis = 0L
    private var runningSince: TimeSource.Monotonic.ValueTimeMark? = null

    fun resume() {
        if (runningSince == null) runningSince = TimeSource.Monotonic.markNow()
    }

    fun pause() {
        runningSince?.let { elapsedMillis += it.elapsedNow().inWholeMilliseconds }
        runningSince = null
    }

    /** Ends the round and returns its time; the next round starts from 0. */
    fun stop(): Long {
        pause()
        return elapsedMillis.also { elapsedMillis = 0L }
    }
}
