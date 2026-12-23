package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCall
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassPlayedCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassRank
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSaidWeis
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassScoreReason
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSuit
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of the Jass screens only

private val previewSeats = listOf("anna", "ben", "clara", null).mapIndexed { index, userId ->
    JassSeat(seat = index, team = index % 2, userId = userId, cardCount = 9, isConnected = true, isAway = false)
}

private val previewCards = listOf(
    JassCard(JassSuit.EICHEL, JassRank.SAU),
    JassCard(JassSuit.EICHEL, JassRank.UNTER),
    JassCard(JassSuit.LAUB, JassRank.SEVEN),
    JassCard(JassSuit.HERZ, JassRank.NINE),
    JassCard(JassSuit.HERZ, JassRank.TEN),
    JassCard(JassSuit.HERZ, JassRank.UNTER),
    JassCard(JassSuit.HERZ, JassRank.KOENIG),
    JassCard(JassSuit.SCHELLEN, JassRank.SIX),
    JassCard(JassSuit.SCHELLEN, JassRank.OBER),
)

internal fun previewJassState(phase: JassPhase = JassPhase.PLAYING): JassLiveState {
    val isCalling = phase == JassPhase.CALLING
    val isPlaying = phase == JassPhase.PLAYING
    val table = JassTable(
        step = 1,
        round = 2,
        phase = phase,
        phaseEndsAt = 20_000,
        seats = previewSeats,
        currentSeat = 0.takeIf { isCalling || isPlaying },
        starterSeat = if (isCalling) 0 else 1,
        isPushed = false,
        canPush = isCalling,
        possibleCalls = if (isCalling) JassCall.entries.filter { it.trump != null } else emptyList(),
        call = JassCall.LAUB.takeIf { !isCalling },
        trick = if (isPlaying) {
            listOf(
                JassPlayedCard(1, JassCard(JassSuit.HERZ, JassRank.SAU)),
                JassPlayedCard(2, JassCard(JassSuit.HERZ, JassRank.SEVEN)),
                JassPlayedCard(3, JassCard(JassSuit.LAUB, JassRank.UNTER)),
            )
        } else {
            emptyList()
        },
        lastWinnerSeat = null,
        tricksOfTeams = listOf(0, 0),
        weis = if (isPlaying) listOf(JassSaidWeis(seat = 1, points = 50, cards = emptyList())) else emptyList(),
        roundScores = if (phase == JassPhase.ROUND_DONE) {
            listOf(
                JassScore(0, 93, JassScoreReason.TRICK),
                JassScore(1, 64, JassScoreReason.TRICK),
                JassScore(1, 50, JassScoreReason.WEIS),
                JassScore(0, 20, JassScoreReason.STOECK),
            )
        } else {
            emptyList()
        },
        totals = listOf(312, 268),
        target = 1000,
    )
    return JassLiveState(
        ownUserId = "anna",
        lobby = previewLobbyState().lobby,
        match = JassMatch(
            table = table,
            hand = JassHand(
                step = 1,
                cards = previewCards,
                playable = if (isPlaying) previewCards.filter { it.suit == JassSuit.HERZ }.toSet() else emptySet(),
                weisPoints = 0,
            ),
        ),
        users = previewUsers,
        selectedCard = JassCard(JassSuit.HERZ, JassRank.TEN).takeIf { isPlaying },
    )
}

internal fun previewJassEnd() = JassEnd(winnerTeam = 0, totals = listOf(1021, 847), rounds = 9, seats = previewSeats)
