package org.lerchenflo.schneaggchatv3mp.games.presentation.morse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficultyRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.morse.MORSE_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.morse.MorseChallenge
import org.lerchenflo.schneaggchatv3mp.games.domain.morse.MorseEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.morse.MorseGame
import org.lerchenflo.schneaggchatv3mp.games.domain.morse.MorseMove
import org.lerchenflo.schneaggchatv3mp.games.domain.morse.MorseSnapshot
import org.lerchenflo.schneaggchatv3mp.games.presentation.CommonGameAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameScoreSubmitter
import org.lerchenflo.schneaggchatv3mp.games.presentation.PausableGameTimer
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.utilities.device.LanguageService
import org.lerchenflo.schneaggchatv3mp.utilities.media.AudioManager
import kotlin.time.Duration.Companion.milliseconds

private const val INVALID_CLEAR_DELAY_MS = 350L
private const val TICK_MS = 50L

class MorseViewModel(
    gameHighscoreRepository: GameHighscoreRepository,
    private val languageService: LanguageService,
    gameSaveRepository: GameSaveRepository,
    private val gameDifficultyRepository: GameDifficultyRepository,
    private val audioManager: AudioManager,
) : ViewModel() {

    private val engine = MorseEngine()

    private val _state = MutableStateFlow(MorseState())
    val state: StateFlow<MorseState> = _state.asStateFlow()

    private val game: MorseGame get() = _state.value.game

    private val saveSession = GameSaveSession(
        game = GameId.MORSE,
        serializer = MorseSnapshot.serializer(),
        schemaVersion = MORSE_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )
    /** The screen waits for this before showing the start overlay, so a restored run is never hidden. */
    val restoreChecked = saveSession.restoreChecked

    private val scoreSubmitter = GameScoreSubmitter(GameId.MORSE, gameHighscoreRepository, viewModelScope)

    private val timer = PausableGameTimer(
        scope = viewModelScope,
        tickMillis = TICK_MS,
        isPaused = { game.challenge?.isPaused == true },
        onTick = ::onTick,
    )

    private var autoCommitJob: Job? = null

    /** Word list language of the next challenge. */
    private var appLanguage = LanguageSetting.ENGLISH

    init {
        viewModelScope.launch {
            appLanguage = languageService.getAppLanguage()
            saveSession.bind(
                snapshot = ::snapshotOrNull,
                onRestore = ::restore,
                onAppBackgrounded = ::pause,
                difficulty = { game.challenge?.difficulty ?: GameDifficulty.MEDIUM },
            )
        }
    }

    fun onAction(action: MorseAction) {
        when (action) {
            is MorseAction.Common -> onCommonAction(action.action)
            MorseAction.PrepareTone -> audioManager.prepareBeep()
            MorseAction.KeyDown -> audioManager.startBeep()
            MorseAction.KeyUp -> audioManager.stopBeep()
            is MorseAction.KeyPressed -> onKeyPressed(action.heldMillis)
            MorseAction.ClearCode -> {
                autoCommitJob?.cancel()
                applyMove(MorseMove.Clear)
            }
        }
    }

    private fun onCommonAction(action: CommonGameAction) {
        when (action) {
            CommonGameAction.Start, CommonGameAction.Restart -> startChallenge()
            CommonGameAction.Stop -> exitChallenge()
            CommonGameAction.TogglePause -> togglePause()
            CommonGameAction.Leave -> leave()
        }
    }

    private fun startChallenge() {
        autoCommitJob?.cancel()
        setGame(engine.startChallenge(game, gameDifficultyRepository.selected.value, appLanguage))
        timer.start()
    }

    private fun exitChallenge() {
        autoCommitJob?.cancel()
        timer.stop()
        saveSession.clear()
        setGame(engine.exitChallenge(game))
    }

    private fun togglePause() {
        autoCommitJob?.cancel()
        audioManager.stopBeep()
        applyMove(MorseMove.TogglePause)
    }

    private fun pause() {
        audioManager.stopBeep()
        if (game.challenge?.isPaused == false) togglePause()
    }

    private fun leave() {
        audioManager.releaseBeep()
        pause()
        saveSession.persistNow()
    }

    private fun onKeyPressed(heldMillis: Long) {
        autoCommitJob?.cancel()
        val before = game
        val after = applyMove(MorseMove.Key(heldMillis))
        if (after === before) return
        if (after.invalid) hideInvalidLater()
        if (after.currentChar != null) commitLater()
    }

    private fun hideInvalidLater() {
        viewModelScope.launch {
            delay(INVALID_CLEAR_DELAY_MS.milliseconds)
            setGame(game.copy(invalid = false))
        }
    }

    private fun commitLater() {
        autoCommitJob = viewModelScope.launch {
            delay(engine.autoCommitDelayMs(game, gameDifficultyRepository.selected.value).milliseconds)
            if (applyMove(MorseMove.Commit).invalid) hideInvalidLater()
        }
    }

    private fun onTick(elapsedMillis: Long) {
        val challenge = game.challenge ?: return
        if (challenge.isGameOver) return
        // A late tick never costs the player more than one tick of the time per character
        val delta = (elapsedMillis - challenge.elapsedMillis).coerceIn(0L, TICK_MS)
        val ticked = engine.tick(game, delta)
        setGame(ticked.copy(challenge = ticked.challenge?.copy(elapsedMillis = elapsedMillis)))
        if (engine.isOver(game)) finishChallenge()
    }

    private fun applyMove(move: MorseMove): MorseGame {
        val before = game
        val after = engine.apply(before, move)
        setGame(after)
        if (engine.isOver(after) && !engine.isOver(before)) finishChallenge()
        return after
    }

    private fun setGame(game: MorseGame) = _state.update { it.copy(game = game) }

    private fun finishChallenge() {
        val challenge = game.challenge ?: return
        timer.stop()
        saveSession.clear()
        scoreSubmitter.submit(
            difficulty = challenge.difficulty,
            score = engine.score(game),
            timeMillis = timer.elapsedNow(),
        )
    }

    /** Null when there is no challenge worth keeping (none running, already over, or score is 0). */
    private fun snapshotOrNull(): MorseSnapshot? {
        val challenge = game.challenge ?: return null
        if (challenge.isGameOver || challenge.score == 0) return null
        return MorseSnapshot(
            targetText = challenge.targetText,
            currentIndex = challenge.currentIndex,
            errors = challenge.errors,
            score = challenge.score,
            elapsedMillis = challenge.elapsedMillis,
            charTimeLimitMs = challenge.charTimeLimitMs,
            charTimeRemainingMs = challenge.charTimeRemainingMs,
            language = challenge.language,
        )
    }

    /** Brings a saved challenge back paused; the clock waits until the user resumes. */
    private fun restore(save: GameSave<MorseSnapshot>) {
        val data = save.data
        autoCommitJob?.cancel()
        setGame(
            MorseGame(
                challenge = MorseChallenge(
                    targetText = data.targetText,
                    difficulty = save.difficulty,
                    language = data.language,
                    charTimeLimitMs = data.charTimeLimitMs,
                    charTimeRemainingMs = data.charTimeRemainingMs,
                    currentIndex = data.currentIndex,
                    errors = data.errors,
                    score = data.score,
                    isPaused = true,
                    elapsedMillis = data.elapsedMillis,
                )
            )
        )
        timer.start(fromElapsedMillis = data.elapsedMillis)
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }
}
