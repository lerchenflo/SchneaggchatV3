package org.lerchenflo.schneaggchatv3mp.games.presentation.live.undercover

import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverBallot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverClue
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverLivePhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverLivePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverSecret
import org.lerchenflo.schneaggchatv3mp.games.domain.live.UndercoverVote
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverRole
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverWinner
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Undercover only

/** Anna plays and it is her turn, or everyone's in the other phases. */
internal fun previewUndercoverState(phase: UndercoverLivePhase = UndercoverLivePhase.CLUES): UndercoverLiveState {
    val isAfterVote = phase == UndercoverLivePhase.VOTE_RESULT
    return UndercoverLiveState(
        ownUserId = "anna",
        lobby = previewLobbyState().lobby,
        match = UndercoverMatch(
            step = 7,
            round = if (phase == UndercoverLivePhase.READ_WORD) 0 else 2,
            phase = phase,
            phaseEndsAt = 42_000L,
            currentPlayerId = "anna".takeIf { phase == UndercoverLivePhase.CLUES },
            players = listOf(
                UndercoverLivePlayer("ben", isAlive = true, role = null),
                UndercoverLivePlayer("clara", isAlive = !isAfterVote, role = UndercoverRole.UNDERCOVER.takeIf { isAfterVote }),
                UndercoverLivePlayer("anna", isAlive = true, role = null),
                UndercoverLivePlayer("david", isAlive = false, role = UndercoverRole.CIVILIAN),
                UndercoverLivePlayer("emma", isAlive = true, role = null, isGone = true),
            ),
            clues = listOf(
                UndercoverClue(1, "ben", "Fell"),
                UndercoverClue(1, "clara", "bellt gern"),
                UndercoverClue(1, "anna", "Samtpfote"),
                UndercoverClue(1, "david", "Milch"),
                UndercoverClue(1, "emma", null),
                UndercoverClue(2, "ben", "neun Leben"),
                UndercoverClue(2, "clara", "Gassi"),
            ),
            votedUserIds = setOf("ben", "emma"),
            lastVote = UndercoverVote(
                round = 2,
                ballots = listOf(UndercoverBallot("ben", "clara"), UndercoverBallot("anna", "clara"), UndercoverBallot("clara", "ben")),
                outUserId = "clara",
            ).takeIf { isAfterVote },
            secret = UndercoverSecret(word = "Katze", tip = null),
        ),
        users = previewUsers,
        typed = if (phase == UndercoverLivePhase.CLUES) "schnurrt" else "",
        chosenUserId = "clara".takeIf { phase == UndercoverLivePhase.VOTING },
    )
}

internal val previewUndercoverEnd = UndercoverEnd(
    winner = UndercoverWinner.CIVILIANS,
    winnerIds = setOf("anna", "ben", "david"),
    civilianWord = "Katze",
    undercoverWord = "Hund",
    players = listOf(
        UndercoverLivePlayer("ben", isAlive = true, role = UndercoverRole.CIVILIAN),
        UndercoverLivePlayer("clara", isAlive = false, role = UndercoverRole.UNDERCOVER),
        UndercoverLivePlayer("anna", isAlive = true, role = UndercoverRole.CIVILIAN),
        UndercoverLivePlayer("david", isAlive = false, role = UndercoverRole.CIVILIAN),
        UndercoverLivePlayer("emma", isAlive = false, role = UndercoverRole.MR_WHITE),
    ),
    guesses = listOf(UndercoverGuess("emma", text = "Tiger", isRight = false)),
)
