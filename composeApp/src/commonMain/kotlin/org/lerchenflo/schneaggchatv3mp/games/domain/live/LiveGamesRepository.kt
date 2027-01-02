package org.lerchenflo.schneaggchatv3mp.games.domain.live

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong

enum class LiveConnectionState {
    /** Outside the live games area. */
    CLOSED,
    CONNECTING,
    CONNECTED,

    /** Was connected and tries to get back; the seat in the lobby is kept for a while. */
    RECONNECTING,

    /** Never got through since the area was opened: no internet, or a server without live games. Keeps trying. */
    UNAVAILABLE,

    /** The server speaks a newer protocol. Doesn't try again. */
    UPDATE_REQUIRED,

    /** Another device of the user took over. Doesn't try again until [LiveGamesRepository.retry]. */
    REPLACED;

    /** The lobby and the match on the screen are still the user's own. Otherwise there is only a note or a wait to leave. */
    val wasConnected: Boolean get() = this == CONNECTED || this == RECONNECTING

    val waitsForUser: Boolean get() = this == UPDATE_REQUIRED || this == REPLACED
}

/** How much is going on, also for who is not in the live games area. [playersOnline] counts everyone in it. */
data class LiveOverview(val playersOnline: Int, val openLobbies: Int)

/** Things to tell the user once. */
sealed interface LiveNotice {
    /** The server refused something; [code] is one of its error codes. */
    data class Refused(val code: String) : LiveNotice
    data object Kicked : LiveNotice
    data object LobbyClosed : LiveNotice
    /** The user was away for too long, and the match is over or goes on without them. */
    data object MissedMatch : LiveNotice
    /** The server restarts and forgets every lobby and match. */
    data object ServerRestarts : LiveNotice
    /** The connection is dead, the last request never arrived. */
    data object NoAnswer : LiveNotice
    data class VotedOut(val userId: String) : LiveNotice
    data class KickVoteExpired(val userId: String) : LiveNotice
}

/**
 * The live online games: one own connection that is only open between [enter] and [leave], and the
 * lobby and match the server holds for the user. Everything is state, so a screen that opens late
 * still gets all of it.
 *
 * Requests return nothing: the answer is the next [lobby] or [match], a refusal comes as [notices].
 */
interface LiveGamesRepository {
    val connection: StateFlow<LiveConnectionState>
    val catalog: StateFlow<List<LiveGameInfo>>
    val online: StateFlow<LiveOnline>
    val lobbies: StateFlow<List<LiveLobbyListItem>>
    val invites: StateFlow<List<LiveInvite>>

    /** Lobby ids of invites that were answered, withdrawn or ran out: their notifications are outdated. */
    val endedInviteLobbyIds: Flow<String>

    /** Lobby of an invite the user tapped while in another lobby or match: the user is asked before switching. */
    val askedInviteLobbyId: StateFlow<String?>

    /** What was said in the lobby since the user is in it, the newest last. The server doesn't keep it. */
    val chat: StateFlow<List<LiveChatMessage>>

    /** Null while the user is in no lobby. One that is [LiveLobby.isGone] only shows its last result until [backToLobby]. */
    val lobby: StateFlow<LiveLobby?>

    /** The running match of [lobby], and its result until the user leaves it with [backToLobby] or the next match starts. */
    val match: StateFlow<LiveMatch?>

    val notices: Flow<LiveNotice>

    /** Asks the server, without the connection. Null without an answer. */
    suspend fun loadOverview(): LiveOverview?

    /** The user opened the live games area: connects and stays connected until [leave]. */
    fun enter()

    fun leave()

    /**
     * The user tapped the notification of an invite to [lobbyId]. True when they are in a lobby, so
     * the open live games screen takes care of it (see [askedInviteLobbyId]) and has to stay open.
     */
    fun openInvite(lobbyId: String): Boolean

    /** The user answered the question of [askedInviteLobbyId]. */
    fun closeAskedInvite()

    /** Connects right away instead of waiting for the next attempt. */
    fun retry()

    /** Now on the server's clock, which all times in [lobby] and [match] use. */
    fun serverNow(): Long

    /** How long the server took for its last answer, there and back. Null until it is measured. */
    val pingMillis: StateFlow<Int?>

    /** The server refused something the user sent, so an answer to it will not come any more. */
    val refusals: Flow<Unit>

    suspend fun createLobby(gameWireId: String, visibility: LiveVisibility)
    suspend fun joinLobby(lobbyId: String, asSpectator: Boolean = false)

    /** Out at once, also without a connection: the server then hears of it as soon as it is there again. */
    suspend fun leaveLobby()
    suspend fun setVisibility(visibility: LiveVisibility)
    suspend fun setGame(gameWireId: String)

    /** [value] as in [LiveLobby.settings]. The next own lobby with this game starts with it too. */
    suspend fun setSetting(spec: LiveSettingSpec, value: String)
    suspend fun setTeam(team: Int?)
    suspend fun shuffleTeams()
    suspend fun setReady(ready: Boolean)
    suspend fun setRole(role: LiveRole)

    /** An older server knows no looks. */
    val takesLooks: Boolean

    /** Not during a match. The server forgets it when the lobby changes its game. */
    suspend fun setLook(look: LiveLook)

    /** Friends who are not in the live games area get a notification. [message]: own words, "" for none. */
    suspend fun invite(userId: String, message: String)
    suspend fun answerInvite(lobbyId: String, accept: Boolean)
    /** Only the host, and not during a match. */
    suspend fun kick(userId: String)

    /** An older server knows no votes. */
    val takesKickVotes: Boolean

    /** [vote] false takes the own vote back. */
    suspend fun voteKick(userId: String, vote: Boolean)

    /** Null takes the own proposal back. */
    suspend fun proposeGame(gameWireId: String?)

    /** False without a connection: nobody gets it. */
    suspend fun sendChat(text: String): Boolean

    /** Whether the living are spared what those who are out and the watchers write, see [LiveChatMessage.isOutOnly]. */
    val separatesOutChat: Boolean
    suspend fun start()
    suspend fun cancelStart()

    /** Leaves the result for the lobby. The others can go on looking at it; the host opens the lobby for everyone again. */
    suspend fun backToLobby()

    /** Wants to play the same again; the match starts once every connected player does. A watcher becomes a player with it. */
    suspend fun rematch()

    /**
     * A watcher takes over a bot of the running match, in some games only from the next round on, or plays along in the
     * next match, see [LiveLobby.canJoinUserIds]. [join] false takes back a join that still waits for the next round.
     */
    suspend fun joinMatch(join: Boolean)

    /** Schneaggguess: the final guess of [round]. */
    suspend fun sendGuess(round: Int, position: LatLong)

    /** Schneaggguess: done with the result of [round]. */
    suspend fun continueAfterRound(round: Int)

    /** Schneagg.io: whether the server wants to know with [steer] where the own snail is. */
    val takesSnailPosition: Boolean

    /** Schneagg.io: the direction to turn to, in radians (0 = right, pi/2 = down). [position] is only sent when the server [takesSnailPosition]. */
    suspend fun steer(angle: Double, position: IoPose? = null)

    /** The own move in a game with turns. False when there was no connection to send it on. */
    suspend fun play(move: LiveMove): Boolean
}
