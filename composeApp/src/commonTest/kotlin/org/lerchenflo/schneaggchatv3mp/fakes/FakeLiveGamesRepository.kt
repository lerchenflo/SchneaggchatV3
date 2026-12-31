package org.lerchenflo.schneaggchatv3mp.fakes

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPose
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveChatMessage
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveConnectionState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameInfo
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveInvite
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobbyListItem
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveNotice
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveOnline
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveOverview
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveSettingSpec
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveVisibility
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong

/** In-memory [LiveGamesRepository]: tests set [match] and read [playCalls]. Every other request does nothing. */
class FakeLiveGamesRepository : LiveGamesRepository {

    override val connection = MutableStateFlow(LiveConnectionState.CONNECTED)
    override val catalog = MutableStateFlow<List<LiveGameInfo>>(emptyList())
    override val online = MutableStateFlow(LiveOnline())
    override val lobbies = MutableStateFlow<List<LiveLobbyListItem>>(emptyList())
    override val invites = MutableStateFlow<List<LiveInvite>>(emptyList())
    override val endedInviteLobbyIds = MutableSharedFlow<String>()
    override val askedInviteLobbyId = MutableStateFlow<String?>(null)
    override val chat = MutableStateFlow<List<LiveChatMessage>>(emptyList())
    override val lobby = MutableStateFlow<LiveLobby?>(null)
    override val match = MutableStateFlow<LiveMatch?>(null)
    override val notices = MutableSharedFlow<LiveNotice>()
    override val refusals = MutableSharedFlow<Unit>()

    val playCalls = CallLog<LiveMove>()
    /** Lobbies whose invite was answered. */
    val answeredLobbyIds = CallLog<String>()

    override val takesLooks = true
    override val takesKickVotes = true
    override val separatesOutChat = true
    override val takesSnailPosition = true

    override suspend fun loadOverview(): LiveOverview? = null
    override fun enter() = Unit
    override fun leave() = Unit
    override fun openInvite(lobbyId: String): Boolean = false
    override fun closeAskedInvite() = Unit
    override fun retry() = Unit
    override fun serverNow(): Long = 0L

    override val pingMillis = MutableStateFlow<Int?>(null)
    override suspend fun createLobby(gameWireId: String, visibility: LiveVisibility) = Unit
    override suspend fun joinLobby(lobbyId: String, asSpectator: Boolean) = Unit
    override suspend fun leaveLobby() = Unit
    override suspend fun setVisibility(visibility: LiveVisibility) = Unit
    override suspend fun setGame(gameWireId: String) = Unit
    override suspend fun setSetting(spec: LiveSettingSpec, value: String) = Unit
    override suspend fun setTeam(team: Int?) = Unit
    override suspend fun shuffleTeams() = Unit
    override suspend fun setReady(ready: Boolean) = Unit
    override suspend fun setRole(role: LiveRole) = Unit
    override suspend fun setLook(look: LiveLook) = Unit
    override suspend fun invite(userId: String, message: String) = Unit
    override suspend fun answerInvite(lobbyId: String, accept: Boolean) = answeredLobbyIds.record(lobbyId)
    override suspend fun kick(userId: String) = Unit
    override suspend fun voteKick(userId: String, vote: Boolean) = Unit
    override suspend fun proposeGame(gameWireId: String?) = Unit
    override suspend fun sendChat(text: String): Boolean = connection.value == LiveConnectionState.CONNECTED
    override suspend fun start() = Unit
    override suspend fun cancelStart() = Unit
    override suspend fun backToLobby() = Unit
    override suspend fun rematch() = Unit
    override suspend fun joinMatch(join: Boolean) = Unit
    override suspend fun sendGuess(round: Int, position: LatLong) = Unit
    override suspend fun continueAfterRound(round: Int) = Unit
    override suspend fun steer(angle: Double, position: IoPose?) = Unit

    override suspend fun play(move: LiveMove): Boolean {
        playCalls.record(move)
        return true
    }
}
