package org.lerchenflo.schneaggchatv3mp.games.presentation.live.boomgrid

import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomBomb
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomChoice
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomGridMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomReveal
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BoomStep
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Boom Grid only

internal fun previewBoomGridState() = BoomGridState(
    ownUserId = "anna",
    lobby = previewLobbyState().lobby,
    match = BoomGridMatch(
        round = BoomRound(number = 2, count = 3, turn = 3, gridSize = 6, rings = 0, isRingFalling = true, startsAt = 0, endsAt = 5_000),
        players = listOf(
            BoomPlayer("anna", tile = 14, isAlive = true),
            BoomPlayer("ben", tile = 21, isAlive = true),
            BoomPlayer("clara", tile = 5, isAlive = true),
            BoomPlayer("david", tile = 27, isAlive = true),
            BoomPlayer("emma", tile = 8, isAlive = false),
        ),
        chosenUserIds = setOf("ben", "emma"),
    ),
    users = previewUsers,
    sentChoice = BoomChoice(round = 2, turn = 3, move = 15, bomb = 22),
)

/** Ben bounces off David, who stays, Anna is hit, Clara falls with the outer ring. */
internal val previewBoomReveal = BoomReveal(
    round = 2,
    turn = 3,
    steps = listOf(
        BoomStep("anna", from = 14, target = 15, to = 15),
        BoomStep("ben", from = 21, target = 27, to = 21),
        BoomStep("clara", from = 5, target = 4, to = 4),
        BoomStep("david", from = 27, target = 27, to = 27),
    ),
    bombs = listOf(BoomBomb("anna", 22), BoomBomb("ben", 15), BoomBomb("emma", 9)),
    hitUserIds = setOf("anna"),
    isRingFalling = true,
    fallenUserIds = setOf("clara"),
    leftUserIds = emptySet(),
)

internal val previewBoomEnd = BoomEnd(
    winnerIds = setOf("ben"),
    standings = listOf(
        BoomStanding("ben", place = 1, points = 10),
        BoomStanding("david", place = 2, points = 9),
        BoomStanding("anna", place = 3, points = 4),
        BoomStanding("clara", place = 3, points = 4),
        BoomStanding("emma", place = 5, points = 1),
    ),
)
