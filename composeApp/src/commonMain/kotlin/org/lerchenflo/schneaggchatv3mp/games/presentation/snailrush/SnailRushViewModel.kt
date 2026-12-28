package org.lerchenflo.schneaggchatv3mp.games.presentation.snailrush

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.SoloMatch
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameScoreSubmitter
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.RunnerLiveAction
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

private val ANSWER_INTERVAL = 16.milliseconds

/** The fall is seen before the result covers it. */
private val FALL = 1_300.milliseconds
private const val COUNTDOWN_AFTER_PAUSE_MILLIS = 3_000L

/** Snail Rush alone and without a connection: a [RunnerRace] whose moves a [SoloMatch] answers instead of the server. */
class SnailRushViewModel(
    highscores: GameHighscoreRepository,
    identities: UserIdentityRepository,
    appVersion: AppVersion,
) : ViewModel() {

    val isDesktop: Boolean = appVersion.isDesktop()

    private val ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()
    private val _state = MutableStateFlow(SnailRushState(ownUserId = ownUserId))
    val state = _state.asStateFlow()

    private val scores = GameScoreSubmitter(GameId.SNAIL_RUSH, highscores, viewModelScope)
    private val openedAt = TimeSource.Monotonic.markNow()
    private var clock = RunClock()
    private var solo: SoloMatch? = null
    private var startJob: Job? = null
    private var resumeJob: Job? = null

    init {
        viewModelScope.launch { identities.observeUser(ownUserId).collect { own -> _state.update { it.copy(users = mapOf(ownUserId to own)) } } }
        viewModelScope.launch {
            while (true) {
                delay(ANSWER_INTERVAL)
                answerMoves()
            }
        }
    }

    /**
     * Milliseconds of the current run with its countdown. Stands still in a pause.
     * Keywords: time, clock, now, run, pause
     */
    fun runTime(): Long = clock.now

    /**
     * Milliseconds since the screen was opened, also in a pause.
     * Keywords: time, uptime, clock, countdown
     */
    fun uptime(): Long = openedAt.elapsedNow().inWholeMilliseconds

    /**
     * Whether [runTime] stands still.
     * Keywords: pause, stopped, clock, standing
     */
    fun isStanding(): Boolean = !clock.isRunning

    fun onAction(action: SnailRushAction) {
        when (action) {
            SnailRushAction.OnStart -> start()
            SnailRushAction.OnSceneShown -> if (!_state.value.isPaused) clock.goOn()
            SnailRushAction.OnPause -> pause()
            SnailRushAction.OnResume -> resume()
            is SnailRushAction.OnSteer -> steer(action.move)
        }
    }

    /**
     * A new run. Its clock waits for [SnailRushAction.OnSceneShown]. The first track takes a moment to build, so not on the main thread.
     * Keywords: start, restart, new run, begin
     */
    private fun start() {
        if (startJob?.isActive == true) return
        startJob = viewModelScope.launch {
            val next = withContext(Dispatchers.Default) { SoloMatch(ownUserId) }
            resumeJob?.cancel()
            solo = next
            clock = RunClock()
            _state.update {
                it.copy(race = RunnerRace(next.match, ownUserId, serverNow = 0, send = next::hear), match = next.match, isPaused = false, goesOnAt = null, result = null)
            }
        }
    }

    private fun steer(move: RunnerLiveAction) {
        val race = _state.value.race?.takeIf { clock.isRunning } ?: return
        when (move) {
            is RunnerLiveAction.OnChangeLane -> race.changeLane(move.side)
            RunnerLiveAction.OnJump -> race.jump()
            RunnerLiveAction.OnDuck -> race.duck()
            // There is nobody to push, to throw at or to watch
            else -> Unit
        }
    }

    /**
     * Also in the countdown after another pause.
     * Keywords: pause, stop, background, clock
     */
    private fun pause() {
        if (!_state.value.isRunning) return
        resumeJob?.cancel()
        clock.stop()
        _state.update { it.copy(isPaused = true, goesOnAt = null) }
    }

    /**
     * Goes on after a short countdown, so the fingers are back in time.
     * Keywords: resume, continue, countdown, pause
     */
    private fun resume() {
        if (!_state.value.isPaused) return
        _state.update { it.copy(isPaused = false, goesOnAt = uptime() + COUNTDOWN_AFTER_PAUSE_MILLIS) }
        resumeJob = viewModelScope.launch {
            delay(COUNTDOWN_AFTER_PAUSE_MILLIS)
            clock.goOn()
        }
    }

    /**
     * What the race sent since the last time is answered here, and the track goes on.
     * Keywords: answer, moves, tick, match, crash
     */
    private fun answerMoves() {
        val race = _state.value.race ?: return
        val next = solo?.takeIf { clock.isRunning }?.goOn(runTime()) ?: return
        if (next === race.match) return
        val wasRunning = _state.value.isRunning
        race.follow(next)
        _state.update { it.copy(match = next) }
        if (wasRunning && !_state.value.isRunning) finish(race)
    }

    /**
     * Sends the score of the run that just ended and shows it after the fall.
     * Keywords: end, finish, score, submit, highscore, game over
     */
    private fun finish(race: RunnerRace) {
        val own = race.own ?: return
        val result = SnailRushResult(score = race.pointsOf(own).toLong(), timeMillis = own.outAt ?: 0)
        scores.submit(GameDifficulty.MEDIUM, result.score, result.timeMillis)
        viewModelScope.launch {
            delay(FALL)
            clock.stop()
            _state.update { it.copy(result = result) }
        }
    }
}

/** The time of one run, begins at 0 and stands still until [goOn]. */
private class RunClock {
    private var passed = 0L
    private var runningSince: TimeMark? = null

    val isRunning: Boolean get() = runningSince != null

    /** In milliseconds. */
    val now: Long get() = passed + (runningSince?.elapsedNow()?.inWholeMilliseconds ?: 0)

    /**
     * Does nothing when it already runs.
     * Keywords: clock, start, resume, run
     */
    fun goOn() {
        if (runningSince == null) runningSince = TimeSource.Monotonic.markNow()
    }

    /**
     * Keeps the time that has passed.
     * Keywords: clock, stop, pause
     */
    fun stop() {
        passed = now
        runningSince = null
    }
}
