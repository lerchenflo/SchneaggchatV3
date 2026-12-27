package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.AnswerCategory
import org.lerchenflo.schneaggchatv3mp.games.domain.live.AnswerState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesReveal
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoryPreset
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RatedAnswer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.VotedWord

/** Stadt-Land-Fluss, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface CategoriesFrame {
    /** Everybody chooses the categories, once before the first round. */
    @Serializable
    @SerialName("pickStart")
    data class PickStart(
        val rounds: Int,
        val startsAt: Long,
        val endsAt: Long,
        val players: List<String> = emptyList(),
        val categories: List<AnswerCategoryDto> = emptyList(),
    ) : CategoriesFrame

    @Serializable
    @SerialName("categories")
    data class Categories(val categories: List<AnswerCategoryDto> = emptyList()) : CategoriesFrame

    @Serializable
    @SerialName("writeStart")
    data class WriteStart(
        val round: Int,
        val rounds: Int,
        val letter: String,
        val startsAt: Long,
        val endsAt: Long,
        val categories: List<AnswerCategoryDto> = emptyList(),
    ) : CategoriesFrame

    @Serializable
    @SerialName("done")
    data class Done(val round: Int, val userId: String, val isDone: Boolean = true) : CategoriesFrame

    /** Somebody has filled in everything: less time for the others. */
    @Serializable
    @SerialName("hurry")
    data class Hurry(val round: Int, val userId: String, val endsAt: Long) : CategoriesFrame

    @Serializable
    @SerialName("voteStart")
    data class VoteStart(val round: Int, val startsAt: Long, val endsAt: Long, val words: List<VotedWordDto> = emptyList()) : CategoriesFrame

    @Serializable
    @SerialName("voted")
    data class Voted(val round: Int, val userId: String, val isDone: Boolean = true) : CategoriesFrame

    @Serializable
    @SerialName("reveal")
    data class Reveal(
        val round: Int,
        val letter: String = "",
        val answers: List<RatedAnswerDto> = emptyList(),
        val scores: List<CategoriesScoreDto> = emptyList(),
        val nextAt: Long? = null,
    ) : CategoriesFrame

    /** The running match for who joins or comes back. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val phase: CategoriesPhase,
        val round: Int = 1,
        val rounds: Int = 1,
        val letter: String? = null,
        val startsAt: Long = 0,
        val endsAt: Long = 0,
        val players: List<String> = emptyList(),
        val categories: List<AnswerCategoryDto> = emptyList(),
        val doneIds: Set<String> = emptySet(),
        val myAnswers: Map<String, String> = emptyMap(),
        val words: List<VotedWordDto> = emptyList(),
        val myVotes: Map<String, Boolean> = emptyMap(),
        val lastReveal: Reveal? = null,
        val scores: List<CategoriesScoreDto> = emptyList(),
    ) : CategoriesFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(val winnerIds: List<String> = emptyList(), val standings: List<CategoriesStandingDto> = emptyList()) : CategoriesFrame
}

/** Stadt-Land-Fluss, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface CategoriesInput {
    /** Either [preset] or [text]. */
    @Serializable
    @SerialName("addCategory")
    data class AddCategory(val preset: String? = null, val text: String? = null) : CategoriesInput

    @Serializable
    @SerialName("removeCategory")
    data class RemoveCategory(val id: String) : CategoriesInput

    @Serializable
    @SerialName("start")
    data object Start : CategoriesInput

    @Serializable
    @SerialName("answers")
    data class Answers(val round: Int, val answers: Map<String, String>, val isDone: Boolean) : CategoriesInput

    @Serializable
    @SerialName("votes")
    data class Votes(val round: Int, val votes: Map<String, Boolean>, val isDone: Boolean) : CategoriesInput

    @Serializable
    @SerialName("next")
    data class Next(val round: Int) : CategoriesInput
}

/** [preset] as text: one only a later version of the app knows must not lose all the others. */
@Serializable
data class AnswerCategoryDto(val id: String, val preset: String? = null, val text: String? = null)

@Serializable
data class VotedWordDto(val id: String, val categoryId: String, val text: String, val authorId: String)

@Serializable
data class RatedAnswerDto(
    val categoryId: String,
    val userId: String,
    val text: String = "",
    val state: AnswerState = AnswerState.EMPTY,
    val points: Int = 0,
    val yes: Int = 0,
    val no: Int = 0,
)

@Serializable
data class CategoriesScoreDto(val userId: String, val points: Int = 0, val gained: Int = 0)

