package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.Drawing
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.DrawingElement
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.DrawingKind
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.WHITE_INK
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessNews
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawTurnEndReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawTurnResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawTwist
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawWordChoice
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LikedDrawing

/** Draw & Guess, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface DrawGuessFrame {
    @Serializable
    @SerialName("turnStart")
    data class TurnStart(val turn: Int, val turns: Int, val round: Int, val rounds: Int, val drawerId: String, val endsAt: Long) : DrawGuessFrame

    /** Only for the drawer. */
    @Serializable
    @SerialName("choices")
    data class Choices(val turn: Int, val words: List<DrawWordChoiceDto> = emptyList()) : DrawGuessFrame

    @Serializable
    @SerialName("drawStart")
    data class DrawStart(
        val turn: Int,
        val drawerId: String,
        val startsAt: Long,
        val endsAt: Long,
        val mask: String,
        val level: Int = 1,
        val twist: DrawTwist = DrawTwist.NONE,
    ) : DrawGuessFrame

    /** Only for the drawer and who has just guessed it. */
    @Serializable
    @SerialName("word")
    data class Word(val turn: Int, val word: String) : DrawGuessFrame

    @Serializable
    @SerialName("hint")
    data class Hint(val turn: Int, val mask: String) : DrawGuessFrame

    @Serializable
    @SerialName("draw")
    data class Draw(
        val turn: Int,
        val id: Int,
        val kind: DrawingKind,
        val color: Int,
        val width: Int,
        val isFilled: Boolean = false,
        val points: List<Int> = emptyList(),
    ) : DrawGuessFrame

    @Serializable
    @SerialName("undo")
    data class Undo(val turn: Int) : DrawGuessFrame

    @Serializable
    @SerialName("paper")
    data class Paper(val turn: Int, val color: Int) : DrawGuessFrame

    @Serializable
    @SerialName("clear")
    data class Clear(val turn: Int) : DrawGuessFrame

    @Serializable
    @SerialName("guess")
    data class Guess(val turn: Int, val userId: String, val text: String) : DrawGuessFrame

    /** Only for who wrote it. */
    @Serializable
    @SerialName("close")
    data class Close(val turn: Int, val text: String) : DrawGuessFrame

    @Serializable
    @SerialName("guessed")
    data class Guessed(val turn: Int, val userId: String, val points: Int = 0, val place: Int = 0) : DrawGuessFrame

    @Serializable
    @SerialName("liked")
    data class Liked(val turn: Int, val userId: String) : DrawGuessFrame

    @Serializable
    @SerialName("turnEnd")
    data class TurnEnd(
        val turn: Int,
        val drawerId: String,
        val word: String? = null,
        val reason: DrawTurnEndReason = DrawTurnEndReason.TIME,
        val scores: List<DrawGuessScoreDto> = emptyList(),
        val nextAt: Long? = null,
    ) : DrawGuessFrame

    /** The running match for who joins or comes back, and for everybody before the first turn. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val phase: DrawGuessPhase,
        val turn: Int,
        val turns: Int = 0,
        val round: Int = 1,
        val rounds: Int = 1,
        val drawerId: String = "",
        val startsAt: Long = 0,
        val endsAt: Long = 0,
        val mask: String? = null,
        val level: Int? = null,
        val twist: DrawTwist? = null,
        val paper: Int = WHITE_INK,
        val elements: List<DrawingElementDto> = emptyList(),
        val choices: List<DrawWordChoiceDto>? = null,
        val word: String? = null,
        val guessedIds: Set<String> = emptySet(),
        val likedIds: Set<String> = emptySet(),
        val guesses: List<DrawWrongGuessDto> = emptyList(),
        val lastTurnEnd: TurnEnd? = null,
        val scores: List<DrawGuessScoreDto> = emptyList(),
    ) : DrawGuessFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(
        val winnerIds: List<String> = emptyList(),
        val standings: List<DrawGuessStandingDto> = emptyList(),
        /** Missing for who comes back later. */
        val mostLiked: LikedDrawingDto? = null,
    ) : DrawGuessFrame
}

