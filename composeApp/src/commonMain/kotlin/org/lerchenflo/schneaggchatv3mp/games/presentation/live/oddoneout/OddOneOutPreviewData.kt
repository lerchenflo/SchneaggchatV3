package org.lerchenflo.schneaggchatv3mp.games.presentation.live.oddoneout

import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddOneOutRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.OddStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddOneOutGrid
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.OddTileVariant
import org.lerchenflo.schneaggchatv3mp.games.domain.oddoneout.TilePalette
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of the online Odd One Out only

internal fun previewOddOneOutState() = OddOneOutLiveState(
    ownUserId = "anna",
    lobby = previewLobbyState().lobby,
    match = OddOneOutRace(
        round = OddRound(
            number = 7,
            count = 20,
            startsAt = 0,
            endsAt = 4_000,
            grid = OddOneOutGrid(size = 4, palette = TilePalette.E, variant = OddTileVariant.COLOR, oddIndex = 9, oddLighten = true, oddDelta = 0.25f),
        ),
        standings = listOf(
            OddStanding(userId = "ben", place = 1, points = 3, bestReactionMillis = 540),
            OddStanding(userId = "anna", place = 2, points = 2, bestReactionMillis = 610),
            OddStanding(userId = "clara", place = 3, points = 1, bestReactionMillis = 880),
        ),
        outUserIds = setOf("clara"),
    ),
    users = previewUsers,
)
