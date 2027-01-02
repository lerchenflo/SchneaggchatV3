package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.sendError
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.datasource.network.socket.notificationNameOf
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveInvite
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyListItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveNotice
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveVisibility
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MAX_INVITE_MESSAGE_LENGTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.isOut
import org.lerchenflo.schneaggchatv3mp.games.domain.live.lastNumber
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRepository
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.DecodedNotification
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NotificationManager
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager

/** The server takes no longer ones. */
private const val MAX_CHAT_TEXT = 200
private const val MISSED_MATCH_SHOWN_MS = 5_000L

/**
 * Lobby list and lobby. Its lifetime is the time the user spends in the live games area: the
 * connection opens with it and closes when it is cleared. The match has its own ViewModel per game.
 */
class LiveGamesViewModel(
    private val invitedLobbyId: String?,
    private val repository: LiveGamesRepository,
    private val schneaggguessRepository: SchneaggguessRepository,
    private val userRepository: UserRepository,
    private val userIdentityRepository: UserIdentityRepository,
    private val errorChannel: ErrorChannel,
    private val navigator: Navigator,
) : ViewModel() {

    private val _state = MutableStateFlow(LiveGamesState(ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()))
    val state = _state.asStateFlow()

    init {
        repository.enter()
        repository.connection.collectInto { connection ->
            // Over a note that another device plays on, nothing of the match may stay open
            copy(
                connection = connection,
                openSheet = openSheet.takeIf { connection.wasConnected },
                isLeaveDialogShown = isLeaveDialogShown && connection.wasConnected,
                isEndPartyDialogShown = isEndPartyDialogShown && connection.wasConnected,
            )
        }
        repository.catalog.collectInto { games -> copy(games = games.filter { it.gameId != null }) }
        repository.online.collectInto { copy(online = it) }
        repository.lobbies.collectInto { copy(lobbies = it) }
        repository.invites.collectInto { copy(invites = it) }
        repository.askedInviteLobbyId.collectInto { copy(isSwitchDialogShown = it != null) }
        repository.chat.collectInto { copy(chat = it, lastReadChatNumber = if (openSheet == LiveSheet.CHAT) it.lastNumber else minOf(lastReadChatNumber, it.lastNumber)) }
        repository.lobby.collectInto { lobby ->
            // The match starts or the lobby is gone: nothing may stay open over it
            val isSameLobby = lobby?.lobbyId == this.lobby?.lobbyId
            val isMatchStarting = lobby?.isBusy == true && this.lobby?.isBusy == false
            copy(
                lobby = lobby,
                hasKickVotes = repository.takesKickVotes,
                separatesOutChat = repository.separatesOutChat,
                openSheet = openSheet.takeIf { isSameLobby && !isMatchStarting && lobby?.isGone != true },
                isLeaveDialogShown = isLeaveDialogShown && isSameLobby && lobby?.phase == LiveLobbyPhase.RUNNING,
                isPartyWinnerShown = isPartyWinnerShown && lobby?.party?.isOver == true,
                isEndPartyDialogShown = isEndPartyDialogShown && lobby?.endsPartyWhenLeftBy(ownUserId) == true,
            )
        }
        repository.match.map { it.isOut(state.value.ownUserId) }.distinctUntilChanged().collectInto { copy(isOwnOut = it) }
        schneaggguessRepository.observeRegions().collectInto { copy(regions = it) }
        userRepository.getFriendsFlow("").collectInto { friends -> copy(friendIds = friends.sortedBy { it.name.lowercase() }.map { it.id }) }
        observeShownUsers()
        observeNotices()
        loadRegions()
        joinInvitedLobby()
        notifyInvitesInLobby()
        removeEndedInviteNotifications()
    }

    fun serverNow(): Long = repository.serverNow()

    fun onAction(action: LiveGamesAction) {
        when (action) {
            LiveGamesAction.OnBackClick -> onBackClick()
            LiveGamesAction.OnRetryClick -> repository.retry()
            is LiveGamesAction.OnSheetOpen -> _state.update { it.copy(openSheet = action.sheet, lastReadChatNumber = if (action.sheet == LiveSheet.CHAT) it.chat.lastNumber else it.lastReadChatNumber, regionSearchQuery = "", inviteMessage = "", friendSearchQuery = "") }
            LiveGamesAction.OnSheetDismiss -> closeSheet()
            is LiveGamesAction.OnHostGame -> hostOnceConnected(action.gameId)
            is LiveGamesAction.OnGamePick -> onGamePick(action.gameWireId)
            is LiveGamesAction.OnLobbyClick -> joinLobby(action.lobby)
            is LiveGamesAction.OnInviteAnswer -> request { answerInvite(action.lobbyId, action.accept) }
            is LiveGamesAction.OnVisibilityChange -> request { setVisibility(action.visibility) }
            is LiveGamesAction.OnSettingChange -> request { setSetting(action.spec, action.value) }
            is LiveGamesAction.OnRegionPick -> onRegionPick(action.regionId)
            is LiveGamesAction.OnRegionSearchChange -> _state.update { it.copy(regionSearchQuery = action.query) }
            is LiveGamesAction.OnProposalAccept -> request { setGame(action.gameWireId) }
            LiveGamesAction.OnProposalWithdraw -> request { proposeGame(null) }
            is LiveGamesAction.OnChatTextChange -> _state.update { it.copy(typedChat = action.text.take(MAX_CHAT_TEXT)) }
            LiveGamesAction.OnChatSend -> sendChat()
            is LiveGamesAction.OnInviteMessageChange -> _state.update {
                it.copy(inviteMessage = action.message.replace('\n', ' ').take(MAX_INVITE_MESSAGE_LENGTH))
            }
            is LiveGamesAction.OnFriendSearchChange -> _state.update { it.copy(friendSearchQuery = action.query) }
            is LiveGamesAction.OnFriendInvite -> {
                val message = _state.value.inviteMessage.trim()
                // The invited friend leaves the list, a search for them would say that nobody has this name
                _state.update { it.copy(friendSearchQuery = "") }
                request { invite(action.userId, message) }
            }
            is LiveGamesAction.OnKickClick -> request { kick(action.userId) }
            is LiveGamesAction.OnKickVote -> request { voteKick(action.userId, vote = action.isFor) }
            is LiveGamesAction.OnTeamPick -> request { setTeam(action.team) }
            is LiveGamesAction.OnRoleChange -> request { setRole(action.role) }
            is LiveGamesAction.OnReadyChange -> onReadyChange(action.isReady)
            LiveGamesAction.OnStartClick -> startMatch()
            LiveGamesAction.OnCancelStartClick -> request { cancelStart() }
            is LiveGamesAction.OnJoinMatch -> request { joinMatch(action.isJoining) }
            LiveGamesAction.OnLeaveConfirm -> {
                _state.update { it.copy(isLeaveDialogShown = false) }
                request { leaveLobby() }
            }
            LiveGamesAction.OnLeaveDismiss -> _state.update { it.copy(isLeaveDialogShown = false) }
            LiveGamesAction.OnPartyWinnerClick -> _state.update { it.copy(isPartyWinnerShown = true) }
            LiveGamesAction.OnEndPartyConfirm -> {
                _state.update { it.copy(isEndPartyDialogShown = false) }
                request { backToLobby() }
            }
            LiveGamesAction.OnEndPartyDismiss -> _state.update { it.copy(isEndPartyDialogShown = false) }
            LiveGamesAction.OnSwitchConfirm -> switchToAskedInvite()
            LiveGamesAction.OnSwitchDismiss -> repository.closeAskedInvite()
        }
    }

    private fun sendChat() {
        val text = state.value.typedChat.trim()
        if (text.isEmpty()) return
        // The game is in sight again at once
        _state.update { it.copy(typedChat = "", openSheet = null) }
        viewModelScope.launch {
            // Back into the field, unless the user is writing something else by now
            if (!repository.sendChat(text)) _state.update { if (it.typedChat.isEmpty()) it.copy(typedChat = text) else it }
        }
    }

    override fun onCleared() {
        super.onCleared()
        repository.leave()
    }

    private fun <T> Flow<T>.collectInto(change: LiveGamesState.(T) -> LiveGamesState) {
        viewModelScope.launch { collect { value -> _state.update { it.change(value) } } }
    }

    /** The answer comes back as a new state or as a notice. */
    private fun request(send: suspend LiveGamesRepository.() -> Unit) {
        viewModelScope.launch { repository.send() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeShownUsers() {
        state.map { it.shownUserIds() }
            .distinctUntilChanged()
            .flatMapLatest { userIdentityRepository.observeUsers(it) }
            .collectInto { copy(users = it) }
    }

    private fun observeNotices() {
        viewModelScope.launch {
            repository.notices.collect { notice ->
                val text = notice.toUiText() ?: return@collect
                // Nothing went wrong there, so no error popup
                if (notice == LiveNotice.MissedMatch) SnackbarManager.showMessage(text.load(), showTime = MISSED_MATCH_SHOWN_MS) else errorChannel.sendError(text)
            }
        }
    }

    /** The user tapped the invite's notification, so it is answered as soon as the server is there. */
    private fun joinInvitedLobby() {
        acceptOnceConnected(invitedLobbyId ?: return)
    }

    /**
     * Joins [lobbyId] as soon as the server is there: right after the way back into the app it often isn't yet.
     * Keywords: accept, invite, join, lobby, wait, connected
     */
    private fun acceptOnceConnected(lobbyId: String) {
        viewModelScope.launch {
            repository.connection.first { it == LiveConnectionState.CONNECTED }
            if (repository.lobby.value?.takeUnless { it.isGone }?.lobbyId != lobbyId) repository.answerInvite(lobbyId, accept = true)
        }
    }

    /**
     * Opens a public lobby for [gameId] as soon as the server is there. The lobby list stays when the server doesn't offer the game.
     * Keywords: host, create, lobby, game, connected, search
     */
    private fun hostOnceConnected(gameId: LiveGameId) = request {
        connection.first { it == LiveConnectionState.CONNECTED }
        val game = catalog.value.find { it.gameId == gameId } ?: return@request
        if (lobby.value == null) createLobby(game.wireId, LiveVisibility.PUBLIC)
    }

    // The server takes the user out of the current lobby, but only if the invite is still valid
    private fun switchToAskedInvite() {
        val lobbyId = repository.askedInviteLobbyId.value ?: return
        repository.closeAskedInvite()
        acceptOnceConnected(lobbyId)
    }

    /** Invites are cards in the lobby list, which a waiting lobby covers. A match is not disturbed. */
    private fun notifyInvitesInLobby() {
        // The server sends open invites again after a reconnect
        val knownInvites = repository.invites.value.toMutableSet()
        viewModelScope.launch {
            repository.invites.collect { invites ->
                val newInvites = invites.filter { knownInvites.add(it) }
                if (repository.lobby.value?.phase == LiveLobbyPhase.LOBBY) newInvites.forEach { showInviteNotification(it) }
            }
        }
    }

    /**
     * Whoever joined another way than by the notification must not find it afterwards.
     * Keywords: remove, notification, game, invite, lobby, joined, declined, expired
     */
    private fun removeEndedInviteNotifications() {
        viewModelScope.launch {
            repository.endedInviteLobbyIds.collect { lobbyId -> NotificationManager.removeGameInvite(lobbyId) }
        }
    }

    private suspend fun showInviteNotification(invite: LiveInvite) {
        NotificationManager.showGameInvite(
            DecodedNotification.GameInvite(
                lobbyId = invite.lobbyId,
                gameId = invite.gameWireId,
                inviterId = invite.fromUserId,
                inviterName = notificationNameOf(invite.fromUserId),
                message = invite.message,
                expiresAt = invite.expiresAt,
            )
        )
    }

    /** Only for the names in the settings; without the list the region shows its id. */
    private fun loadRegions() {
        viewModelScope.launch { schneaggguessRepository.refreshRegions() }
    }

    /** The region is picked from the settings, so they are there again afterwards. */
    private fun closeSheet() = _state.update {
        it.copy(openSheet = if (it.openSheet == LiveSheet.REGION) LiveSheet.SETTINGS else null)
    }

    // A waiting lobby can be joined again, so only a running match asks first. Without a match in sight there is nothing to ask
    private fun onBackClick() {
        val lobby = _state.value.lobby
        when {
            lobby == null || !_state.value.connection.wasConnected -> viewModelScope.launch { navigator.navigateBack() }
            lobby.phase == LiveLobbyPhase.RUNNING -> _state.update { it.copy(isLeaveDialogShown = true) }
            lobby.endsPartyWhenLeftBy(_state.value.ownUserId) -> _state.update { it.copy(isEndPartyDialogShown = true) }
            lobby.shownResultGameId != null -> request { backToLobby() }
            else -> request { leaveLobby() }
        }
    }

    /** Right after a match, ready means the same again: the lobby itself is not open yet. */
    private fun onReadyChange(isReady: Boolean) = request {
        if (_state.value.lobby?.isMatchOver == true) rematch() else setReady(isReady)
    }

    private fun onGamePick(gameWireId: String) {
        when (_state.value.openSheet) {
            LiveSheet.HOST_GAME -> request { createLobby(gameWireId, LiveVisibility.PUBLIC) }
            LiveSheet.CHANGE_GAME -> request { setGame(gameWireId) }
            LiveSheet.PROPOSE_GAME -> request { proposeGame(gameWireId) }
            LiveSheet.INVITE, LiveSheet.SETTINGS, LiveSheet.REGION, LiveSheet.CHAT, LiveSheet.RULES, null -> return
        }
        closeSheet()
    }

    private fun joinLobby(lobby: LiveLobbyListItem) {
        val role = lobby.joinAs ?: return
        // An invite lets the user in whatever the visibility is
        request {
            if (lobby.invited) answerInvite(lobby.lobbyId, accept = true)
            else joinLobby(lobby.lobbyId, asSpectator = role == LiveRole.SPECTATOR)
        }
    }

    private fun onRegionPick(regionId: String) {
        val spec = _state.value.lobbyGame?.settings?.find { it.key == REGION_SETTING } ?: return
        closeSheet()
        request { setSetting(spec, regionId) }
    }

    private fun startMatch() {
        if (!_state.value.canStart) return
        val isPlayer = _state.value.ownMember?.role == LiveRole.PLAYER
        request {
            if (isPlayer) setReady(true)
            start()
        }
    }
}

private fun LiveGamesState.shownUserIds(): Set<String> = buildSet {
    if (ownUserId.isNotEmpty()) add(ownUserId)
    addAll(friendIds)
    addAll(online.friendIds)
    lobbies.forEach { add(it.hostId) }
    invites.forEach { add(it.fromUserId) }
    lobby?.let { current ->
        current.members.forEach { add(it.userId) }
        current.invites.forEach { add(it.userId) }
        current.proposals.forEach { add(it.userId) }
        addAll(current.party?.wins.orEmpty().keys)
    }
}
