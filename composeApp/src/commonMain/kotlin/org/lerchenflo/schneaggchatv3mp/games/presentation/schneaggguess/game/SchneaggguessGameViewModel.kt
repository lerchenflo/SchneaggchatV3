package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.PlatformContext
import kotlin.time.TimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.AppLifecycleManager
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.map
import org.lerchenflo.schneaggchatv3mp.app.domain.onError
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.toUiText
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SCHNEAGGGUESS_DAILY_REGION_ID
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SCHNEAGGGUESS_SAVE_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPhoto
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPlayerGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegionSaveSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessSnapshot
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector.schneaggguessBoardState
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.SubmitOutcome
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.loadRemoteImageBitmap
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.format.getCurrentTimeMillisLong
import org.lerchenflo.schneaggchatv3mp.utilities.geo.distanceMeters
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager

/** Largest panorama kept in memory; a bigger original is scaled down while loading (plan decision 52). */
private const val PANORAMA_MAX_WIDTH = 4096
private const val PANORAMA_MAX_HEIGHT = 2048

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
    private val userIdentityRepository: UserIdentityRepository,
    private val userRepository: UserRepository,
    private val applicationScope: ApplicationScope,
    private val pictureManager: PictureManager,
    appVersion: AppVersion,
) : ViewModel() {

    /** The screen looks and works differently with a mouse and a large window. */
    val isDesktop: Boolean = appVersion.isDesktop()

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

    private val guessesByRound = MutableStateFlow<Map<Int, List<SchneaggguessPlayerGuess>>>(emptyMap())

    init {
        observeMapStyle()
        // The daily lives on the server; bound here it would clear the saved region game
        if (regionId != null) {
            saveSession.bind(snapshot = ::snapshotOrNull, onRestore = { savedSnapshot = it.data }, onAppBackgrounded = {})
        }
        observeAppVisibility()
        observePlayerPins()
        startGame()
    }

    fun onAction(action: SchneaggguessGameAction) {
        when (action) {
            SchneaggguessGameAction.OnStartRetryClick -> startGame()
            SchneaggguessGameAction.OnDailyIntroDismiss -> dismissDailyIntro()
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
            SchneaggguessGameAction.OnRestartClick -> restartGame()
            is SchneaggguessGameAction.OnPinFilterChange -> _state.update { it.copy(pinFilter = action.filter) }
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

    /** One photo as a bitmap, through the image cache; null when it can't be loaded. */
    suspend fun loadPhoto(context: PlatformContext, photo: SchneaggguessPhoto): ImageBitmap? =
        pictureManager.loadRemoteImageBitmap(context, photo.url, PANORAMA_MAX_WIDTH, PANORAMA_MAX_HEIGHT)

    private fun observeAppVisibility() {
        viewModelScope.launch {
            AppLifecycleManager.appBackgroundedEvent.collect { roundTimer.pause() }
        }
        viewModelScope.launch {
            AppLifecycleManager.appResumedEvent.collect { if (isRoundRunning()) roundTimer.resume() }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePlayerPins() {
        val friendIds = userRepository.getFriendsFlow(searchTerm = "")
            .map { friends -> friends.mapTo(mutableSetOf()) { it.id } }
            .distinctUntilChanged()
        val guessesWithPlayers = guessesByRound.flatMapLatest { byRound ->
            val playerIds = byRound.values.flatten().map { it.userId }.toSet()
            userIdentityRepository.observeUsers(playerIds).map { players -> byRound to players }
        }
        viewModelScope.launch {
            combine(guessesWithPlayers, friendIds) { (byRound, players), friends ->
                playerPinsOf(byRound, players, friends, _state.value.game)
            }.collect { pins -> _state.update { it.copy(playerPins = pins) } }
        }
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
                        it.copy(
                            isStarting = false,
                            region = started.region,
                            game = game,
                            isGameOver = game.isFinished,
                            isDailyIntroShown = game.isDaily && game.guesses.isEmpty(),
                        )
                    }
                    persist()
                    // A daily finished on another device (or before the app was closed) whose total never reached the server
                    if (game.isFinished && !started.scoreSubmitted) submitScore(game)
                    if (game.isFinished) loadGameOverExtras(game)
                }
                is DataResult.Error -> _state.update { it.copy(isStarting = false, startError = result.error.toUiText()) }
            }
        }
    }

    /** Another game in the same region with new photos; the daily is played only once per day. */
    private fun restartGame() {
        if (regionId == null || !_state.value.isGameOver) return
        // The save this screen opened with is the game that is over now, it must not be resumed
        savedSnapshot = null
        _state.update { SchneaggguessGameState(region = it.region, mapStyle = it.mapStyle) }
        startGame()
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

    /** Region games only, once the game is there: the daily lives on the server. */
    private fun persist() {
        if (regionId == null || _state.value.game == null) return
        saveSession.persistNow()
    }

    /**
     * A finished game is removed, another region's saved game is replaced (the selector asked before
     * starting this one). Until the game has started, the save found on opening stays.
     */
    private fun snapshotOrNull(): SchneaggguessSnapshot? {
        val game = _state.value.game ?: return savedSnapshot
        return SchneaggguessSnapshot(game, roundTimer.elapsedMillis()).takeUnless { game.isFinished }
    }

    private fun isRoundRunning(): Boolean {
        val state = _state.value
        return state.game != null && state.isPhotoLoaded && state.resultRound == null &&
            !state.isGameOver && !state.isDailyIntroShown
    }

    private fun dismissDailyIntro() {
        _state.update { it.copy(isDailyIntroShown = false) }
        if (isRoundRunning()) roundTimer.resume()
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
        val guessReachedServer = CompletableDeferred<Boolean>()
        resultUploadJob = applicationScope.launchOnMain {
            guessReachedServer.complete(uploadDailyGuess(game))
            if (game.isFinished) gameHighscoreRepository.submitSchneaggguessScore(game)
        }
        val round = game.guesses.lastOrNull()?.round ?: return
        // The server shows the others' guesses only once it has the own one (a waiting guess shows none)
        viewModelScope.launch {
            if (guessReachedServer.await()) loadPlayerGuesses(game, rounds = listOf(round))
        }
    }

    /** True once the server has the daily's latest guess; always false for region games. */
    private suspend fun uploadDailyGuess(game: SchneaggguessGame): Boolean {
        val day = game.dailyDay ?: return false
        val guess = game.guesses.lastOrNull() ?: return false
        val outcome = repository.submitDailyGuess(day, guess)
        return outcome is DataResult.Success && outcome.data == SubmitOutcome.SENT
    }

    /** Without an answer a round simply has no pins of the others. */
    private suspend fun loadPlayerGuesses(game: SchneaggguessGame, rounds: List<Int>) {
        val day = game.dailyDay ?: return
        rounds.forEach { round ->
            repository.getDailyGuesses(day, round).onSuccess { guesses ->
                guessesByRound.update { it + (round to guesses) }
            }
        }
    }

    // The end-of-game map shows the others' guesses of every round (plan decision 68), also those
    // of rounds played before a resume
    private fun loadGameOverExtras(game: SchneaggguessGame) {
        loadDailyRanking(game)
        if (!game.isDaily) {
            loadRegionStanding(game)
            return
        }
        viewModelScope.launch {
            resultUploadJob?.join()
            loadPlayerGuesses(game, rounds = game.guesses.map { it.round })
        }
    }

    // The board keeps only each player's best game, so finding this one there means a new record.
    // Without an answer the end screen just doesn't show a place
    private fun loadRegionStanding(game: SchneaggguessGame) {
        val ownUserId = SessionCache.requireLoggedIn()?.userId ?: return
        viewModelScope.launch {
            resultUploadJob?.join()
            repository.getRegionLeaderboard(game.regionId).onSuccess { entries ->
                val own = entries.find { it.userId == ownUserId } ?: return@onSuccess
                val standing = SchneaggguessStanding(
                    rank = own.rank,
                    bestScore = own.score,
                    isNewRecord = own.score == game.totalPoints.toLong() && own.timeMillis == game.totalTimeMillis,
                )
                // Restart may have begun another game meanwhile
                _state.update { if (it.isGameOver) it.copy(regionStanding = standing) else it }
            }
        }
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
            loadGameOverExtras(game)
            return
        }
        _state.update { it.copy(resultRound = null, isPhotoLoaded = false, photoLoadFailed = false) }
    }
}

/** Players whose user isn't known yet get no pin until the lookup brings them. */
private fun playerPinsOf(
    guessesByRound: Map<Int, List<SchneaggguessPlayerGuess>>,
    players: Map<String, UserIdentity>,
    friendIds: Set<String>,
    game: SchneaggguessGame?,
): Map<Int, List<SchneaggguessPlayerPin>> = guessesByRound.mapValues { (round, guesses) ->
    val actual = game?.photos?.getOrNull(round - 1)?.position ?: return@mapValues emptyList()
    guesses.mapNotNull { guess ->
        val player = players[guess.userId] ?: return@mapNotNull null
        SchneaggguessPlayerPin(
            round = round,
            player = player,
            isFriend = guess.userId in friendIds,
            guess = guess.position,
            actual = actual,
            points = guess.points,
            distanceMeters = distanceMeters(guess.position, actual),
        )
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
