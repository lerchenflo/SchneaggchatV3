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
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSteigern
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
        call = JassCall.LAUB.takeIf { phase > JassPhase.CALLING },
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
        multiplier = 1,
        totals = listOf(312, 268),
        goals = listOf(1000, 1000),
        steigern = null,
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

/** Steigern: Anna and Ben against each other in the bidding, later Anna alone against the other two. */
internal fun previewSteigernState(phase: JassPhase): JassLiveState {
    val state = previewJassState(phase)
    val table = state.table ?: return state
    val isBidding = phase == JassPhase.BIDDING || phase == JassPhase.PASSED_OUT
    val middle = listOf(JassCard(JassSuit.LAUB, JassRank.SAU), JassCard(JassSuit.HERZ, JassRank.SAU), JassCard(JassSuit.SCHELLEN, JassRank.NINE))
    val hidden = listOf(JassCard(JassSuit.LAUB, JassRank.SIX), JassCard(JassSuit.EICHEL, JassRank.SEVEN), JassCard(JassSuit.SCHELLEN, JassRank.SEVEN))
    val isLayingAway = phase == JassPhase.LAYING_AWAY
    return state.copy(
        match = state.match?.copy(
            table = table.copy(
                round = 1,
                seats = table.seats.take(3).map { it.copy(team = if (isBidding) null else minOf(it.seat, 1), cardCount = 10) },
                currentSeat = if (phase == JassPhase.PASSED_OUT || phase == JassPhase.ROUND_DONE) null else 0,
                trick = table.trick.take(2),
                multiplier = if (isBidding) 1 else 2,
                goals = if (isBidding) emptyList() else listOf(920, 1000),
                steigern = JassSteigern(
                    nextBid = 910.takeIf { isBidding },
                    highestBid = if (isBidding) 900 else 920,
                    highestSeat = if (isBidding) 1 else 0,
                    passedSeats = if (isBidding) setOf(2) else emptySet(),
                    middle = if (isLayingAway) middle + hidden else middle.takeIf { isBidding }.orEmpty(),
                    hiddenCards = if (isBidding) 3 else 0,
                    houseSuit = JassSuit.HERZ.takeIf { phase > JassPhase.CALLING },
                    wishedCard = null,
                    giverSeat = null,
                    calledCard = null,
                    movedSeats = emptyList(),
                ),
            ),
        ),
        laidAway = if (isLayingAway) middle + hidden.take(2) else emptyList(),
    )
}

/** Steigern for five after the bidding: Anna takes the Leaf Ace from Clara, then David becomes her partner. */
internal fun previewSteigernOfFiveState(phase: JassPhase): JassLiveState {
    val state = previewSteigernState(phase)
    val table = state.table ?: return state
    val hasPartner = phase >= JassPhase.CALLING
    val wishedCard = JassCard(JassSuit.LAUB, JassRank.SAU)
    return state.copy(
        match = state.match?.copy(
            table = table.copy(
                seats = listOf("anna", "ben", "clara", "david", null).mapIndexed { seat, userId ->
                    val team = if (seat == 0 || seat == 3) 0 else 1
                    JassSeat(seat, team.takeIf { hasPartner }, userId, cardCount = 7, isConnected = true, isAway = false)
                },
                steigern = table.steigern?.copy(
                    middle = emptyList(),
                    hiddenCards = 0,
                    wishedCard = wishedCard.takeIf { phase == JassPhase.CALLING_PARTNER },
                    giverSeat = 2.takeIf { phase == JassPhase.CALLING_PARTNER },
                    calledCard = JassCard(JassSuit.HERZ, JassRank.SAU).takeIf { hasPartner },
                    movedSeats = if (hasPartner) listOf(3, 4) else emptyList(),
                ),
            ),
            hand = state.hand?.let { it.copy(cards = it.cards.filter { card -> card.rank != JassRank.SIX }.take(7)) },
        ),
        wishedCard = wishedCard.takeIf { phase == JassPhase.SWAPPING },
    )
}

internal fun previewJassEnd() = JassEnd(winnerTeam = 0, totals = listOf(1021, 847), goals = emptyList(), rounds = 9, seats = previewSeats)
