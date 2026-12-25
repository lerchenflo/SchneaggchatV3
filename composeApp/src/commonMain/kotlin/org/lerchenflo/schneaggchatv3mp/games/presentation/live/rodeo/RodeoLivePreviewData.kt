package org.lerchenflo.schneaggchatv3mp.games.presentation.live.rodeo

import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoAttack
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoRider
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RodeoStanding
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoState

// Sample data for the previews only

internal val previewRodeoLiveState = RodeoLiveState(
    ownUserId = "anna",
    lobby = previewLobbyState().lobby,
    match = RodeoMatch(
        startsAt = 0,
        endsAt = 360_000,
        riders = listOf(
            RodeoRider("anna", score = 463, distance = 4_210, wounds = 1),
            RodeoRider("ben", score = 520, distance = 4_900),
            RodeoRider("clara", score = 390, distance = 3_800, wounds = 2),
            RodeoRider("david", score = 210, distance = 2_100, wounds = 4, isOut = true, outAt = 41_000),
        ),
        charges = 2,
    ),
    users = previewUsers,
    run = SchneaggRodeoState(isPlaying = true, score = 463, snailsCaught = 7, superJumpCharges = 1),
    incoming = RodeoAttack(id = 1, fromId = "ben", toId = "anna", strength = 11),
    sightMeters = 12,
)

internal val previewRodeoEnd = RodeoEnd(
    winnerIds = setOf("ben"),
    standings = listOf(
        RodeoStanding("ben", place = 1, score = 1_840, seconds = 142, sent = 3, received = 1),
        RodeoStanding("anna", place = 2, score = 1_610, seconds = 131, sent = 2, received = 2),
        RodeoStanding("clara", place = 3, score = 980, seconds = 88, sent = 0, received = 2),
    ),
)
