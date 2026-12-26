package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackBank
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackHandState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackMoveKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackRank
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackSuit
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUser
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Blackjack only

private const val PREVIEW_START_CHIPS = 10_000
private const val PREVIEW_BET_STEP = PREVIEW_START_CHIPS / 100
private const val PREVIEW_BET = 1_000

/** Seven of them, one with a name that fits nowhere. */
private val previewPlayers = previewUsers + listOf(previewUser("maximiliane", "Maximiliane von Hohenems-Altach"), previewUser("fritz", "Fritz")).associateBy { it.userId }

/** The id also picks the suit. */
private fun previewCard(id: Int, rank: BlackjackRank) = BlackjackCard(id = id, suit = BlackjackSuit.entries[id % 4], rank = rank)

/** One hand each for the seats: soft, bust, a pair, a blackjack and so on. */
private val previewRanks = listOf(
    listOf(BlackjackRank.ACE, BlackjackRank.SEVEN),
    listOf(BlackjackRank.TEN, BlackjackRank.SIX, BlackjackRank.KING),
    listOf(BlackjackRank.EIGHT, BlackjackRank.THREE),
    listOf(BlackjackRank.ACE, BlackjackRank.KING),
    listOf(BlackjackRank.TWO, BlackjackRank.FOUR, BlackjackRank.THREE, BlackjackRank.FIVE, BlackjackRank.TWO),
    listOf(BlackjackRank.QUEEN, BlackjackRank.NINE),
    listOf(BlackjackRank.JACK, BlackjackRank.FIVE),
)

private fun handState(index: Int): BlackjackHandState = when (index) {
    1 -> BlackjackHandState.BUST
    3 -> BlackjackHandState.BLACKJACK
    5 -> BlackjackHandState.STANDING
    else -> BlackjackHandState.PLAYING
}

private fun previewHand(index: Int, phase: BlackjackPhase): BlackjackHand {
    val gained = listOf(PREVIEW_BET, -PREVIEW_BET, 0)[index % 3]
    val isDone = phase == BlackjackPhase.ROUND_DONE
    return BlackjackHand(
        cards = previewRanks[index].mapIndexed { cardIndex, rank -> previewCard(id = index * 10 + cardIndex, rank = rank) },
        bet = PREVIEW_BET,
        state = when {
            !isDone -> handState(index)
            gained > 0 -> BlackjackHandState.WON
            gained < 0 -> BlackjackHandState.LOST
            else -> BlackjackHandState.PUSH
        },
        gained = gained.takeIf { isDone },
        possibleMoves = BlackjackMoveKind.entries.toSet(),
    )
}

private fun previewSeat(index: Int, userId: String, phase: BlackjackPhase): BlackjackSeat {
    val isSittingOut = index == 6
    val hands = if (phase == BlackjackPhase.BETTING || isSittingOut) emptyList() else listOf(previewHand(index, phase))
    val isPlaying = phase == BlackjackPhase.PLAYING && hands.firstOrNull()?.state == BlackjackHandState.PLAYING
    return BlackjackSeat(
        seat = index,
        userId = userId,
        chips = 12_500 - index * 1_500,
        hasBet = phase != BlackjackPhase.BETTING || index % 2 == 1,
        bet = PREVIEW_BET.takeIf { phase != BlackjackPhase.BETTING },
        isSittingOut = isSittingOut && phase != BlackjackPhase.BETTING,
        insurance = null,
        hands = hands,
        moveEndsAt = 9_000L.takeIf { isPlaying },
        currentHand = 0.takeIf { isPlaying },
        gained = hands.firstOrNull()?.gained,
        place = index + 1,
        isOut = false,
        isConnected = index != 2,
        isAway = index == 4,
        hasSeenResult = phase == BlackjackPhase.ROUND_DONE && index == 1,
    )
}

private fun previewBank(phase: BlackjackPhase): BlackjackBank {
    val open = previewCard(id = 100, rank = BlackjackRank.ACE)
    return when (phase) {
        BlackjackPhase.BETTING -> BlackjackBank()
        BlackjackPhase.INSURANCE, BlackjackPhase.PLAYING -> BlackjackBank(cards = listOf(open, null))
        BlackjackPhase.DEALER, BlackjackPhase.ROUND_DONE -> BlackjackBank(cards = listOf(open, previewCard(101, BlackjackRank.FIVE), previewCard(102, BlackjackRank.THREE)))
    }
}

internal fun previewBlackjackState(phase: BlackjackPhase = BlackjackPhase.PLAYING, seatCount: Int = 7) = BlackjackState(
    ownUserId = "anna",
    lobby = previewLobbyState().lobby,
    match = BlackjackMatch(
        table = BlackjackTable(
            step = 1,
            round = 3,
            rounds = 10,
            phase = phase,
            phaseEndsAt = 12_000,
            phaseMillis = 30_000,
            startChips = PREVIEW_START_CHIPS,
            betStep = PREVIEW_BET_STEP,
            bank = previewBank(phase),
            seats = previewPlayers.keys.take(seatCount).mapIndexed { index, userId -> previewSeat(index, userId, phase) },
            shoeShare = 0.7f,
            isShuffled = true,
        ),
    ),
    users = previewPlayers,
)

internal fun previewBlackjackEndState(): BlackjackState {
    val standings = previewPlayers.keys.mapIndexed { index, userId ->
        val chips = (18_000 - index * 3_000).coerceAtLeast(0)
        BlackjackStanding(userId, place = index + 1, chips = chips, balance = chips - PREVIEW_START_CHIPS, best = 19_000, blackjacks = index % 3)
    }
    val rounds = 5
    return previewBlackjackState().copy(
        match = BlackjackMatch(
            chipsByRound = (0..rounds).associateWith { round -> standings.associate { it.userId to PREVIEW_START_CHIPS + (it.chips - PREVIEW_START_CHIPS) * round / rounds } },
            end = BlackjackEnd(winnerIds = setOf(standings.first().userId), standings = standings),
        ),
    )
}
