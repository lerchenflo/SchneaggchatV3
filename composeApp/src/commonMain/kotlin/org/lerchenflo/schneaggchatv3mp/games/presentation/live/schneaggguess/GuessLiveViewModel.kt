package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggguess

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.PlatformContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPhoto
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRepository
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.loadSchneaggguessPhoto
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager

/** The last round's result stays as long as the others do between two rounds. */
private val LAST_RESULT_DURATION = 12.seconds

/** Schneaggguess with everyone in the lobby. The server runs the match, this only shows and answers it. */
class GuessLiveViewModel(
    private val repository: LiveGamesRepository,
    private val schneaggguessRepository: SchneaggguessRepository,
    private val userIdentityRepository: UserIdentityRepository,
    private val userRepository: UserRepository,
    private val settingsRepository: SettingsRepository,
    private val pictureManager: PictureManager,
    appVersion: AppVersion,
) : ViewModel() {

    val isDesktop: Boolean = appVersion.isDesktop()

    private val _state = MutableStateFlow(GuessLiveState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    private val guessMatch: Flow<GuessMatch?> = repository.match.map { it as? GuessMatch }

    init {
        observeMatch()
        repository.lobby.collectInto { copy(lobby = it) }
        settingsRepository.getMapStyleSettingFlow().collectInto { copy(mapStyle = it) }
        userRepository.getFriendsFlow(searchTerm = "").collectInto { friends -> copy(friendIds = friends.mapTo(mutableSetOf()) { it.id }) }
        observeRegion()
        observePlayers()
        sendPinWhenTimeIsUp()
        showEndAfterLastResult()
    }

    fun serverNow(): Long = repository.serverNow()

    suspend fun loadPhoto(context: PlatformContext, photo: SchneaggguessPhoto): ImageBitmap? =
        pictureManager.loadSchneaggguessPhoto(context, photo)

    fun onAction(action: GuessLiveAction) {
        when (action) {
            GuessLiveAction.OnPhotoLoaded -> _state.update { it.copy(isPhotoLoaded = true, photoLoadFailed = false) }
            GuessLiveAction.OnPhotoLoadFailed -> _state.update { it.copy(isPhotoLoaded = false, photoLoadFailed = true) }
            GuessLiveAction.OnPhotoRetryClick -> _state.update {
                it.copy(photoLoadFailed = false, photoLoadAttempt = it.photoLoadAttempt + 1)
            }
            is GuessLiveAction.OnMapClick -> placePin(action.position)
            GuessLiveAction.OnGuessClick -> viewModelScope.launch { sendPin() }
            GuessLiveAction.OnContinueClick -> continueAfterResult()
            GuessLiveAction.OnPlayAgainClick -> viewModelScope.launch { repository.rematch() }
            GuessLiveAction.OnBackToLobbyClick -> viewModelScope.launch { repository.backToLobby() }
        }
    }

    private fun <T> Flow<T>.collectInto(change: GuessLiveState.(T) -> GuessLiveState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    private fun observeMatch() = guessMatch.collectInto { newMatch ->
        // startsAt tells the first round of a new match from the first round of the last one
        val isNewRound = newMatch?.round?.startsAt != match?.round?.startsAt
        if (isNewRound) {
            copy(
                match = newMatch,
                pendingGuess = null,
                isPhotoLoaded = false,
                photoLoadFailed = false,
                continuedRound = null,
                isEndShown = false,
            )
        } else {
            copy(match = newMatch)
        }
    }

    private fun observeRegion() {
        combine(schneaggguessRepository.observeRegions(), guessMatch.map { it?.regionId }.distinctUntilChanged()) { regions, regionId ->
            regions.find { it.id == regionId }
        }.collectInto { copy(region = it) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observePlayers() {
        repository.lobby.map { lobby -> lobby?.members.orEmpty().map { it.userId }.toSet() }
            .combine(guessMatch.map { it?.standings.orEmpty().map { standing -> standing.userId } }) { members, players -> members + players }
            .distinctUntilChanged()
            .flatMapLatest { userIdentityRepository.observeUsers(it) }
            .collectInto { copy(users = it) }
    }

    /** A placed pin counts even when the player forgot to confirm it. */
    private fun sendPinWhenTimeIsUp() {
        viewModelScope.launch {
            guessMatch.map { it?.takeIf { match -> match.result == null }?.round?.endsAt }
                .distinctUntilChanged()
                .collectLatest { endsAt ->
                    if (endsAt == null) return@collectLatest
                    delay((endsAt - repository.serverNow()).milliseconds)
                    sendPin()
                }
        }
    }

    private fun showEndAfterLastResult() {
        viewModelScope.launch {
            guessMatch.map { it?.end != null }.distinctUntilChanged().collectLatest { isOver ->
                if (!isOver) return@collectLatest
                delay(LAST_RESULT_DURATION)
                _state.update { it.copy(isEndShown = true) }
            }
        }
    }

    // Outside the played region a tap is ignored, the World takes any spot
    private fun placePin(position: LatLong) {
        val state = _state.value
        if (!state.isPlaying || state.myGuess != null || state.region?.acceptsGuessAt(position) != true) return
        _state.update { it.copy(pendingGuess = position) }
    }

    private suspend fun sendPin() {
        val state = _state.value
        val round = state.match?.round ?: return
        val position = state.pendingGuess ?: return
        if (state.canGuess) repository.sendGuess(round.round, position)
    }

    private fun continueAfterResult() {
        val match = _state.value.match ?: return
        val round = match.result?.round ?: return
        if (match.end != null) {
            _state.update { it.copy(isEndShown = true) }
            return
        }
        _state.update { it.copy(continuedRound = round) }
        viewModelScope.launch { repository.continueAfterRound(round) }
    }
}
