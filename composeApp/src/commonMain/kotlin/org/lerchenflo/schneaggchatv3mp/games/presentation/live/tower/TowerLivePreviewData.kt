package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tower

import org.lerchenflo.schneaggchatv3mp.games.domain.live.FallenTower
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerBar
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerBlock
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerFall
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TowerStanding
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Stack Tower online only

private val previewStandings = listOf(
    TowerStanding("ben", place = 1, falls = 0, perfects = 3, blocks = 9),
    TowerStanding("anna", place = 2, falls = 0, perfects = 1, blocks = 9),
    TowerStanding("clara", place = 3, falls = 1, perfects = 2, blocks = 8),
)

internal fun previewTowerState() = TowerLiveState(
    ownUserId = "anna",
    lobby = previewLobbyState().lobby,
    match = TowerMatch(
        tower = 2,
        towers = 3,
        order = listOf("anna", "ben", "clara"),
        blocks = listOf(
            TowerBlock(null, x = 110f, width = 80f, isPerfect = false),
            TowerBlock("anna", x = 118f, width = 72f, isPerfect = false),
            TowerBlock("ben", x = 118f, width = 72f, isPerfect = true),
            TowerBlock("clara", x = 124f, width = 60f, isPerfect = false),
            TowerBlock("anna", x = 124f, width = 55f, isPerfect = false),
        ),
        bar = TowerBar(turn = 9, userId = "anna", width = 55f, speed = 130f, fromRight = true, startsAt = 0, endsAt = 10_000),
        standings = previewStandings,
    ),
    users = previewUsers,
)

internal val previewTowerFall = TowerFall(userId = "clara", height = 4, isTooSlow = false, nextAt = 6_000)

internal val previewTowerEnd = TowerEnd(
    winnerIds = listOf("ben"),
    standings = previewStandings,
    towers = listOf(FallenTower(height = 12, blamedId = "clara"), FallenTower(height = 14, blamedId = "clara")),
)
