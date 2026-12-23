package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonPrimitive
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCall
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassRank
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSuit

/** Version of the wire protocol this app speaks, see the server's docs/LIVE_GAMES_SERVER_PLAN.md. */
const val LIVE_PROTOCOL_VERSION = 1

/** Everything the app sends over the game socket. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed interface LiveClientFrame {
    @Serializable
    @SerialName("hello")
    data class Hello(val protocol: Int = LIVE_PROTOCOL_VERSION) : LiveClientFrame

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
    @SerialName("invite")
    data class Invite(val userId: String, val message: String) : LiveClientFrame

    @Serializable
    @SerialName("answerInvite")
    data class AnswerInvite(val lobbyId: String, val accept: Boolean) : LiveClientFrame

    @Serializable
    @SerialName("kick")
    data class Kick(val userId: String) : LiveClientFrame

    @Serializable
    @SerialName("suggestGame")
    data class SuggestGame(val gameId: String?) : LiveClientFrame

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

    @Serializable
    @SerialName("game")
    data class Game(val payload: GameInput) : LiveClientFrame
}

/** What a player does in the running game. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface GameInput {
    @Serializable
    @SerialName("guess")
    data class Guess(val round: Int, val lat: Double, val long: Double) : GameInput

    @Serializable
    @SerialName("continue")
    data class Continue(val round: Int) : GameInput

    @Serializable
    @SerialName("steer")
    data class Steer(val angle: Double) : GameInput

    @Serializable
    @SerialName("call")
    data class JassTrumpCall(val step: Int, val call: JassCall) : GameInput

    @Serializable
    @SerialName("push")
    data class JassPush(val step: Int) : GameInput

    /** [weis]: say the own Weis, only matters in the first trick. */
    @Serializable
    @SerialName("play")
    data class JassPlay(val step: Int, val suit: JassSuit, val rank: JassRank, val weis: Boolean) : GameInput

    @Serializable
    @SerialName("back")
    data object JassBack : GameInput
}