/** Draw & Guess, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface DrawGuessInput {
    @Serializable
    @SerialName("choose")
    data class Choose(val turn: Int, val index: Int) : DrawGuessInput

    @Serializable
    @SerialName("draw")
    data class Draw(
        val turn: Int,
        val id: Int,
        val kind: DrawingKind,
        val color: Int,
        val width: Int,
        val isFilled: Boolean,
        val points: List<Int>,
    ) : DrawGuessInput

    @Serializable
    @SerialName("undo")
    data class Undo(val turn: Int) : DrawGuessInput

    @Serializable
    @SerialName("paper")
    data class Paper(val turn: Int, val color: Int) : DrawGuessInput

    @Serializable
    @SerialName("clear")
    data class Clear(val turn: Int) : DrawGuessInput

    @Serializable
    @SerialName("guess")
    data class Guess(val turn: Int, val text: String) : DrawGuessInput

    @Serializable
    @SerialName("like")
    data class Like(val turn: Int) : DrawGuessInput
}

@Serializable
data class DrawWordChoiceDto(val word: String, val level: Int = 1)

@Serializable
data class DrawingElementDto(
    val id: Int,
    val kind: DrawingKind,
    val color: Int,
    val width: Int,
    val isFilled: Boolean = false,
    val points: List<Int> = emptyList(),
)

@Serializable
data class DrawWrongGuessDto(val userId: String, val text: String)

@Serializable
data class DrawGuessScoreDto(val userId: String, val points: Int = 0, val gained: Int = 0)

@Serializable
data class DrawGuessStandingDto(val userId: String, val place: Int, val points: Int = 0, val guessed: Int = 0, val likes: Int = 0)

@Serializable
data class LikedDrawingDto(
    val drawerId: String,
    val word: String,
    val paper: Int = WHITE_INK,
    val elements: List<DrawingElementDto> = emptyList(),
    val likes: Int = 0,
)

/** [ownUserId]: who gets a [DrawGuessFrame.Close]. */
fun DrawGuessMatch?.after(frame: DrawGuessFrame, ownUserId: String): DrawGuessMatch {
    val before = this ?: DrawGuessMatch()
    return when (frame) {
        is DrawGuessFrame.TurnStart -> DrawGuessMatch(
            phase = DrawGuessPhase.CHOOSE,
            turn = frame.turn,
            turns = frame.turns,
            round = frame.round,
            rounds = frame.rounds,
            drawerId = frame.drawerId,
            startsAt = before.endsAt,
            endsAt = frame.endsAt,
            scores = before.scores,
        )
        is DrawGuessFrame.Snapshot -> frame.toMatch()
        // The results of the lobby come without the drawing, after the ones with it
        is DrawGuessFrame.MatchEnd -> before.copy(end = frame.toEnd().let { it.copy(mostLiked = it.mostLiked ?: before.end?.mostLiked) })
        else -> before.afterTurnFrame(frame, ownUserId)
    }
}

/** Frames of another turn come too late. */
private fun DrawGuessMatch.afterTurnFrame(frame: DrawGuessFrame, ownUserId: String): DrawGuessMatch = when (frame) {
    is DrawGuessFrame.Choices -> inTurn(frame.turn) { copy(choices = frame.words.map { it.toChoice() }) }
    is DrawGuessFrame.DrawStart -> inTurn(frame.turn) {
        copy(
            phase = DrawGuessPhase.DRAW,
            startsAt = frame.startsAt,
            endsAt = frame.endsAt,
            mask = frame.mask,
            level = frame.level,
            twist = frame.twist,
            choices = emptyList(),
        )
    }
    is DrawGuessFrame.Word -> inTurn(frame.turn) { copy(word = frame.word) }
    is DrawGuessFrame.Hint -> inTurn(frame.turn) { copy(mask = frame.mask) }
    is DrawGuessFrame.Draw -> inTurn(frame.turn) { copy(drawing = drawing.with(frame.toElement())) }
    is DrawGuessFrame.Undo -> inTurn(frame.turn) { copy(drawing = drawing.withoutLast()) }
    is DrawGuessFrame.Paper -> inTurn(frame.turn) { copy(drawing = drawing.copy(paper = frame.color)) }
    is DrawGuessFrame.Clear -> inTurn(frame.turn) { copy(drawing = drawing.cleared()) }
    is DrawGuessFrame.Guess -> inTurn(frame.turn) { copy(news = news + DrawGuessNews.WrongGuess(frame.userId, frame.text)) }
    is DrawGuessFrame.Close -> inTurn(frame.turn) { copy(news = news + DrawGuessNews.CloseGuess(ownUserId, frame.text)) }
    is DrawGuessFrame.Guessed -> inTurn(frame.turn) {
        copy(guessedIds = guessedIds + frame.userId, news = news + DrawGuessNews.RightGuess(frame.userId, frame.points))
    }
    is DrawGuessFrame.Liked -> inTurn(frame.turn) { copy(likedIds = likedIds + frame.userId) }
    is DrawGuessFrame.TurnEnd -> inTurn(frame.turn) {
        copy(phase = DrawGuessPhase.REVEAL, word = frame.word, result = frame.toResult(), scores = frame.scores.map { it.toScore() })
    }
    is DrawGuessFrame.TurnStart, is DrawGuessFrame.Snapshot, is DrawGuessFrame.MatchEnd -> this
}

