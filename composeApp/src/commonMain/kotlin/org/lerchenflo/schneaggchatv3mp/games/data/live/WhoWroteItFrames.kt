package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoReveal
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoRevealedText
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoText
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoWroteItMatch

/** Who Wrote It, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface WhoFrame {
    @Serializable
    @SerialName("writeStart")
    data class WriteStart(val round: Int, val rounds: Int, val startsAt: Long, val endsAt: Long, val players: List<String> = emptyList()) : WhoFrame

    @Serializable
    @SerialName("written")
    data class Written(val round: Int, val userId: String) : WhoFrame

    @Serializable
    @SerialName("guessStart")
    data class GuessStart(
        val round: Int,
        val startsAt: Long,
        val endsAt: Long,
        val texts: List<WhoTextDto> = emptyList(),
        val authorIds: List<String> = emptyList(),
        val ownTextId: String? = null,
    ) : WhoFrame

    @Serializable
    @SerialName("done")
    data class Done(val round: Int, val userId: String, val isDone: Boolean = true) : WhoFrame

    @Serializable
    @SerialName("reveal")
    data class Reveal(
        val round: Int,
        val texts: List<WhoRevealedTextDto> = emptyList(),
        val scores: List<WhoScoreDto> = emptyList(),
        val nextAt: Long? = null,
    ) : WhoFrame

    /** The running match for who joins or comes back. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val phase: WhoPhase,
        val round: Int,
        val rounds: Int = 1,
        val startsAt: Long = 0,
        val endsAt: Long = 0,
        val players: List<String> = emptyList(),
        val writtenIds: Set<String> = emptySet(),
        val doneIds: Set<String> = emptySet(),
        val myText: String? = null,
        val texts: List<WhoTextDto> = emptyList(),
        val authorIds: List<String> = emptyList(),
        val ownTextId: String? = null,
        val myGuesses: Map<String, String> = emptyMap(),
        val lastReveal: Reveal? = null,
        val scores: List<WhoScoreDto> = emptyList(),
    ) : WhoFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val winnerIds: List<String> = emptyList(), val standings: List<WhoStandingDto> = emptyList()) : WhoFrame
}

/** Who Wrote It, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface WhoInput {
    @Serializable
    @SerialName("write")
    data class Write(val round: Int, val text: String) : WhoInput

    @Serializable
    @SerialName("assign")
    data class Assign(val round: Int, val guesses: Map<String, String>, val isDone: Boolean) : WhoInput

    @Serializable
    @SerialName("next")
    data class Next(val round: Int) : WhoInput
}

@Serializable
data class WhoTextDto(val id: String, val text: String)

@Serializable
data class WhoRevealedTextDto(val id: String, val text: String, val authorId: String, val rightIds: Set<String> = emptySet())

@Serializable
data class WhoScoreDto(val userId: String, val points: Int = 0, val gained: Int = 0)

@Serializable
data class WhoStandingDto(val userId: String, val place: Int, val points: Int = 0, val recognized: Int = 0)

fun WhoWroteItMatch?.after(frame: WhoFrame): WhoWroteItMatch {
    val before = this ?: WhoWroteItMatch()
    return when (frame) {
        is WhoFrame.WriteStart -> WhoWroteItMatch(
            phase = WhoPhase.WRITE,
            round = frame.round,
            rounds = frame.rounds,
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            playerIds = frame.players,
            // The first round of a rematch starts from zero
            scores = if (frame.round == 1) emptyList() else before.scores,
        )
        is WhoFrame.Written ->
            if (frame.round == before.round) before.copy(writtenUserIds = before.writtenUserIds + frame.userId) else before
        is WhoFrame.GuessStart -> before.copy(
            phase = WhoPhase.GUESS,
            round = frame.round,
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            texts = frame.texts.map { it.toText() },
            authorIds = frame.authorIds,
            ownTextId = frame.ownTextId,
            ownGuesses = emptyMap(),
        )
        is WhoFrame.Done -> when {
            frame.round != before.round -> before
            frame.isDone -> before.copy(doneUserIds = before.doneUserIds + frame.userId)
            else -> before.copy(doneUserIds = before.doneUserIds - frame.userId)
        }
        is WhoFrame.Reveal -> before.copy(phase = WhoPhase.REVEAL, reveal = frame.toReveal(), scores = frame.scores.map { it.toScore() })
        is WhoFrame.Snapshot -> WhoWroteItMatch(
            phase = frame.phase,
            round = frame.round,
            rounds = frame.rounds,
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            playerIds = frame.players,
            writtenUserIds = frame.writtenIds,
            doneUserIds = frame.doneIds,
            texts = frame.texts.map { it.toText() },
            authorIds = frame.authorIds,
            ownTextId = frame.ownTextId,
            ownText = frame.myText,
            ownGuesses = frame.myGuesses,
            reveal = frame.lastReveal?.takeIf { frame.phase == WhoPhase.REVEAL }?.toReveal(),
            scores = frame.scores.map { it.toScore() },
        )
        is WhoFrame.MatchEnd -> before.copy(
            end = WhoEnd(frame.winnerIds, frame.standings.map { WhoStanding(it.userId, it.place, it.points, it.recognized) }),
        )
    }
}

fun WhoMove.toInput(): WhoInput = when (this) {
    is WhoMove.Write -> WhoInput.Write(round = round, text = text)
    is WhoMove.Assign -> WhoInput.Assign(round = round, guesses = guesses, isDone = isDone)
    is WhoMove.Next -> WhoInput.Next(round = round)
}

private fun WhoTextDto.toText() = WhoText(id, text)

private fun WhoScoreDto.toScore() = WhoScore(userId, points, gained)

private fun WhoFrame.Reveal.toReveal() =
    WhoReveal(round = round, texts = texts.map { WhoRevealedText(it.id, it.text, it.authorId, it.rightIds) }, nextAt = nextAt)
