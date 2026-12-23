package org.lerchenflo.schneaggchatv3mp.games.presentation.live.swipe

import org.lerchenflo.schneaggchatv3mp.games.domain.live.MazeDirection
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeArrow
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeRule
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SwipeStanding
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Swipe only

internal fun previewSwipeState(isDouble: Boolean = false) = SwipeState(
    ownUserId = "anna",
    lobby = previewLobbyState().lobby,
    match = SwipeMatch(
        round = SwipeRound(
            number = 7,
            arrows = listOf(
                SwipeArrow(points = MazeDirection.UP, rule = SwipeRule.AGAINST, turnsFrom = null),
                SwipeArrow(points = MazeDirection.LEFT, rule = SwipeRule.ALONG, turnsFrom = null),
            ).take(if (isDouble) 2 else 1),
            startsAt = 0,
            endsAt = 2_000,
        ),
        playerIds = listOf("anna", "ben", "clara", "david"),
        aliveIds = setOf("anna", "ben", "david"),
        answeredIds = setOf("ben"),
    ),
    users = previewUsers,
)

internal val previewSwipeEnd = SwipeEnd(
    winnerIds = setOf("anna"),
    standings = listOf(
        SwipeStanding("anna", place = 1, rounds = 12, bestReactionMillis = 310),
        SwipeStanding("ben", place = 2, rounds = 11, bestReactionMillis = 290),
        SwipeStanding("david", place = 3, rounds = 6, bestReactionMillis = 480),
        SwipeStanding("clara", place = 3, rounds = 6, bestReactionMillis = null),
    ),
)
