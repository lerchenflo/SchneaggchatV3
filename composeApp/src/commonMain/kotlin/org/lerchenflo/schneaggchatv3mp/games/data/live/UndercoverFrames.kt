package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverBallot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverClue
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverLivePhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverLivePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverSecret
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverVote
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverRole
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverWinner

/** Undercover, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface UndercoverFrame {
    /** Always the whole match, the same for everybody. */
    @Serializable
    @SerialName("state")
    data class State(
        val step: Int,
        val round: Int = 0,
        val phase: UndercoverLivePhase,
        val phaseEndsAt: Long,
        val currentPlayerId: String? = null,
        val players: List<UndercoverPlayerDto> = emptyList(),
        val clues: List<UndercoverClueDto> = emptyList(),
        val votedUserIds: List<String> = emptyList(),
        val lastVote: UndercoverVoteDto? = null,
        val lastGuess: UndercoverGuessDto? = null,
    ) : UndercoverFrame

    /** Only for one player. */
    @Serializable
    @SerialName("secret")
    data class Secret(val word: String? = null, val tip: String? = null) : UndercoverFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(
        val winner: UndercoverWinner,
        val winnerIds: List<String> = emptyList(),
        val civilianWord: String,
        val undercoverWord: String,
        val players: List<UndercoverPlayerDto> = emptyList(),
        val guesses: List<UndercoverGuessDto> = emptyList(),
    ) : UndercoverFrame
}

/** Undercover, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface UndercoverInput {
    @Serializable
    @SerialName("clue")
    data class Clue(val step: Int, val text: String) : UndercoverInput

    @Serializable
    @SerialName("vote")
    data class Vote(val step: Int, val userId: String) : UndercoverInput

    @Serializable
    @SerialName("guess")
    data class Guess(val step: Int, val text: String) : UndercoverInput
}

@Serializable
data class UndercoverPlayerDto(
    val userId: String,
    val isAlive: Boolean = true,
    val role: UndercoverRole? = null,
    /** Server time the player lost the connection or left. */
    val goneSince: Long? = null,
)

@Serializable
data class UndercoverClueDto(val round: Int, val userId: String, val text: String? = null)

@Serializable
data class UndercoverBallotDto(val userId: String, val targetId: String)

@Serializable
data class UndercoverVoteDto(val round: Int, val votes: List<UndercoverBallotDto> = emptyList(), val outUserId: String? = null)

@Serializable
data class UndercoverGuessDto(val userId: String, val text: String? = null, val isRight: Boolean = false)

fun UndercoverMatch?.after(frame: UndercoverFrame): UndercoverMatch {
    val before = this ?: UndercoverMatch()
    return when (frame) {
        is UndercoverFrame.State -> frame.toMatch(secret = before.secret)
        is UndercoverFrame.Secret -> before.copy(secret = UndercoverSecret(word = frame.word, tip = frame.tip))
        is UndercoverFrame.MatchEnd -> before.copy(end = frame.toEnd())
    }
}

fun UndercoverMove.toInput(): UndercoverInput = when (this) {
    is UndercoverMove.GiveClue -> UndercoverInput.Clue(step = step, text = text)
    is UndercoverMove.Vote -> UndercoverInput.Vote(step = step, userId = userId)
    is UndercoverMove.GuessWord -> UndercoverInput.Guess(step = step, text = text)
}

private fun UndercoverFrame.State.toMatch(secret: UndercoverSecret?) = UndercoverMatch(
    step = step,
    round = round,
    phase = phase,
    phaseEndsAt = phaseEndsAt,
    currentPlayerId = currentPlayerId,
    players = players.map { it.toPlayer() },
    clues = clues.map { UndercoverClue(it.round, it.userId, it.text) },
    votedUserIds = votedUserIds.toSet(),
    lastVote = lastVote?.toVote(),
    lastGuess = lastGuess?.toGuess(),
    secret = secret,
)

private fun UndercoverFrame.MatchEnd.toEnd() = UndercoverEnd(
    winner = winner,
    winnerIds = winnerIds.toSet(),
    civilianWord = civilianWord,
    undercoverWord = undercoverWord,
    players = players.map { it.toPlayer() },
    guesses = guesses.map { it.toGuess() },
)

private fun UndercoverPlayerDto.toPlayer() = UndercoverLivePlayer(userId = userId, isAlive = isAlive, role = role, isGone = goneSince != null)

private fun UndercoverVoteDto.toVote() =
    UndercoverVote(round = round, ballots = votes.map { UndercoverBallot(it.userId, it.targetId) }, outUserId = outUserId)

private fun UndercoverGuessDto.toGuess() = UndercoverGuess(userId = userId, text = text, isRight = isRight)
