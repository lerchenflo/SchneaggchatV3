package org.lerchenflo.schneaggchatv3mp.games.presentation.live.rodeo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoMove
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.observePlayers
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.RodeoPeopleUi
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoAction
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoFrame
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.HORSE_X
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.WORLD_HEIGHT_UNITS
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.loadRodeoPictures
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import kotlin.time.Duration.Companion.milliseconds

private val REPORT_INTERVAL = 200.milliseconds
private val RETRY_INTERVAL = 500.milliseconds
/** The server believes in a new flock only every so often. */
private const val MIN_MILLIS_PER_FLOCK = 2_500L
/** Later than this after the start a run that is not there any more can't be begun again. */
private const val LATE_START_MILLIS = 3_000L
private const val UNITS_PER_METER = 10

/** The own run happens here with the engine of the solo game; the server passes on where the others are and who sends ravens. */
class RodeoLiveViewModel(
    private val repository: LiveGamesRepository,
    userIdentityRepository: UserIdentityRepository,
    private val pictureManager: PictureManager,
    appVersion: AppVersion,
) : ViewModel() {

    /** Desktop has a keyboard: the buttons show their keys. */
    val showKeyHints: Boolean = appVersion.isDesktop()

    private val _state = MutableStateFlow(RodeoLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    /** Apart from [state], so a frame only redraws the canvas. */
    private val _frame = MutableStateFlow(SchneaggRodeoFrame())
    val frame: StateFlow<SchneaggRodeoFrame> = _frame.asStateFlow()

    private val _people = MutableStateFlow(RodeoPeopleUi())
    val people: StateFlow<RodeoPeopleUi> = _people.asStateFlow()

    private var run: OnlineRodeoRun? = null
    private var others = RodeoRiderTracks()
    private var worldWidth = 0f
    private var flocksReported = 0
    private var isFallReported = false
    /** Has to arrive, in this order, also after a lost connection. */
    private val importantMoves = Channel<QueuedMove>(Channel.UNLIMITED)

    private class QueuedMove(val matchStartsAt: Long, val move: RodeoMove, val notBefore: Long = 0L)

    init {
        viewModelScope.launch { repository.lobby.collect { lobby -> _state.update { it.copy(lobby = lobby) } } }
        viewModelScope.launch { repository.match.map { it as? RodeoMatch }.collect(::onMatch) }
        viewModelScope.launch {
            repository.observePlayers(userIdentityRepository) { match -> (match as? RodeoMatch)?.let { it.riders.map { rider -> rider.userId } + it.end?.standings.orEmpty().map { line -> line.userId } }.orEmpty().distinct() }
                .collect { users -> _state.update { it.copy(users = users) } }
        }
        viewModelScope.launch { loadPictures() }
        viewModelScope.launch { for (queued in importantMoves) sendUntilTaken(queued) }
        viewModelScope.launch { reportRide() }
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: RodeoLiveAction) {
        when (action) {
            is RodeoLiveAction.OnRide -> onRide(action.action)
            is RodeoLiveAction.OnSendRavensClick ->
                if (_state.value.canSendRavens) viewModelScope.launch { repository.play(RodeoMove.SendRavens(action.targetId)) }
            RodeoLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            RodeoLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun onMatch(match: RodeoMatch?) {
        val before = _state.value.match
        _state.update { it.copy(match = match) }
        if (match == null) return
        if (match.startsAt != before?.startsAt) beginRun(match)
        others.update(match.riders.filter { it.userId != _state.value.ownUserId })
        receiveAttacks(match)
    }

    private fun beginRun(match: RodeoMatch) {
        val ownRider = match.rider(_state.value.ownUserId)
        others = RodeoRiderTracks()
        run = null
        flocksReported = 0
        isFallReported = false
        if (ownRider != null && !ownRider.isOut && match.end == null) {
            if (serverNow() < match.startsAt + LATE_START_MILLIS) {
                run = OnlineRodeoRun(match.level).also { it.worldWidth = worldWidth }
            } else {
                // The app was closed in the meantime and the run is gone with it
                enqueue(RodeoMove.FallOut(score = ownRider.score, seconds = 0))
            }
        }
        _state.update { it.copy(run = null, incoming = null) }
        publish()
    }

    private fun receiveAttacks(match: RodeoMatch) {
        val run = run ?: return
        val ownDistance = run.distance
        match.pending.forEach { attack ->
            when {
                // The server has not heard of it, the connection was lost
                run.hasStruck(attack.id) -> enqueue(RodeoMove.Struck(attack.id))
                else -> run.receive(attack, isFromAhead = (match.rider(attack.fromId)?.distance ?: 0) > ownDistance)
            }
        }
    }

    private fun onRide(action: SchneaggRodeoAction) {
        when (action) {
            is SchneaggRodeoAction.OnFrame -> onFrame(action.frameSeconds)
            is SchneaggRodeoAction.OnWorldSizeChanged -> onWorldSizeChanged(action.widthPx, action.heightPx)
            else -> if (isMatchRunning()) run?.steer(action)
        }
    }

    private fun onWorldSizeChanged(widthPx: Int, heightPx: Int) {
        val unitPx = heightPx / WORLD_HEIGHT_UNITS
        if (unitPx <= 0f) return
        worldWidth = widthPx / unitPx
        run?.worldWidth = worldWidth
        _state.update { it.copy(sightMeters = ((worldWidth - HORSE_X) / UNITS_PER_METER).toInt()) }
        publish()
    }

    private fun isMatchRunning(): Boolean {
        val match = _state.value.match ?: return false
        return match.end == null && serverNow() >= match.startsAt
    }

    private fun onFrame(frameSeconds: Float) {
        val run = run ?: return
        if (!isMatchRunning() || run.isOver) return
        others.step(frameSeconds)
        run.step(frameSeconds).forEach { enqueue(RodeoMove.Struck(it.id)) }
        reportFlocks(run)
        if (run.isLost && !isFallReported) {
            isFallReported = true
            enqueue(run.fallOut())
        }
        publish()
    }

    private fun reportFlocks(run: OnlineRodeoRun) {
        val match = _state.value.match ?: return
        if (!match.isAttackOn) return
        while (flocksReported < run.flocksEarned) {
            flocksReported++
            enqueue(RodeoMove.EarnCharge(flocksReported), notBefore = match.startsAt + flocksReported * MIN_MILLIS_PER_FLOCK)
        }
    }

    private fun publish() {
        val run = run ?: return
        val users = _state.value.users
        _frame.value = run.frame(others) { userId -> (users[userId]?.name as? UserIdentityName.Known)?.name }
        _state.update { it.copy(run = run.state(), incoming = run.nextAttack) }
    }

    private fun enqueue(move: RodeoMove, notBefore: Long = 0L) {
        importantMoves.trySend(QueuedMove(_state.value.match?.startsAt ?: return, move, notBefore))
    }

    private suspend fun sendUntilTaken(queued: QueuedMove) {
        delay(queued.notBefore - serverNow())
        while (_state.value.match?.let { it.startsAt == queued.matchStartsAt && it.end == null } == true) {
            if (repository.play(queued.move)) return
            delay(RETRY_INTERVAL)
        }
    }

    private suspend fun reportRide() {
        while (true) {
            delay(REPORT_INTERVAL)
            val run = run ?: continue
            if (isMatchRunning() && !run.isLost) repository.play(run.report())
        }
    }

    /** From the local cache only; without one the rider gets a plain head. */
    private suspend fun loadPictures() {
        _state.map { state -> state.users.mapValues { it.value.profilePictureUrl } }.distinctUntilChanged().collectLatest { paths ->
            _people.value = RodeoPeopleUi(pictures = pictureManager.loadRodeoPictures(paths))
        }
    }
}
