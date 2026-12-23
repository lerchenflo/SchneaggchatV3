package org.lerchenflo.schneaggchatv3mp.games.presentation.live.whowroteit

import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoReveal
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoRevealedText
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoText
import org.lerchenflo.schneaggchatv3mp.games.domain.live.WhoWroteItMatch
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Who Wrote It only

private val previewTexts = listOf(
    WhoText("t1", "I once got lost in a supermarket. As an adult."),
    WhoText("t2", "My phone has more photos of my cat than of my whole family, and nobody in my family has complained about it so far."),
    WhoText("t3", "I can say the alphabet backwards."),
    WhoText("t4", "Never been on a plane."),
)

private val previewScores = listOf(WhoScore("anna", 2, 2), WhoScore("ben", 1, 1), WhoScore("clara", 3, 3), WhoScore("david", 0, 0))

internal fun previewWhoState(phase: WhoPhase = WhoPhase.WRITE) = WhoWroteItState(
    ownUserId = "anna",
    lobby = previewLobbyState().lobby,
    match = WhoWroteItMatch(
        phase = phase,
        endsAt = 120_000,
        playerIds = listOf("anna", "ben", "clara", "david"),
        writtenUserIds = setOf("ben", "clara"),
        doneUserIds = setOf("david"),
        texts = previewTexts,
        authorIds = listOf("clara", "anna", "david", "ben"),
        ownTextId = "t3",
        reveal = previewWhoReveal.takeIf { phase == WhoPhase.REVEAL },
        scores = previewScores.takeIf { phase == WhoPhase.REVEAL }.orEmpty(),
    ),
    users = previewUsers,
    typed = "I can say the alphabet",
    guesses = mapOf("t1" to "clara"),
    openTextId = "t2",
)

internal val previewWhoReveal = WhoReveal(
    round = 1,
    texts = previewTexts.zip(listOf("clara", "ben", "anna", "david")).map { (text, author) ->
        WhoRevealedText(text.id, text.text, author, rightUserIds = setOf("anna", "clara").filter { it != author && text.id != "t4" }.toSet())
    },
    nextAt = 20_000,
)

internal val previewWhoEnd = WhoEnd(
    winnerIds = listOf("clara"),
    standings = listOf(
        WhoStanding("clara", place = 1, points = 3, recognized = 1),
        WhoStanding("anna", place = 2, points = 2, recognized = 1),
        WhoStanding("ben", place = 3, points = 1, recognized = 2),
        WhoStanding("david", place = 4, points = 0, recognized = 0),
    ),
)
