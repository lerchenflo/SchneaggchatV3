package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.games.data.remote.GameRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallBattle
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlockfallMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoardMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomChoice
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomGridMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ChessMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessPin
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPose
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoUseExtra
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveChatMessage
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameInfo
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveInvite
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyListItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveNotice
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveOnline
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveOverview
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveSettingSpec
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveVisibility
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddOneOutRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddOneOutTap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SnailMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeAnswer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerDrop
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoWroteItMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRaceGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WordleRaceMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziLiveMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.lastNumber
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import kotlin.concurrent.Volatile

private const val MAX_CHAT_MESSAGES = 100
private const val REASON_KICKED = "KICKED"
private const val REASON_CLOSED = "CLOSED"

private const val VOTE_KICKED = "KICKED"
private const val VOTE_EXPIRED = "EXPIRED"

private const val ERROR_BAD_GUESS = "BAD_GUESS"
private const val ERROR_BAD_LOCK = "BAD_LOCK"
private const val ERROR_NOT_MEMBER = "NOT_MEMBER"

/** The user asked for a lobby with [gameWireId] while they were in [lobbyBefore]. */
private class GameRequest(private val gameWireId: String, private val lobbyBefore: LiveLobby?) {
    fun isAnsweredBy(lobby: LiveLobby): Boolean =
        lobby.gameWireId == gameWireId && (lobby.lobbyId != lobbyBefore?.lobbyId || lobby.version > lobbyBefore.version)
}

