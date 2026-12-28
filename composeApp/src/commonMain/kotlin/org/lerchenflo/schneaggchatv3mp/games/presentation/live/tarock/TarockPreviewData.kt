package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock

import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockAnnouncement
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockBid
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockContract
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockDouble
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockPlayedCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockScoreLine
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockSuit
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTarget
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Tarock only

private fun tarock(number: Int) = TarockCard(TarockSuit.TAROCK, number)

private val previewSeats = listOf("anna", "ben", "clara", null).mapIndexed { index, userId ->
    TarockSeat(seat = index, userId = userId, cardCount = 11, tricks = index % 2, isConnected = true, isAway = false)
}

private val previewCards = listOf(1, 5, 9, 14, 17, 21).map(::tarock) +
    listOf(TarockCard(TarockSuit.HERZ, 8), TarockCard(TarockSuit.HERZ, 3), TarockCard(TarockSuit.KARO, 7), TarockCard(TarockSuit.PIK, 6), TarockCard(TarockSuit.PIK, 2))

/** Everybody else has passed, the own seat picks the game. */
internal fun previewForehandPicks(): TarockState {
    val state = previewTarockState(TarockPhase.BIDDING)
    val match = state.match ?: return state
    return state.copy(
        match = match.copy(
            table = match.table?.copy(highestBid = null, highestSeat = null, passedSeats = setOf(1, 2, 3), bids = listOf(1, 2, 3).map { TarockBid(it, null) }),
            hand = match.hand?.copy(bids = TarockContract.entries, canPass = false),
        ),
        selectedContract = null,
    )
}

internal fun previewTarockState(phase: TarockPhase = TarockPhase.PLAYING): TarockState {
    val isBidding = phase == TarockPhase.BIDDING
    val isPlaying = phase == TarockPhase.PLAYING
    val king = TarockCard(TarockSuit.TREFF, 8)
    val table = TarockTable(
        step = 1,
        round = 3,
        rounds = 8,
        phase = phase,
        phaseEndsAt = 20_000,
        seats = previewSeats,
        currentSeat = 0.takeIf { phase != TarockPhase.ROUND_DONE },
        forehandSeat = 0,
        highestBid = TarockContract.SOLORUFER.takeIf { isBidding },
        highestSeat = 1.takeIf { isBidding },
        passedSeats = if (isBidding) setOf(2) else emptySet(),
        bids = if (isBidding) listOf(TarockBid(3, TarockContract.PICCOLO), TarockBid(1, TarockContract.SOLORUFER), TarockBid(2, null)) else emptyList(),
        contract = TarockContract.PAGATRUFER.takeIf { !isBidding },
        declarerSeat = 0.takeIf { !isBidding },
        partnerSeat = 2.takeIf { isPlaying },
        isDeclarerAlone = false,
        calledCard = king.takeIf { !isBidding && phase != TarockPhase.CALLING_KING },
        isFourthKingCalled = false,
        talon = if (phase == TarockPhase.CHOOSING_TALON) listOf(listOf(tarock(16), tarock(3), TarockCard(TarockSuit.KARO, 1)), listOf(TarockCard(TarockSuit.PIK, 8), tarock(7), tarock(8))) else emptyList(),
        chosenHalf = null,
        openlyLaidAway = emptyList(),
        announcements = if (isPlaying) listOf(TarockAnnouncement(TarockTarget.PAGAT, seat = 0)) else emptyList(),
        doubles = if (isPlaying) listOf(TarockDouble(TarockTarget.GAME, seat = null, factor = 2)) else emptyList(),
        trick = if (isPlaying) listOf(TarockPlayedCard(1, TarockCard(TarockSuit.PIK, 7)), TarockPlayedCard(2, TarockCard(TarockSuit.PIK, 1)), TarockPlayedCard(3, tarock(12))) else emptyList(),
        lastWinnerSeat = null,
        talonCard = null,
        openHands = emptyMap(),
        result = previewResult.takeIf { phase == TarockPhase.ROUND_DONE },
        totals = listOf(40, -20, 30, -50),
    )
    return TarockState(
        ownUserId = "anna",
        lobby = previewLobbyState().lobby,
        match = TarockMatch(
            table = table,
            hand = TarockHand(
                step = 1,
                cards = previewCards,
                isPartner = false,
                playable = if (isPlaying) previewCards.filter { it.suit == TarockSuit.PIK }.toSet() else emptySet(),
                bids = if (isBidding) listOf(TarockContract.PAGATRUFER, TarockContract.BETTLER, TarockContract.DREIER, TarockContract.SOLODREIER) else emptyList(),
                canPass = isBidding,
                callable = listOf(TarockSuit.KARO, TarockSuit.PIK, TarockSuit.TREFF).map { TarockCard(it, 8) },
                canChooseHalf = true,
                canGiveUp = false,
                layAwayCount = 3,
                canLayAway = previewCards.filter { it.suit != TarockSuit.TAROCK && it.rank < 8 }.toSet(),
                mustLayAway = emptySet(),
                canAnnounce = listOf(TarockTarget.UHU, TarockTarget.TRULL, TarockTarget.KOENIG_ULTIMO),
                canDouble = listOf(TarockTarget.GAME),
            ),
        ),
        users = previewUsers,
        selectedContract = TarockContract.DREIER.takeIf { isBidding },
        laidAway = if (phase == TarockPhase.LAYING_AWAY) listOf(TarockCard(TarockSuit.HERZ, 3)) else emptyList(),
    )
}

private val previewResult = TarockResult(
    contract = TarockContract.PAGATRUFER,
    declarerSeats = setOf(0, 2),
    thirds = listOf(122, 88),
    isWon = true,
    lines = listOf(
        TarockScoreLine(TarockTarget.GAME, isAnnounced = true, factor = 2, value = 20, isForDeclarer = true, seat = null),
        TarockScoreLine(TarockTarget.PAGAT, isAnnounced = true, factor = 1, value = 20, isForDeclarer = true, seat = null),
        TarockScoreLine(TarockTarget.TRULL, isAnnounced = false, factor = 1, value = 10, isForDeclarer = false, seat = null),
    ),
    changes = listOf(30, -30, 30, -30),
)

internal fun previewTarockEnd() = TarockEnd(winnerIds = setOf("anna"), seats = previewSeats, totals = listOf(90, -20, 30, -100), rounds = 8)
