package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggo

import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoColor
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoEventKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoHand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Schneaggo only

private val coloredKinds = listOf(SchneaggoKind.SKIP, SchneaggoKind.REVERSE, SchneaggoKind.DRAW_TWO)

/** Every kind of card once, and the numbers 6 to 9. */
internal val previewSchneaggoCards: List<SchneaggoCard> = buildList {
    (6..9).forEach { number -> add(SchneaggoCard(id = size, color = SchneaggoColor.entries[number % 4], kind = SchneaggoKind.NUMBER, number = number)) }
    coloredKinds.forEach { kind -> add(SchneaggoCard(id = size, color = SchneaggoColor.entries[size % 4], kind = kind, number = null)) }
    (SchneaggoKind.entries - coloredKinds.toSet() - SchneaggoKind.NUMBER).forEach { kind -> add(SchneaggoCard(id = size, color = null, kind = kind, number = null)) }
}

private fun previewHandCards(count: Int): List<SchneaggoCard> =
    List(count) { SchneaggoCard(id = 100 + it, color = SchneaggoColor.entries[it % 4], kind = SchneaggoKind.NUMBER, number = it % 10) }

internal fun previewSchneaggoState(ownCardCount: Int = 7, drawSum: Int = 0, phase: SchneaggoPhase = SchneaggoPhase.PLAYING): SchneaggoState {
    val cards = previewHandCards(ownCardCount)
    val seats = previewUsers.keys.mapIndexed { index, userId ->
        SchneaggoSeat(
            seat = index,
            userId = userId,
            cardCount = if (index == 0) ownCardCount else 6 - index,
            points = index * 40,
            isConnected = true,
            isAway = index == 2,
            hasCalled = false,
            isCatchable = index == 4,
        )
    }
    return SchneaggoState(
        ownUserId = "anna",
        lobby = previewLobbyState().lobby,
        match = SchneaggoMatch(
            table = SchneaggoTable(
                step = 1,
                round = 1,
                rounds = 3,
                phase = phase,
                phaseEndsAt = 15_000,
                seats = seats,
                currentSeat = 0.takeIf { phase == SchneaggoPhase.PLAYING },
                isClockwise = true,
                topCard = SchneaggoCard(id = 1, color = SchneaggoColor.PINK, kind = SchneaggoKind.DRAW_TWO, number = null),
                color = SchneaggoColor.PINK,
                drawSum = drawSum,
                lastEvent = SchneaggoEvent(seat = 4, kind = SchneaggoEventKind.DREW, card = null, drawnCount = 1, targetSeat = null),
                roundWinnerSeat = 1.takeIf { phase == SchneaggoPhase.ROUND_DONE },
                roundPoints = 87,
            ),
            hand = SchneaggoHand(
                step = 1,
                cards = cards,
                playable = cards.filter { it.color == SchneaggoColor.PINK }.toSet(),
                throwable = emptySet(),
                canDraw = true,
                canPass = false,
                canCall = ownCardCount <= 2,
            ),
        ),
        users = previewUsers,
    )
}

internal val previewSchneaggoEnd = SchneaggoEnd(previewUsers.keys.mapIndexed { index, userId -> SchneaggoStanding(userId, place = index + 1, points = 200 - index * 40) })
