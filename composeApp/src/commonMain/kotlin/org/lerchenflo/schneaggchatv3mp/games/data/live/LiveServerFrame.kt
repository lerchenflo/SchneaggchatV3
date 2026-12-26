package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The server answers [LiveClientFrame.Time]; an older one would refuse it. */
/** The app can show a Boom Grid of any size, so more people can play it. */
const val FEATURE_BOOM_GRID_SIZE = "boomGridSize"

const val FEATURE_TIME = "time"

/** The server lets the own snail follow the positions the app reports with [IoInput.Steer]. */
const val FEATURE_STEER_POSITION = "steerPosition"

/** The chat of players who are out and of watchers doesn't reach the living, see [LiveServerFrame.Chat.outOnly]. */
const val FEATURE_OUT_CHAT = "outChat"

/** The app and the server know [LiveServerFrame.Lobby.party]. */
const val FEATURE_PARTY = "party"

/** The server takes [LiveClientFrame.VoteKick]. */
const val FEATURE_VOTE_KICK = "voteKick"

/** The server takes [LiveClientFrame.SetLook] and tells [MemberDto.look]. */
const val FEATURE_LOOK = "look"

/** Everything the server sends over the game socket. A frame of an unknown type is skipped. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed interface LiveServerFrame {
    @Serializable
    @SerialName("welcome")
    data class Welcome(
        val protocol: Int = LIVE_PROTOCOL_VERSION,
        val userId: String,
        val serverTime: Long,
        /** The lobby the user still has a seat in after a reconnect; its state follows. */
        val lobbyId: String? = null,
        val games: List<GameInfoDto> = emptyList(),
        /** What this server can do beyond the first version, e.g. [FEATURE_TIME]. */
        val features: Set<String> = emptySet(),
    ) : LiveServerFrame

    /** The answer to [LiveClientFrame.Time]. */
    @Serializable
    @SerialName("time")
    data class Time(val id: Int, val serverTime: Long) : LiveServerFrame

    @Serializable
    @SerialName("online")
    data class Online(val friendIds: List<String> = emptyList(), val total: Int = 0) : LiveServerFrame

    @Serializable
    @SerialName("lobbies")
    data class Lobbies(val items: List<LobbyListItemDto> = emptyList()) : LiveServerFrame

    @Serializable
    @SerialName("lobby")
    data class Lobby(
        val lobbyId: String,
        val version: Long,
        val gameId: String,
        val visibility: String,
        val hostId: String,
        val phase: String,
        val startsAt: Long? = null,
        val settings: Map<String, JsonPrimitive> = emptyMap(),
        val members: List<MemberDto> = emptyList(),
        val botCount: Int = 0,
        /** Of this lobby, some settings change it. Missing from older servers. */
        val maxPlayers: Int? = null,
        /** People needed with these settings. Missing from older servers. */
        val minPlayers: Int? = null,
        val invites: List<LobbyInviteDto> = emptyList(),
        val suggestions: List<SuggestionDto> = emptyList(),
        val kickVotes: List<KickVoteDto> = emptyList(),
        /** Who wants to play the same again, in phase ENDED. */
        val rematch: List<String> = emptyList(),
        /** For whom [LiveClientFrame.JoinMatch] works right now. An older server knows no joining. */
        val canJoin: List<String> = emptyList(),
        /** Who gets a seat at the end of the running round. */
        val waitsToJoin: List<String> = emptyList(),
        /** The game's own `matchEnd` frame, in phase ENDED. */
        val results: JsonObject? = null,
        /** Only from the start of a party until its lobby is open again. */
        val party: PartyDto? = null,
    ) : LiveServerFrame

    @Serializable
    @SerialName("lobbyLeft")
    data class LobbyLeft(val lobbyId: String, val reason: String) : LiveServerFrame

    @Serializable
    @SerialName("invite")
    data class Invite(
        val lobbyId: String,
        val gameId: String,
        val fromUserId: String,
        val expiresAt: Long,
        /** Own words of the friend, "" for none. */
        val message: String = "",
    ) : LiveServerFrame

    @Serializable
    @SerialName("inviteGone")
    data class InviteGone(val lobbyId: String) : LiveServerFrame

    @Serializable
    @SerialName("game")
    data class Game(val lobbyId: String, val payload: JsonObject) : LiveServerFrame

    @Serializable
    @SerialName("chat")
    data class Chat(val lobbyId: String, val userId: String, val text: String, val outOnly: Boolean = false) : LiveServerFrame

    /** [result]: KICKED, EXPIRED, WITHDRAWN, LEFT or CLEARED. */
    @Serializable
    @SerialName("kickVoteEnded")
    data class KickVoteEnded(val lobbyId: String, val userId: String, val result: String) : LiveServerFrame

    @Serializable
    @SerialName("error")
    data class Error(val code: String, val message: String = "") : LiveServerFrame
}

@Serializable
data class GameInfoDto(
    val gameId: String,
    val minPlayers: Int = 1,
    val maxPlayers: Int,
    val supportsTeams: Boolean = false,
    val settings: List<SettingSpecDto> = emptyList(),
)

@Serializable
data class SettingSpecDto(val key: String, val kind: String, val options: List<String>? = null)

@Serializable
data class PartyDto(
    val number: Int,
    val total: Int,
    val games: List<String> = emptyList(),
    val winners: List<List<String>> = emptyList(),
    val wins: Map<String, Int> = emptyMap(),
    val nextAt: Long? = null,
    val winnerIds: List<String>? = null,
)

@Serializable
data class LobbyListItemDto(
    val lobbyId: String,
    val gameId: String,
    val hostId: String,
    val visibility: String,
    val phase: String,
    val players: Int,
    val maxPlayers: Int,
    val spectators: Int = 0,
    val joinAs: String = "NONE",
    val invited: Boolean = false,
)

@Serializable
data class MemberDto(
    val userId: String,
    val role: String,
    val ready: Boolean = false,
    val team: Int? = null,
    val connected: Boolean = true,
    val joinedAt: Long = 0,
    val look: LookDto? = null,
)

@Serializable
data class LookDto(val model: Int, val paint: Int)

@Serializable
data class LobbyInviteDto(val userId: String, val invitedBy: String, val declined: Boolean = false)

@Serializable
data class KickVoteDto(
    val userId: String,
    val startedBy: String = "",
    val voters: List<String> = emptyList(),
    val needed: Int,
    val expiresAt: Long,
)

@Serializable
data class SuggestionDto(val userId: String, val gameId: String)