@Serializable
data class CategoriesStandingDto(val userId: String, val place: Int, val points: Int = 0, val uniqueWords: Int = 0)

fun CategoriesMatch?.after(frame: CategoriesFrame): CategoriesMatch {
    val before = this ?: CategoriesMatch()
    return when (frame) {
        is CategoriesFrame.PickStart -> CategoriesMatch(
            phase = CategoriesPhase.PICK,
            rounds = frame.rounds,
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            playerIds = frame.players,
            categories = frame.categories.map { it.toCategory() },
        )
        is CategoriesFrame.Categories -> before.copy(categories = frame.categories.map { it.toCategory() })
        is CategoriesFrame.WriteStart -> CategoriesMatch(
            phase = CategoriesPhase.WRITE,
            round = frame.round,
            rounds = frame.rounds,
            letter = frame.letter,
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            playerIds = before.playerIds,
            categories = frame.categories.map { it.toCategory() },
            scores = before.scores,
        )
        is CategoriesFrame.Done -> before.withDone(CategoriesPhase.WRITE, frame.round, frame.userId, frame.isDone)
        is CategoriesFrame.Hurry ->
            if (frame.round == before.round) before.copy(endsAt = frame.endsAt, hurryingUserId = frame.userId) else before
        is CategoriesFrame.VoteStart -> before.copy(
            phase = CategoriesPhase.VOTE,
            round = frame.round,
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            doneUserIds = emptySet(),
            hurryingUserId = null,
            words = frame.words.map { it.toWord() },
            ownVotes = emptyMap(),
        )
        is CategoriesFrame.Voted -> before.withDone(CategoriesPhase.VOTE, frame.round, frame.userId, frame.isDone)
        is CategoriesFrame.Reveal -> before.copy(
            phase = CategoriesPhase.REVEAL,
            doneUserIds = emptySet(),
            hurryingUserId = null,
            reveal = frame.toReveal(),
            scores = frame.scores.map { it.toScore() },
        )
        is CategoriesFrame.Snapshot -> CategoriesMatch(
            phase = frame.phase,
            round = frame.round,
            rounds = frame.rounds,
            letter = frame.letter.orEmpty(),
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            playerIds = frame.players,
            categories = frame.categories.map { it.toCategory() },
            doneUserIds = frame.doneIds,
            words = frame.words.map { it.toWord() },
            ownAnswers = frame.myAnswers,
            ownVotes = frame.myVotes,
            reveal = frame.lastReveal?.takeIf { frame.phase == CategoriesPhase.REVEAL }?.toReveal(),
            scores = frame.scores.map { it.toScore() },
        )
        is CategoriesFrame.MatchEnd -> before.copy(
            end = CategoriesEnd(frame.winnerIds, frame.standings.map { CategoriesStanding(it.userId, it.place, it.points, it.uniqueWords) }),
        )
    }
}

private fun CategoriesMatch.withDone(phase: CategoriesPhase, round: Int, userId: String, isDone: Boolean): CategoriesMatch = when {
    round != this.round || phase != this.phase -> this
    isDone -> copy(doneUserIds = doneUserIds + userId)
    else -> copy(doneUserIds = doneUserIds - userId)
}

fun CategoriesMove.toInput(): CategoriesInput = when (this) {
    is CategoriesMove.AddPreset -> CategoriesInput.AddCategory(preset = preset.name)
    is CategoriesMove.AddOwn -> CategoriesInput.AddCategory(text = text)
    is CategoriesMove.Remove -> CategoriesInput.RemoveCategory(categoryId)
    CategoriesMove.Start -> CategoriesInput.Start
    is CategoriesMove.Answer -> CategoriesInput.Answers(round, answers, isDone)
    is CategoriesMove.Vote -> CategoriesInput.Votes(round, votes, isDone)
    is CategoriesMove.Next -> CategoriesInput.Next(round)
}

private fun AnswerCategoryDto.toCategory() =
    AnswerCategory(id = id, preset = CategoryPreset.entries.find { it.name == preset }, text = text ?: preset.orEmpty())

private fun VotedWordDto.toWord() = VotedWord(id, categoryId, text, authorId)

private fun CategoriesScoreDto.toScore() = CategoriesScore(userId, points, gained)

private fun CategoriesFrame.Reveal.toReveal() = CategoriesReveal(
    round = round,
    letter = letter,
    answers = answers.map { RatedAnswer(it.categoryId, it.userId, it.text, it.state, it.points, it.yes, it.no) },
    nextAt = nextAt,
)
