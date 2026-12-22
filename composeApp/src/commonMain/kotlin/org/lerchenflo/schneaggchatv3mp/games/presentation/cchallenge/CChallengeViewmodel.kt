package org.lerchenflo.schneaggchatv3mp.games.presentation.cchallenge

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.AppLifecycleManager
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.cchallenge.CChallengeEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.cchallenge.CChallengeGame
import org.lerchenflo.schneaggchatv3mp.games.domain.cchallenge.CChallengeMove
import org.lerchenflo.schneaggchatv3mp.games.domain.cchallenge.CChallengeSnapshot
import org.lerchenflo.schneaggchatv3mp.games.domain.cchallenge.CChallengeStreakRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.cchallenge.C_CHALLENGE_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameScoreSubmitter
import org.lerchenflo.schneaggchatv3mp.games.presentation.PausableGameTimer
import org.lerchenflo.schneaggchatv3mp.utilities.format.today
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_daily_reset

class CChallengeViewmodel(
    gameHighscoreRepository: GameHighscoreRepository,
    private val streakRepository: CChallengeStreakRepository,
    gameSaveRepository: GameSaveRepository,
) : ViewModel() {

    private val engine = CChallengeEngine()

    private val _state = MutableStateFlow(CChallengeState(game = engine.newGame(today().toEpochDays())))
    val state = _state.asStateFlow()

    private val saveSession = GameSaveSession(
        game = GameId.C_CHALLENGE,
        serializer = CChallengeSnapshot.serializer(),
        schemaVersion = C_CHALLENGE_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )
    /** The screen waits for this before showing the start overlay, so a restored run is never overwritten. */
    val restoreChecked = saveSession.restoreChecked

    private val scoreSubmitter = GameScoreSubmitter(GameId.C_CHALLENGE, gameHighscoreRepository, viewModelScope)

    // The clock stands still while the app is in the background
    private var inBackground = false

    private val timer = PausableGameTimer(
        scope = viewModelScope,
        tickMillis = 200L,
        isPaused = { inBackground },
        onTick = { elapsed -> _state.update { it.copy(elapsedMillis = elapsed) } },
    )

    init {
        saveSession.bind(
            snapshot = ::snapshotOrNull,
            onRestore = ::restore,
            onAppBackgrounded = { inBackground = true },
        )
        viewModelScope.launch {
            AppLifecycleManager.appResumedEvent.collect {
                inBackground = false
                // Coming back from the background may be on a new day
                checkDayChanged()
            }
        }
        refreshStreak()
    }

    fun onAction(action: CChallengeAction) {
        when (action) {
            is CChallengeAction.Play -> play(action.move)
            CChallengeAction.Leave -> saveSession.persistNow()
            CChallengeAction.CheckDayChanged -> checkDayChanged()
        }
    }

    private fun play(move: CChallengeMove) {
        val before = _state.value.game
        val after = engine.apply(before, move)
        if (after == before) return
        _state.update { it.copy(game = after) }
        when {
            engine.isOver(after) -> finish(after)
            after.isStarted && !before.isStarted -> {
                timer.start()
                saveSession.persistNow()
            }
            after.triesUsed != before.triesUsed -> saveSession.persistNow()
        }
    }

    private fun finish(game: CChallengeGame) {
        timer.stop()
        val elapsedMillis = timer.elapsedNow()
        _state.update { it.copy(elapsedMillis = elapsedMillis) }
        // Daily game: keep today's result so coming back shows it instead of new tries
        saveSession.persistNow()

        viewModelScope.launch {
            streakRepository.recordResult(game.epochDay, solved = game.solved)
            loadStreak()
        }
        if (game.solved) scoreSubmitter.submit(GameDifficulty.MEDIUM, engine.score(game), elapsedMillis)
    }

    /** The daily challenge changed underneath a run that is still on screen: swap in today's. */
    private fun checkDayChanged() {
        val today = today().toEpochDays()
        val current = _state.value
        if (current.game.epochDay == today) return
        timer.stop()
        saveSession.clear()
        _state.value = CChallengeState(game = engine.newGame(today), streak = current.streak)
        refreshStreak()
        if (current.game.isStarted) {
            viewModelScope.launch { SnackbarManager.showMessage(getString(Res.string.games_daily_reset)) }
        }
    }

    private fun refreshStreak() {
        viewModelScope.launch { loadStreak() }
    }

    private suspend fun loadStreak() {
        val streak = streakRepository.load(today().toEpochDays())
        _state.update { it.copy(streak = streak) }
    }

    /** Null before the challenge was started; finished runs are kept so today's result stays visible. */
    private fun snapshotOrNull(): CChallengeSnapshot? {
        val current = _state.value
        val game = current.game
        if (!game.isStarted && !game.isFinished) return null
        return CChallengeSnapshot(
            isFinished = game.isFinished,
            solved = game.solved,
            triesUsed = game.triesUsed,
            wrongPicks = game.wrongPicks,
            orderPicked = game.orderPicked,
            orderCorrectCount = game.orderCorrectCount,
            elapsedMillis = current.elapsedMillis,
            score = game.score,
        )
    }

    private fun restore(save: GameSave<CChallengeSnapshot>) {
        val game = engine.restore(save.epochDay, save.data)
        _state.update { it.copy(game = game, elapsedMillis = save.data.elapsedMillis) }
        if (game.isStarted) timer.start(fromElapsedMillis = save.data.elapsedMillis)
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }
}