/** [LiveGamesRepository] on top of the [LiveGameSocket]; only the settings the user chose are stored on the device. */
class SocketLiveGamesRepository(
    private val socket: LiveGameSocket,
    private val remote: GameRemoteDataSource,
    private val logger: Logger,
    gameSaves: GameSaveRepository,
) : LiveGamesRepository {

    private val chosenSettings = ChosenSettingsStore(gameSaves)

    override val connection: StateFlow<LiveConnectionState> = socket.state

    private val _catalog = MutableStateFlow<List<LiveGameInfo>>(emptyList())
    override val catalog = _catalog.asStateFlow()

    private val _online = MutableStateFlow(LiveOnline())
    override val online = _online.asStateFlow()

    private val _lobbies = MutableStateFlow<List<LiveLobbyListItem>>(emptyList())
    override val lobbies = _lobbies.asStateFlow()

    private val _invites = MutableStateFlow<List<LiveInvite>>(emptyList())
    override val invites = _invites.asStateFlow()

    private val _endedInviteLobbyIds = MutableSharedFlow<String>(extraBufferCapacity = 16, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val endedInviteLobbyIds: Flow<String> = _endedInviteLobbyIds.asSharedFlow()

    private val _askedInviteLobbyId = MutableStateFlow<String?>(null)
    override val askedInviteLobbyId = _askedInviteLobbyId.asStateFlow()

    private val _lobby = MutableStateFlow<LiveLobby?>(null)
    override val lobby = _lobby.asStateFlow()

    private val _chat = MutableStateFlow<List<LiveChatMessage>>(emptyList())
    override val chat = _chat.asStateFlow()

    private val _match = MutableStateFlow<LiveMatch?>(null)
    override val match = _match.asStateFlow()

    private val _notices = Channel<LiveNotice>(capacity = 16, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val notices: Flow<LiveNotice> = merge(_notices.receiveAsFlow(), socket.silences.map { LiveNotice.NoAnswer })

    private val _refusals = MutableSharedFlow<Unit>(extraBufferCapacity = 16, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val refusals: Flow<Unit> = _refusals.asSharedFlow()

    /** Screens of the area on the back stack: leaving and coming back quickly overlaps the two. */
    private var openScreens = 0

    private var serverFeatures: Set<String> = emptySet()
    override val takesSnailPosition: Boolean get() = FEATURE_STEER_POSITION in serverFeatures
    override val takesKickVotes: Boolean get() = FEATURE_VOTE_KICK in serverFeatures
    override val takesLooks: Boolean get() = FEATURE_LOOK in serverFeatures
    override val separatesOutChat: Boolean get() = FEATURE_OUT_CHAT in serverFeatures

    /** The first lobby after a (re)connect counts whatever its version is. */
    private var isLobbyOutdated = false

    /** Until the server confirms it, what it still sends about this lobby must not bring the user back in. */
    @Volatile
    private var leftLobbyId: String? = null

    /** Not answered yet. */
    @Volatile
    private var gameRequest: GameRequest? = null

    /** The user was taken out of a waiting lobby while the app was away and asked to get back in. Not answered yet. */
    @Volatile
    private var isRejoining = false

    override suspend fun loadOverview(): LiveOverview? = when (val response = remote.getLiveOverview()) {
        is DataResult.Success -> LiveOverview(playersOnline = response.data.playersOnline, openLobbies = response.data.openLobbies)
        is DataResult.Error -> null
    }

    override fun enter() {
        openScreens++
        if (openScreens == 1) socket.open(isInLobby = _lobby.map { it?.isGone == false }, onServerRestart = ::onServerRestart, onFrame = ::onFrame)
    }

    override fun leave() {
        openScreens--
        if (openScreens > 0) return
        // Without it the seat would block the others until the server gives up on it
        socket.close(lastFrame = LiveClientFrame.LeaveLobby.takeIf { _lobby.value?.isGone == false })
        _online.value = LiveOnline()
        _lobbies.value = emptyList()
        _invites.value = emptyList()
        _askedInviteLobbyId.value = null
        gameRequest = null
        _lobby.value = null
        _match.value = null
    }

    override fun openInvite(lobbyId: String): Boolean {
        val currentLobby = _lobby.value?.takeUnless { it.isGone } ?: return false
        if (currentLobby.lobbyId != lobbyId) _askedInviteLobbyId.value = lobbyId
        return true
    }

    override fun closeAskedInvite() {
        _askedInviteLobbyId.value = null
    }

    override fun retry() = socket.retry()

    override fun serverNow(): Long = socket.clock.now()

    override val pingMillis: StateFlow<Int?> get() = socket.clock.pingMillis

    // ─── Frames from the server ───────────────────────────────────────────────

    private suspend fun onFrame(frame: LiveServerFrame) {
        when (frame) {
            is LiveServerFrame.Welcome -> onWelcome(frame)
            is LiveServerFrame.Online -> _online.value = LiveOnline(frame.friendIds.toSet(), frame.total)
            is LiveServerFrame.Lobbies -> _lobbies.value = frame.items.map { it.toListItem() }
            is LiveServerFrame.Lobby -> onLobby(frame)
            is LiveServerFrame.LobbyLeft -> onLobbyLeft(frame)
            is LiveServerFrame.Invite -> _invites.update { invites ->
                invites.filterNot { it.lobbyId == frame.lobbyId } + frame.toInvite()
            }
            is LiveServerFrame.InviteGone -> endInvite(frame.lobbyId)
            is LiveServerFrame.Game -> if (frame.lobbyId == _lobby.value?.lobbyId) onGameFrame(frame.payload)
            is LiveServerFrame.Chat -> if (frame.lobbyId == _lobby.value?.lobbyId) {
                _chat.update { (it + LiveChatMessage(frame.userId, frame.text, number = it.lastNumber + 1, isOutOnly = frame.outOnly)).takeLast(MAX_CHAT_MESSAGES) }
            }
            is LiveServerFrame.KickVoteEnded -> if (frame.lobbyId == _lobby.value?.lobbyId) onKickVoteEnded(frame)
            is LiveServerFrame.Error -> onError(frame)
            // The socket keeps the clock itself
            is LiveServerFrame.Time -> Unit
        }
    }

    private suspend fun onWelcome(frame: LiveServerFrame.Welcome) {
        serverFeatures = frame.features
        _catalog.value = frame.games.map { it.toGameInfo() }
        // The server sends the ones still open again
        _invites.value = emptyList()
        isLobbyOutdated = true
        isRejoining = false
        leftLobbyId = leftLobbyId.takeIf { it == frame.lobbyId }
        if (leftLobbyId != null) socket.send(LiveClientFrame.LeaveLobby)
        val lobbyBefore = _lobby.value ?: return
        if (frame.lobbyId != lobbyBefore.lobbyId) onTakenOut(lobbyBefore, hasOtherLobby = frame.lobbyId != null)
    }

    /**
     * The server took the user out of [lobby] while the app was away. That is no error: a result stays, and a waiting lobby is joined again if it still exists.
     * [hasOtherLobby]: the user is in another one by now, which the server sends next.
     * Keywords: lobby, removed, background, reconnect, rejoin, result, away
     */
    private suspend fun onTakenOut(lobby: LiveLobby, hasOtherLobby: Boolean) {
        if (lobby.shownResultGameId != null && !hasOtherLobby) {
            _lobby.value = lobby.onlyResult()
            return
        }
        closeLobby(lobby.lobbyId)
        when {
            hasOtherLobby -> Unit
            lobby.isBusy -> _notices.trySend(LiveNotice.MissedMatch)
            else -> {
                val ownRole = SessionCache.requireLoggedIn()?.userId?.let { lobby.member(it) }?.role
                isRejoining = socket.send(LiveClientFrame.JoinLobby(lobbyId = lobby.lobbyId, asSpectator = ownRole == LiveRole.SPECTATOR))
            }
        }
    }

    private fun onServerRestart() {
        _online.value = LiveOnline()
        _lobbies.value = emptyList()
        _invites.value = emptyList()
        val lobbyBefore = _lobby.value?.takeUnless { it.isGone } ?: return
        closeLobby(lobbyBefore.lobbyId)
        _notices.trySend(LiveNotice.ServerRestarts)
    }

    private suspend fun onLobby(frame: LiveServerFrame.Lobby) {
        if (frame.lobbyId == leftLobbyId) return
        val known = _lobby.value?.takeUnless { it.isGone }
        if (!isLobbyOutdated && known?.lobbyId == frame.lobbyId && frame.version <= known.version) return
        isLobbyOutdated = false
        isRejoining = false

        val lobby = frame.toLobby().withResultOf(known)
        // A match belongs to one lobby, and nobody sees it any more once its result was left
        if (known?.lobbyId != lobby.lobbyId || lobby.playedGameId == null || lobby.runsNewMatchAfterResultOf(known)) _match.value = null
        if (known?.lobbyId != lobby.lobbyId) {
            _chat.value = emptyList()
            endInvite(lobby.lobbyId)
        }
        _lobby.value = lobby
        if (lobby.isMatchOver && lobby.shownResultGameId != null) frame.results?.let { onGameFrame(it) }

        val isNewGame = gameRequest?.isAnsweredBy(lobby) == true
        if (isNewGame) gameRequest = null
        if (isNewGame || lobby.isOpenAgainAfterPartyOf(known)) applyChosenSettings(lobby)
    }

    /** The server starts every game with its own defaults. At once, because some settings take back who is ready. */
    private suspend fun applyChosenSettings(lobby: LiveLobby) {
        if (lobby.phase != LiveLobbyPhase.LOBBY || lobby.hostId != SessionCache.requireLoggedIn()?.userId) return
        val game = _catalog.value.find { it.wireId == lobby.gameWireId } ?: return
        val chosen = chosenSettings.load().offeredBy(game)
        if (chosen.all { (spec, value) -> lobby.settings[spec.key] == value }) return
        // Also those that are right already: the server changes some of them along with others, unless they are named
        send(LiveClientFrame.SetSettings(chosen.entries.associate { (spec, value) -> spec.key to spec.toWireValue(value) }))
    }

    private fun onLobbyLeft(frame: LiveServerFrame.LobbyLeft) {
        closeLobby(frame.lobbyId)
        if (frame.lobbyId == leftLobbyId) {
            leftLobbyId = null
            return
        }
        when (frame.reason) {
            REASON_KICKED -> _notices.trySend(LiveNotice.Kicked)
            REASON_CLOSED -> _notices.trySend(LiveNotice.LobbyClosed)
        }
    }

    /** The other ends need no words: the vote is just gone. */
    private fun onKickVoteEnded(frame: LiveServerFrame.KickVoteEnded) {
        when (frame.result) {
            VOTE_KICKED -> _notices.trySend(LiveNotice.VotedOut(frame.userId))
            VOTE_EXPIRED -> _notices.trySend(LiveNotice.KickVoteExpired(frame.userId))
        }
    }

    private fun closeLobby(lobbyId: String) {
        if (_lobby.value?.lobbyId != lobbyId) return
        _lobby.value = null
        _match.value = null
    }

    private fun onError(frame: LiveServerFrame.Error) {
        // The lobby is closed or full by now, and the user did not ask for anything
        if (isRejoining) {
            isRejoining = false
            return
        }
        when (frame.code) {
            ERROR_NOT_MEMBER -> leftLobbyId = null
            ERROR_BAD_GUESS -> _match.update { (it as? GuessMatch)?.withoutMyGuess() ?: it }
            ERROR_BAD_LOCK -> _match.update { (it as? BlockfallBattle)?.withRefusedLanding() ?: it }
        }
        gameRequest = null
        _refusals.tryEmit(Unit)
        _notices.trySend(LiveNotice.Refused(frame.code))
    }

    private suspend fun onGameFrame(payload: JsonObject) {
        try {
            when (_lobby.value?.gameId) {
                LiveGameId.SCHNEAGGGUESS_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(GuessFrame.serializer(), payload)
                    _match.update { (it as? GuessMatch).after(frame) }
                }
                LiveGameId.SCHNEAGG_IO -> {
                    val frame = LiveJson.decodeFromJsonElement(IoFrame.serializer(), payload)
                    _match.update { (it as? IoMatch).after(frame) }
                }
                LiveGameId.JASS_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(JassFrame.serializer(), payload)
                    _match.update { (it as? JassMatch).after(frame) }
                }
                LiveGameId.WORDLE_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(WordleRaceFrame.serializer(), payload)
                    _match.update { (it as? WordleRaceMatch).after(frame) }
                }
                LiveGameId.BLOCKFALL_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(BlockfallFrame.serializer(), payload)
                    _match.update { (it as? BlockfallBattle).after(frame) }
                }
                LiveGameId.TIC_TAC_TOE_LIVE, LiveGameId.FOUR_IN_A_ROW_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(BoardFrame.serializer(), payload)
                    val settings = _lobby.value?.settings.orEmpty()
                    _match.update { (it as? BoardMatch).after(frame, settings) }
                }
                LiveGameId.CHESS_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(ChessFrame.serializer(), payload)
                    _match.update { (it as? ChessMatch).after(frame) }
                }
                LiveGameId.ODD_ONE_OUT_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(OddOneOutFrame.serializer(), payload)
                    _match.update { (it as? OddOneOutRace).after(frame) }
                }
                LiveGameId.CATEGORIES_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(CategoriesFrame.serializer(), payload)
                    _match.update { (it as? CategoriesMatch).after(frame) }
                }
                LiveGameId.WHO_WROTE_IT_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(WhoFrame.serializer(), payload)
                    _match.update { (it as? WhoWroteItMatch).after(frame) }
                }
                LiveGameId.MAZE_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(MazeFrame.serializer(), payload)
                    _match.update { (it as? MazeMatch).after(frame) }
                }
                LiveGameId.SALT_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(SaltFrame.serializer(), payload)
                    _match.update { (it as? SaltMatch).after(frame) }
                }
                LiveGameId.TOWER_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(TowerFrame.serializer(), payload)
                    _match.update { (it as? TowerMatch).after(frame) }
                }
                LiveGameId.BOOM_GRID_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(BoomGridFrame.serializer(), payload)
                    _match.update { (it as? BoomGridMatch).after(frame) }
                }
                LiveGameId.YATZI_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(YatziFrame.serializer(), payload)
                    _match.update { (it as? YatziMatch).after(frame) }
                }
                LiveGameId.UNDERCOVER_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(UndercoverFrame.serializer(), payload)
                    _match.update { (it as? UndercoverMatch).after(frame) }
                }
                LiveGameId.SWIPE_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(SwipeFrame.serializer(), payload)
                    _match.update { (it as? SwipeMatch).after(frame) }
                }
                LiveGameId.TAROCK_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(TarockFrame.serializer(), payload)
                    _match.update { (it as? TarockMatch).after(frame) }
                }
                LiveGameId.SCHNEAGGO_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(SchneaggoFrame.serializer(), payload)
                    _match.update { (it as? SchneaggoMatch).after(frame) }
                }
                LiveGameId.BLACKJACK_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(BlackjackFrame.serializer(), payload)
                    _match.update { (it as? BlackjackMatch).after(frame) }
                }
                LiveGameId.DRAW_GUESS_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(DrawGuessFrame.serializer(), payload)
                    val ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()
                    _match.update { (it as? DrawGuessMatch).after(frame, ownUserId) }
                }
                LiveGameId.SCHNEAGG_RODEO_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(RodeoLiveFrame.serializer(), payload)
                    val ownUserId = SessionCache.requireLoggedIn()?.userId.orEmpty()
                    _match.update { (it as? RodeoMatch).after(frame, ownUserId, serverNow()) }
                }
                LiveGameId.RUNNER_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(RunnerFrame.serializer(), payload)
                    _match.update { (it as? RunnerMatch).after(frame) }
                }
                LiveGameId.ELEMENTS_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(ElementsFrame.serializer(), payload)
                    _match.update { (it as? ElementsMatch).after(frame) }
                }
                LiveGameId.RACER_LIVE -> {
                    val frame = LiveJson.decodeFromJsonElement(RacerFrame.serializer(), payload)
                    _match.update { (it as? RacerMatch).after(frame, serverNow()) }
                }
                LiveGameId.PARTY_LIVE, null -> Unit
            }
        } catch (e: SerializationException) {
            logger.logWarning("Live games: game frame skipped (${e.message?.take(200)})")
        }
    }

    /**
     * The invite to [lobbyId] was answered or is over, so its card and its notification go.
     * Keywords: remove, invite, lobby, answered, expired, notification
     */
    private fun endInvite(lobbyId: String) {
        _invites.update { invites -> invites.filterNot { it.lobbyId == lobbyId } }
        _endedInviteLobbyIds.tryEmit(lobbyId)
    }

    // ─── Requests ─────────────────────────────────────────────────────────────

    private suspend fun send(frame: LiveClientFrame) {
        isSent(frame)
    }

    /** [send], false without a connection to send it on. */
    private suspend fun isSent(frame: LiveClientFrame): Boolean {
        val isSent = socket.sendRequest(frame)
        if (!isSent) _notices.trySend(LiveNotice.NoAnswer)
        return isSent
    }

    private suspend fun requestGame(gameWireId: String, frame: LiveClientFrame) {
        gameRequest = GameRequest(gameWireId, lobbyBefore = _lobby.value)
        if (!isSent(frame)) gameRequest = null
    }

    override suspend fun createLobby(gameWireId: String, visibility: LiveVisibility) =
        requestGame(gameWireId, LiveClientFrame.CreateLobby(gameId = gameWireId, visibility = visibility.name))

    override suspend fun joinLobby(lobbyId: String, asSpectator: Boolean) =
        send(LiveClientFrame.JoinLobby(lobbyId = lobbyId, asSpectator = asSpectator))

    override suspend fun leaveLobby() {
        val left = _lobby.value ?: return
        leftLobbyId = left.lobbyId
        closeLobby(left.lobbyId)
        socket.send(LiveClientFrame.LeaveLobby)
    }

    override suspend fun setVisibility(visibility: LiveVisibility) = send(LiveClientFrame.SetVisibility(visibility.name))

    override suspend fun setGame(gameWireId: String) = requestGame(gameWireId, LiveClientFrame.SetGame(gameWireId))

    override suspend fun setSetting(spec: LiveSettingSpec, value: String) {
        val gameWireId = _lobby.value?.gameWireId ?: return
        val frame = LiveClientFrame.SetSettings(mapOf(spec.key to spec.toWireValue(value)))
        if (isSent(frame)) chosenSettings.remember(gameWireId, spec.key, value)
    }

    override suspend fun setTeam(team: Int?) = send(LiveClientFrame.SetTeam(team))

    override suspend fun shuffleTeams() = send(LiveClientFrame.ShuffleTeams)

    override suspend fun setReady(ready: Boolean) = send(LiveClientFrame.SetReady(ready))

    override suspend fun setRole(role: LiveRole) = send(LiveClientFrame.SetRole(role.name))

    override suspend fun setLook(look: LiveLook) = send(LiveClientFrame.SetLook(model = look.model, paint = look.paint))

    override suspend fun invite(userId: String, message: String) = send(LiveClientFrame.Invite(userId = userId, message = message))

    override suspend fun answerInvite(lobbyId: String, accept: Boolean) {
        send(LiveClientFrame.AnswerInvite(lobbyId = lobbyId, accept = accept))
        endInvite(lobbyId)
    }

    override suspend fun kick(userId: String) = send(LiveClientFrame.Kick(userId))

    override suspend fun voteKick(userId: String, vote: Boolean) = send(LiveClientFrame.VoteKick(userId = userId, vote = vote))

    override suspend fun proposeGame(gameWireId: String?) = send(LiveClientFrame.SuggestGame(gameWireId))
    override suspend fun sendChat(text: String): Boolean = isSent(LiveClientFrame.Chat(text))

    override suspend fun start() = send(LiveClientFrame.Start)

    override suspend fun cancelStart() = send(LiveClientFrame.CancelStart)

    override suspend fun backToLobby() {
        val left = _lobby.value ?: return
        if (left.isGone) return closeLobby(left.lobbyId)
        if (left.isMatchOver && left.hostId == SessionCache.requireLoggedIn()?.userId) send(LiveClientFrame.ToLobby)
        _lobby.update { it?.copy(shownResultGameId = null) }
        _match.value = null
    }

    override suspend fun rematch() {
        val ownRole = SessionCache.requireLoggedIn()?.userId?.let { _lobby.value?.member(it) }?.role
        send(if (ownRole == LiveRole.SPECTATOR) LiveClientFrame.JoinMatch(join = true) else LiveClientFrame.Rematch)
    }

    override suspend fun joinMatch(join: Boolean) = send(LiveClientFrame.JoinMatch(join))

    override suspend fun sendGuess(round: Int, position: LatLong) {
        val isSent = socket.sendRequest(liveGameInput<GuessInput>(GuessInput.Guess(round = round, lat = position.lat, long = position.long)))
        if (isSent) _match.update { (it as? GuessMatch)?.withMyGuess(round, position) ?: it }
    }

    override suspend fun continueAfterRound(round: Int) = send(liveGameInput<GuessInput>(GuessInput.Continue(round)))

    override suspend fun steer(angle: Double, position: IoPose?) {
        val sentPosition = position.takeIf { takesSnailPosition }
        socket.send(liveGameInput<IoInput>(IoInput.Steer(angle, x = sentPosition?.x, y = sentPosition?.y)))
    }

    override suspend fun play(move: LiveMove): Boolean {
        val frame = when (move) {
            is GuessPin -> liveGameInput(move.toInput())
            is ChessMove -> liveGameInput(move.toInput())
            is JassMove -> liveGameInput(move.toInput())
            is WordleRaceGuess -> liveGameInput(move.toInput())
            is BlockfallMove -> liveGameInput(move.toInput())
            is BoardMove -> liveGameInput(move.toInput())
            is YatziLiveMove -> liveGameInput(move.toInput())
            is BoomChoice -> liveGameInput(move.toInput())
            is TowerDrop -> liveGameInput(move.toInput())
            is SaltMove -> liveGameInput(move.toInput())
            // So many that asking for an answer each time would be too much
            is SnailMove -> return socket.send(liveGameInput(move.toInput()))
            is RunnerMove -> return socket.send(liveGameInput(move.toInput()))
            is ElementsMove -> return socket.send(liveGameInput(move.toInput()))
            is RacerMove -> return socket.send(liveGameInput(move.toInput()))
            is WhoMove -> liveGameInput(move.toInput())
            is CategoriesMove -> liveGameInput(move.toInput())
            is OddOneOutTap -> liveGameInput(move.toInput())
            is UndercoverMove -> liveGameInput(move.toInput())
            is SwipeAnswer -> liveGameInput(move.toInput())
            is TarockMove -> liveGameInput(move.toInput())
            is SchneaggoMove -> liveGameInput(move.toInput())
            is BlackjackMove -> liveGameInput(move.toInput())
            is DrawGuessMove -> {
                _match.update { (it as? DrawGuessMatch)?.withOwnMove(move) ?: it }
                // Too many pieces to ask for an answer each time
                if (move is DrawGuessMove.Draw) return socket.send(liveGameInput(move.toInput()))
                liveGameInput(move.toInput())
            }
            is RodeoMove -> {
                _match.update { (it as? RodeoMatch)?.withOwnMove(move) ?: it }
                // Several times a second, so without asking for an answer
                if (move is RodeoMove.Ride) return socket.send(liveGameInput(move.toInput()))
                liveGameInput(move.toInput())
            }
            IoUseExtra -> liveGameInput<IoInput>(IoInput.UseExtra)
        }
        return socket.sendRequest(frame)
    }
}
