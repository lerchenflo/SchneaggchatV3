package org.lerchenflo.schneaggchatv3mp.games.presentation.live.drawguess

import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessNews
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawGuessStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawTurnEndReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawTurnResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawTwist
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DrawWordChoice
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LikedDrawing
import org.lerchenflo.schneaggchatv3mp.games.presentation.drawing.previewDrawing
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews only

internal fun previewDrawGuessState(phase: DrawGuessPhase, isDrawer: Boolean = false): DrawGuessState {
    val drawerId = if (isDrawer) "anna" else "ben"
    val knowsWord = isDrawer || phase == DrawGuessPhase.REVEAL
    return DrawGuessState(
        ownUserId = "anna",
        lobby = previewLobbyState().lobby,
        users = previewUsers,
        match = DrawGuessMatch(
            phase = phase,
            turn = 2,
            turns = 6,
            rounds = 2,
            drawerId = drawerId,
            startsAt = 0,
            endsAt = 80_000,
            mask = "_ _ U _ _",
            level = 2,
            twist = DrawTwist.ONE_COLOR.takeIf { !isDrawer } ?: DrawTwist.NONE,
            choices = listOf(DrawWordChoice("cat", 1), DrawWordChoice("house", 2), DrawWordChoice("homesick", 3)).takeIf { phase == DrawGuessPhase.CHOOSE && isDrawer }.orEmpty(),
            word = "house".takeIf { knowsWord },
            drawing = previewDrawing,
            guessedIds = setOf("clara"),
            likedIds = setOf("clara", "david"),
            news = listOf(DrawGuessNews.WrongGuess("david", "barn"), DrawGuessNews.CloseGuess("anna", "horse"), DrawGuessNews.RightGuess("clara", 104)),
            result = DrawTurnResult(drawerId, "house", DrawTurnEndReason.TIME, nextAt = 86_000).takeIf { phase == DrawGuessPhase.REVEAL },
            scores = listOf(DrawGuessScore("anna", 120, 0), DrawGuessScore("ben", 85, 35), DrawGuessScore("clara", 230, 104), DrawGuessScore("david", 60, 0)),
        ),
    )
}

internal val previewDrawGuessEnd = DrawGuessEnd(
    winnerIds = listOf("clara"),
    standings = listOf(DrawGuessStanding("clara", 1, 512, 5, 2), DrawGuessStanding("anna", 2, 430, 4, 3), DrawGuessStanding("ben", 3, 288, 3, 1)),
    mostLiked = LikedDrawing(drawerId = "anna", word = "house", drawing = previewDrawing, likes = 3),
)
