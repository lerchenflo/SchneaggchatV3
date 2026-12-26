package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

/** Version of the wire protocol this app speaks, see the server's docs/LIVE_GAMES_SERVER_PLAN.md. */
const val LIVE_PROTOCOL_VERSION = 1

/** Everything the app sends over the game socket. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed interface LiveClientFrame {
    @Serializable
    @SerialName("hello")
    data class Hello(
        val protocol: Int = LIVE_PROTOCOL_VERSION,
        /** What this app can do that an older one with the same protocol can't. */
        val features: List<String> = listOf(FEATURE_BOOM_GRID_SIZE, FEATURE_PARTY),
    ) : LiveClientFrame

    /** How late is it on the server? */
    @Serializable
    @SerialName("time")
    data class Time(val id: Int) : LiveClientFrame

    @Serializable
    @SerialName("createLobby")
    data class CreateLobby(val gameId: String, val visibility: String) : LiveClientFrame

    @Serializable
    @SerialName("joinLobby")
    data class JoinLobby(val lobbyId: String, val asSpectator: Boolean) : LiveClientFrame

    @Serializable
    @SerialName("leaveLobby")
    data object LeaveLobby : LiveClientFrame

    @Serializable
    @SerialName("setVisibility")
    data class SetVisibility(val visibility: String) : LiveClientFrame

    @Serializable
    @SerialName("setGame")
    data class SetGame(val gameId: String) : LiveClientFrame

    @Serializable
    @SerialName("setSettings")
    data class SetSettings(val settings: Map<String, JsonPrimitive>) : LiveClientFrame

    @Serializable
    @SerialName("setTeam")
    data class SetTeam(val team: Int?) : LiveClientFrame

    @Serializable
    @SerialName("shuffleTeams")
    data object ShuffleTeams : LiveClientFrame

    @Serializable
    @SerialName("setReady")
    data class SetReady(val ready: Boolean) : LiveClientFrame

    @Serializable
    @SerialName("setRole")
    data class SetRole(val role: String) : LiveClientFrame

    @Serializable
    @SerialName("setLook")
    data class SetLook(val model: Int, val paint: Int) : LiveClientFrame

    @Serializable
    @SerialName("invite")
    data class Invite(val userId: String, val message: String) : LiveClientFrame

    @Serializable
    @SerialName("answerInvite")
    data class AnswerInvite(val lobbyId: String, val accept: Boolean) : LiveClientFrame

    @Serializable
    @SerialName("kick")
    data class Kick(val userId: String) : LiveClientFrame

    /** [vote] false takes the own vote back. */
    @Serializable
    @SerialName("voteKick")
    data class VoteKick(val userId: String, val vote: Boolean) : LiveClientFrame

    @Serializable
    @SerialName("suggestGame")
    data class SuggestGame(val gameId: String?) : LiveClientFrame

    @Serializable
    @SerialName("chat")
    data class Chat(val text: String) : LiveClientFrame

    @Serializable
    @SerialName("start")
    data object Start : LiveClientFrame

    @Serializable
    @SerialName("cancelStart")
    data object CancelStart : LiveClientFrame

    @Serializable
    @SerialName("toLobby")
    data object ToLobby : LiveClientFrame

    @Serializable
    @SerialName("rematch")
    data object Rematch : LiveClientFrame

    /** [join] false takes back a join that waits for the next round. */
    @Serializable
    @SerialName("joinMatch")
    data class JoinMatch(val join: Boolean) : LiveClientFrame

    @Serializable
    @SerialName("game")
    data class Game(val payload: JsonObject) : LiveClientFrame
}

/** [input] is one of the running game's own inputs; [T] their sealed type, so the `t` that names it is sent too. */
inline fun <reified T> liveGameInput(input: T) = LiveClientFrame.Game(LiveJson.encodeToJsonElement(input).jsonObject)