private inline fun DrawGuessMatch.inTurn(frameTurn: Int, change: DrawGuessMatch.() -> DrawGuessMatch): DrawGuessMatch =
    if (frameTurn == turn) change() else this

private fun DrawGuessFrame.Snapshot.toMatch() = DrawGuessMatch(
    phase = phase,
    turn = turn,
    turns = turns,
    round = round,
    rounds = rounds,
    drawerId = drawerId,
    startsAt = startsAt,
    endsAt = endsAt,
    mask = mask.orEmpty(),
    level = level ?: 1,
    twist = twist ?: DrawTwist.NONE,
    choices = choices.orEmpty().map { it.toChoice() },
    word = word,
    drawing = Drawing.resumed(paper = paper, elements = elements.map { it.toElement() }),
    guessedIds = guessedIds,
    likedIds = likedIds,
    news = guesses.map { DrawGuessNews.WrongGuess(it.userId, it.text) },
    result = lastTurnEnd?.takeIf { phase == DrawGuessPhase.REVEAL }?.toResult(),
    scores = scores.map { it.toScore() },
)

private fun DrawGuessFrame.MatchEnd.toEnd() = DrawGuessEnd(
    winnerIds = winnerIds,
    standings = standings.map { DrawGuessStanding(it.userId, it.place, it.points, it.guessed, it.likes) },
    mostLiked = mostLiked?.let {
        LikedDrawing(drawerId = it.drawerId, word = it.word, drawing = Drawing(paper = it.paper, elements = it.elements.map { element -> element.toElement() }), likes = it.likes)
    },
)

private fun DrawGuessFrame.TurnEnd.toResult() = DrawTurnResult(drawerId = drawerId, word = word, reason = reason, nextAt = nextAt)

private fun DrawGuessFrame.Draw.toElement() = DrawingElement(id, kind, color, width, isFilled, points)

private fun DrawingElementDto.toElement() = DrawingElement(id, kind, color, width, isFilled, points)

private fun DrawWordChoiceDto.toChoice() = DrawWordChoice(word, level)

private fun DrawGuessScoreDto.toScore() = DrawGuessScore(userId, points, gained)

fun DrawGuessMove.toInput(): DrawGuessInput = when (this) {
    is DrawGuessMove.ChooseWord -> DrawGuessInput.Choose(turn, index)
    is DrawGuessMove.Draw -> DrawGuessInput.Draw(turn, piece.id, piece.kind, piece.color, piece.width, piece.isFilled, piece.points)
    is DrawGuessMove.Undo -> DrawGuessInput.Undo(turn)
    is DrawGuessMove.PaintPaper -> DrawGuessInput.Paper(turn, color)
    is DrawGuessMove.Clear -> DrawGuessInput.Clear(turn)
    is DrawGuessMove.Guess -> DrawGuessInput.Guess(turn, text)
    is DrawGuessMove.Like -> DrawGuessInput.Like(turn)
}
