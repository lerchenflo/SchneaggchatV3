package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.LeaderboardPeriod
import org.lerchenflo.schneaggchatv3mp.games.domain.leaderboard
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameScoreSubmitter
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.RodeoEvent
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.RodeoLevel
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.SchneaggRodeoEngine
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.WORLD_HEIGHT_UNITS
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager

class SchneaggRodeoViewModel(
    private val gameHighscoreRepository: GameHighscoreRepository,
    gameSaveRepository: GameSaveRepository,
    private val userRepository: UserRepository,
    private val pictureManager: PictureManager,
    appVersion: AppVersion,
) : ViewModel() {

    /** Desktop has a keyboard: the buttons show their keys. */
    val showKeyHints: Boolean = appVersion.isDesktop()

    private val _state = MutableStateFlow(SchneaggRodeoState())
    val state: StateFlow<SchneaggRodeoState> = _state.asStateFlow()

    /**
     * The world, rebuilt every frame. Kept apart from [state] so the screen can read it in the draw
     * phase only: a frame then redraws the canvas without recomposing the HUD and controls.
     */
    private val _frame = MutableStateFlow(SchneaggRodeoFrame())
    val frame: StateFlow<SchneaggRodeoFrame> = _frame.asStateFlow()

    /** Profile pictures of the friends shown on the track, by user id. */
    private val _people = MutableStateFlow(RodeoPeopleUi())
    val people: StateFlow<RodeoPeopleUi> = _people.asStateFlow()

    private val saveSession = GameSaveSession(
        game = GameId.SCHNEAGG_RODEO,
        serializer = SchneaggRodeoSnapshot.serializer(),
        schemaVersion = SCHNEAGG_RODEO_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )

    private val scoreSubmitter = GameScoreSubmitter(GameId.SCHNEAGG_RODEO, gameHighscoreRepository, viewModelScope)

    /** The screen waits for this before auto-starting a run, so a restored one is never overwritten. */
    val restoreChecked = saveSession.restoreChecked

    private val engine = SchneaggRodeoEngine()

    /** All-time highscores of this game, lowest score first; empty while loading, offline or on failure. */
    private var ghosts: List<RodeoGhostUi> = emptyList()
    private var ghostsJob: Job? = null
    private var peopleJob: Job? = null

    /** The run's first friend riding along, until the pause that tells about them (see [announceFriend]). */
    private var friendToAnnounce: String? = null
    /** Seconds ridden since the last pause. */
    private var sinceResume = RESUME_EASE_SECONDS

    init {
        saveSession.bind(snapshot = ::snapshotOrNull, onRestore = ::restore, onAppBackgrounded = ::pause)
    }

    fun onAction(action: SchneaggRodeoAction) {
        when (action) {
            SchneaggRodeoAction.StartGame -> startGame()
            is SchneaggRodeoAction.OnLevelSelected -> _state.update { it.copy(level = action.level) }
            SchneaggRodeoAction.RestartGame -> {
                // Skipping the ending: the run still counts before the next one starts
                if (_state.value.isEnding) gameOver()
                startGame()
            }
            SchneaggRodeoAction.StopGame -> stopGame()
            SchneaggRodeoAction.TogglePause -> togglePause()
            SchneaggRodeoAction.LeaveGame -> {
                pause()
                saveSession.persistNow()
            }
            is SchneaggRodeoAction.OnFrame -> onFrame(action.frameSeconds)
            is SchneaggRodeoAction.OnWorldSizeChanged -> onWorldSizeChanged(action.widthPx, action.heightPx)
            SchneaggRodeoAction.OnJumpPressed -> ifRiding { engine.jumpPressed() }
            SchneaggRodeoAction.OnJumpReleased -> engine.jumpReleased()
            SchneaggRodeoAction.OnDivePressed -> ifRiding { engine.divePressed() }
            SchneaggRodeoAction.OnDiveReleased -> engine.diveReleased()
            SchneaggRodeoAction.OnLassoClick -> ifRiding { engine.lassoPressed() }
            SchneaggRodeoAction.OnSuperJumpClick -> ifRiding {
                engine.superJumpPressed()
                publish()
            }
            SchneaggRodeoAction.OnRocketClick -> ifRiding {
                engine.rocketPressed()
                publish()
            }
            SchneaggRodeoAction.OnCarriageClick -> ifRiding {
                engine.carriagePressed()
                publish()
            }
        }
    }

    private inline fun ifRiding(block: () -> Unit) {
        val current = _state.value
        if (current.isPlaying && !current.isGameOver && !current.isPaused) block()
    }

    private fun startGame() {
        // Restarting from a paused run: a friend riding along still gets the score
        engine.leaveHorse()
        handleEvents()
        val level = _state.value.level
        engine.reset(RodeoLevel.of(level))
        friendToAnnounce = null
        _state.value = SchneaggRodeoState(level = level, isPlaying = true)
        loadGhosts()
        publish()
    }

    private fun stopGame() {
        // Stopping leaves the horse too: a friend riding along gets the score so far
        engine.leaveHorse()
        handleEvents()
        ghostsJob?.cancel()
        saveSession.clear()
        val level = _state.value.level
        engine.reset(RodeoLevel.of(level))
        ghosts = emptyList()
        engine.ghosts = emptyList()
        _state.value = SchneaggRodeoState(level = level)
        _frame.value = SchneaggRodeoFrame()
    }

    private fun togglePause() {
        val current = _state.value
        if (!current.isPlaying || current.isGameOver) return
        // A finger or key still down when pausing must not keep the jump boosted after resuming
        engine.jumpReleased()
        engine.diveReleased()
        sinceResume = 0f
        // Resuming also dismisses the "friend joined" message
        _state.update { it.copy(isPaused = !it.isPaused, friendJoined = null) }
    }

    private fun onWorldSizeChanged(widthPx: Int, heightPx: Int) {
        val unitPx = heightPx / WORLD_HEIGHT_UNITS
        if (unitPx <= 0f) return
        engine.worldWidth = widthPx / unitPx
        publish()
    }

    private fun onFrame(frameSeconds: Float) {
        val current = _state.value
        if (!current.isPlaying || current.isGameOver || current.isPaused) return
        // Eases in after a pause, so there is time to look before the first jump
        sinceResume += frameSeconds
        val easeIn = RESUME_START_PACE + (1f - RESUME_START_PACE) * (sinceResume / RESUME_EASE_SECONDS).coerceAtMost(1f)
        engine.step(frameSeconds * easeIn)
        handleEvents()
        if (friendToAnnounce != null && engine.isGalloping) announceFriend()
        publish()
        if (engine.isCaught) gameOver()
    }

    /** Acts on what happened in the engine: friends getting on and off the horse. */
    private fun handleEvents() {
        engine.drainEvents().forEach { event ->
            when (event) {
                // Paused for the run's first friend, so the player reads whose highscore the run
                // raises from now on; later friends switch without stopping the run
                is RodeoEvent.FriendJoined -> if (event.first) friendToAnnounce = event.friend.username
                // Fire and forget: the server keeps the friend's best, a lower score changes nothing
                is RodeoEvent.FriendLeft -> scoreSubmitter.submitFriend(
                    difficulty = RODEO_BOARD,
                    friendId = event.friend.userId,
                    score = event.score,
                    timeMillis = event.timeMillis,
                )
            }
        }
    }

    /** Pauses the run to tell who rides along now; waits for the landing, so no jump is cut short. */
    private fun announceFriend() {
        engine.jumpReleased()
        engine.diveReleased()
        _state.update { it.copy(isPaused = true, friendJoined = friendToAnnounce) }
        friendToAnnounce = null
    }

    /** Pushes the engine's current world and numbers to the screen. */
    private fun publish() {
        _frame.value = engine.toFrame()
        val score = engine.score
        _state.update {
            it.copy(
                score = score,
                // Whole seconds are all the HUD shows; finer steps would only recompose it every frame
                runTimeMillis = engine.runTimeSeconds.toLong() * 1000L,
                snailsCaught = engine.snailsCaught,
                superJumpCharges = engine.superJumpCharges,
                superJumpAllowed = engine.superJumpAllowed,
                luckyCharms = engine.luckyCharms,
                isOnFoot = engine.isOnFoot,
                canCatchHorse = engine.canCatchHorse,
                ride = engine.rideKind,
                rocketReady = engine.rocketReady,
                carriageReady = engine.carriageReady,
                vehicleSpeedKmh = engine.vehicleSpeedKmh,
                announcement = engine.announcement,
                mapTitle = engine.mapTitle,
                nextToBeat = ghosts.firstOrNull { ghost -> ghost.score > score },
                isEnding = engine.isEnding,
                horseRestless = engine.horseRestless,
            )
        }
    }

    private fun gameOver() {
        // Pecked once too often by the ravens: a friend riding along gets the final score too
        engine.leaveHorse()
        handleEvents()
        saveSession.clear()
        val finalScore = engine.score.toLong()
        val finalTimeMillis = (engine.runTimeSeconds * 1000f).toLong()
        _state.update {
            it.copy(
                isPlaying = false,
                isGameOver = true,
                isPaused = false,
                isEnding = false,
                runTimeMillis = finalTimeMillis,
            )
        }
        scoreSubmitter.submit(difficulty = RODEO_BOARD, score = finalScore, timeMillis = finalTimeMillis)
    }

    /**
     * Fetches the all-time highscores once per run start, so they can stand on the track as markers
     * (and friends among them come riding along). Any failure (offline, server error) simply leaves
     * the run without markers. Loads the friends shown on the track as well.
     */
    private fun loadGhosts() {
        ghostsJob?.cancel()
        ghosts = emptyList()
        engine.ghosts = emptyList()
        loadPeople()
        ghostsJob = viewModelScope.launch {
            val result = gameHighscoreRepository.getHighscores(
                game = GameId.SCHNEAGG_RODEO,
                difficulty = RODEO_BOARD,
                period = LeaderboardPeriod.ALL_TIME,
            )
            if (result !is DataResult.Success) return@launch
            val ownUserId = SessionCache.requireLoggedIn()?.userId
            val friendIds = userRepository.getFriends("").map { it.id }.toSet()
            ghosts = result.data
                .filter { it.score > 0 }
                .map { entry ->
                    RodeoGhostUi(
                        username = entry.username,
                        score = entry.score,
                        isOwn = entry.userId == ownUserId,
                        userId = entry.userId,
                        isFriend = entry.userId in friendIds,
                    )
                }
                .sortedBy { it.score }
            engine.ghosts = ghosts
            publish()
        }
    }

    /**
     * Profile pictures of all friends, for friends on their own horse or riding along. Read from the
     * local cache only; missing ones fall back to a plain head.
     */
    private fun loadPeople() {
        peopleJob?.cancel()
        peopleJob = viewModelScope.launch {
            val picturePaths = userRepository.getFriends("").associate { it.id to it.profilePictureUrl }
            val pictures = withContext(Dispatchers.IO) {
                picturePaths.mapNotNull { (userId, path) -> loadPicture(path)?.let { userId to it } }.toMap()
            }
            _people.value = RodeoPeopleUi(pictures = pictures)
        }
    }

    private fun loadPicture(storedPicture: String): ImageBitmap? {
        if (storedPicture.isBlank()) return null
        return runCatching {
            SystemFileSystem.source(Path(pictureManager.path(storedPicture))).buffered().use { it.readByteArray() }.decodeToImageBitmap()
        }.getOrNull()
    }

    /** Leaving the screen or backgrounding the app freezes the run. */
    private fun pause() {
        val current = _state.value
        if (current.isPlaying && !current.isGameOver) {
            engine.jumpReleased()
            engine.diveReleased()
            _state.update { it.copy(isPaused = true) }
        }
    }

    /** Null when there is no run worth keeping (not started, already over, or score is 0). */
    private fun snapshotOrNull(): SchneaggRodeoSnapshot? {
        val current = _state.value
        if (!current.isPlaying || current.isGameOver) return null
        if (engine.score == 0) return null
        return engine.toSnapshot()
    }

    /** Brings a saved run back paused; frames only arrive again once the user resumes. */
    private fun restore(save: GameSave<SchneaggRodeoSnapshot>) {
        engine.restore(save.data)
        _state.value = SchneaggRodeoState(level = save.data.level, isPlaying = true, isPaused = true)
        loadGhosts()
        publish()
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }

    private companion object {
        /** After a pause the run speeds up from this share of its pace to full pace. */
        const val RESUME_START_PACE = 0.3f
        const val RESUME_EASE_SECONDS = 1f

        /** All levels share one board: the level is picked inside the game, not by the app-wide difficulty. */
        val RODEO_BOARD = GameId.SCHNEAGG_RODEO.leaderboard.boards.first()
    }
}
