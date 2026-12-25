package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.Drawing
import org.lerchenflo.schneaggchatv3mp.games.domain.drawing.DrawingElement

enum class DrawGuessPhase { CHOOSE, DRAW, REVEAL }

enum class DrawTurnEndReason { ALL_GUESSED, TIME, DRAWER_LEFT }

enum class DrawTwist {
    NONE,

    /** One color for the whole drawing, picked with its first element. */
    ONE_COLOR,

    /** A single stroke, no undo. */
    ONE_LINE,

    /** What the finger draws appears left-right turned. */
    MIRROR,

    /** Everything drawn disappears again after a while. */
    FADING,
}

/** [level] from 1, easy, to 3. */
data class DrawWordChoice(val word: String, val level: Int)

/** What happened while guessing, the newest last. */
sealed interface DrawGuessNews {
    val userId: String

    data class WrongGuess(override val userId: String, val text: String) : DrawGuessNews

    /** Only the own ones: for the others it would be a hint. */
    data class CloseGuess(override val userId: String, val text: String) : DrawGuessNews

    data class RightGuess(override val userId: String, val points: Int) : DrawGuessNews
}

/** [gained] in the last turn, already part of [points]. */
data class DrawGuessScore(val userId: String, val points: Int, val gained: Int)

/** [word] is null when the drawer left before choosing one, [nextAt] after the last turn. */
data class DrawTurnResult(val drawerId: String, val word: String?, val reason: DrawTurnEndReason, val nextAt: Long?)

/** [guessed]: how many words. [likes] for the own drawings. */
data class DrawGuessStanding(val userId: String, val place: Int, val points: Int, val guessed: Int, val likes: Int)

data class LikedDrawing(val drawerId: String, val word: String, val drawing: Drawing, val likes: Int)

data class DrawGuessEnd(val winnerIds: List<String>, val standings: List<DrawGuessStanding>, val mostLiked: LikedDrawing?)

sealed interface DrawGuessMove : LiveMove {
    val turn: Int

    data class ChooseWord(override val turn: Int, val index: Int) : DrawGuessMove

    /** A new element, or more points for the last stroke. */
    data class Draw(override val turn: Int, val piece: DrawingElement) : DrawGuessMove

    data class Undo(override val turn: Int) : DrawGuessMove

    data class PaintPaper(override val turn: Int, val color: Int) : DrawGuessMove

    data class Clear(override val turn: Int) : DrawGuessMove

    data class Guess(override val turn: Int, val text: String) : DrawGuessMove

    data class Like(override val turn: Int) : DrawGuessMove
}

/** Draw & Guess: one draws a word, all the others guess it, and everybody gets a turn at drawing. */
data class DrawGuessMatch(
    val phase: DrawGuessPhase = DrawGuessPhase.REVEAL,
    /** 0 until the first one begins. */
    val turn: Int = 0,
    /** As many as expected, more when somebody joins. */
    val turns: Int = 0,
    val round: Int = 1,
    val rounds: Int = 1,
    val drawerId: String = "",
    /** Of the current phase. */
    val startsAt: Long = 0,
    val endsAt: Long = 0,
    /** Hidden letters are `_`. */
    val mask: String = "",
    val level: Int = 1,
    val twist: DrawTwist = DrawTwist.NONE,
    /** Only for the drawer. */
    val choices: List<DrawWordChoice> = emptyList(),
    /** Null for who doesn't know it yet. */
    val word: String? = null,
    val drawing: Drawing = Drawing(),
    val guessedIds: Set<String> = emptySet(),
    val likedIds: Set<String> = emptySet(),
    val news: List<DrawGuessNews> = emptyList(),
    val result: DrawTurnResult? = null,
    val scores: List<DrawGuessScore> = emptyList(),
    /** Set when the match is over. */
    val end: DrawGuessEnd? = null,
) : LiveMatch {
    /** The drawer is not told what they have drawn themselves. */
    fun withOwnMove(move: DrawGuessMove): DrawGuessMatch = when {
        move.turn != turn -> this
        move is DrawGuessMove.Draw -> copy(drawing = drawing.with(move.piece))
        move is DrawGuessMove.Undo -> copy(drawing = drawing.withoutLast())
        move is DrawGuessMove.PaintPaper -> copy(drawing = drawing.copy(paper = move.color))
        move is DrawGuessMove.Clear -> copy(drawing = drawing.cleared())
        else -> this
    }

    /** What they write must not reach who still guesses. */
    fun knowsWord(userId: String): Boolean = when (phase) {
        DrawGuessPhase.CHOOSE -> userId == drawerId
        DrawGuessPhase.DRAW -> userId == drawerId || userId in guessedIds
        DrawGuessPhase.REVEAL -> false
    }
}
