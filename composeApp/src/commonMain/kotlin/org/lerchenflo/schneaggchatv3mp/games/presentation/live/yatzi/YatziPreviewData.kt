package org.lerchenflo.schneaggchatv3mp.games.presentation.live.yatzi

import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziLastTurn
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.YatziTable
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziCategory
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziDie
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of the online Yatzi only

internal fun previewYatziState() = YatziLiveState(
    ownUserId = "anna",
    lobby = previewLobbyState().lobby,
    match = YatziMatch(
        table = YatziTable(
            turn = 14,
            currentPlayerId = "anna",
            turnEndsAt = 40_000,
            rollsLeft = 1,
            dice = listOf(5, 5, 2, 5, 3).map { YatziDie(value = it) },
            seats = listOf(
                YatziSeat(userId = "ben", scores = mapOf(YatziCategory.SIXES to 24, YatziCategory.FULL_HOUSE to 25), totalScore = 49),
                YatziSeat(userId = "anna", scores = mapOf(YatziCategory.ONES to 2, YatziCategory.CHANCE to 21), totalScore = 23),
                YatziSeat(userId = "clara", scores = mapOf(YatziCategory.TWOS to 6), totalScore = 6, isGone = true),
            ),
            lastTurn = YatziLastTurn(userId = "ben", category = YatziCategory.FULL_HOUSE, points = 25, isByTimer = false),
        ),
    ),
    users = previewUsers,
    keptDice = setOf(0, 1, 3),
)
