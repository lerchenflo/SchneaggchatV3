package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import kotlin.math.hypot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoExtra
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoFeedEvent
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoFeedType
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoHeldExtra
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoLand
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPickup
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPlayerResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSlot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSnail
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTeamResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTile
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTuning
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoZoneStep
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Schneagg.io only

private const val PREVIEW_MAP_SIZE = 41
private const val PREVIEW_RADIUS = 19.0

internal val previewIoNames = mapOf(0 to "Anna", 1 to "Ben", 2 to "Clara", 3 to "Bot 4")

internal fun previewIoState(): IoLiveState {
    val slots = listOf("anna", "ben", "clara", null).mapIndexed { index, userId ->
        IoSlot(slot = index, userId = userId, bot = userId == null, standIn = false, team = index, shade = 0)
    }
    return IoLiveState(
        ownUserId = "anna",
        lobby = previewLobbyState().lobby,
        match = IoMatch(
            round = previewRound(slots),
            tick = 1,
            snails = listOf(
                IoSnail(0, x = 20.5, y = 21.5, angle = 0.3, isProtected = false, isBoosted = false),
                IoSnail(1, x = 26.5, y = 14.5, angle = 2.5, isProtected = true, isBoosted = false),
                IoSnail(2, x = 14.5, y = 29.5, angle = -1.2, isProtected = false, isBoosted = false),
            ),
            land = IoLand.empty(PREVIEW_MAP_SIZE * PREVIEW_MAP_SIZE).with(
                block(owner = 0, left = 12, top = 19, size = 6) + block(owner = 1, left = 25, top = 9, size = 7) +
                    block(owner = 2, left = 12, top = 28, size = 4) + block(owner = 3, left = 30, top = 24, size = 5)
            ),
            trails = mapOf(0 to (18..20).map { 21 * PREVIEW_MAP_SIZE + it }, 2 to listOf(27 * PREVIEW_MAP_SIZE + 14, 29 * PREVIEW_MAP_SIZE + 16)),
            scores = mapOf(0 to IoScore(12, 1), 1 to IoScore(18, 0), 2 to IoScore(4, 0), 3 to IoScore(7, 2)),
            regionOwners = mapOf(1 to 1, 2 to 0),
            pickups = listOf(
                IoPickup(1, IoExtra.EXTRA_LIFE, tileIndex = 16 * PREVIEW_MAP_SIZE + 19),
                IoPickup(2, IoExtra.BOOST, tileIndex = 27 * PREVIEW_MAP_SIZE + 20),
                IoPickup(3, IoExtra.LANTERN, tileIndex = 24 * PREVIEW_MAP_SIZE + 25),
            ),
            held = listOf(IoHeldExtra(slot = 0, extra = IoExtra.BOOST, expiresAt = 85_000L)),
            feed = listOf(
                IoFeedEvent(1, IoFeedType.TRAIL_CUT, slot = 3, by = 0, team = null),
                IoFeedEvent(2, IoFeedType.ZONE_WARNING, slot = null, by = null, team = null),
            ),
        ),
        users = previewUsers,
    )
}

/** Anna stayed in to the end, Ben was out with more points. With [hasTeams] Anna and Clara play together against Ben and the bot. */
internal fun previewIoEndState(hasTeams: Boolean = false): IoLiveState {
    val state = previewIoState()
    val players = listOf(
        IoPlayerResult(0, "anna", points = 21, kills = 3, landTiles = 310),
        IoPlayerResult(1, "ben", points = 38, kills = 1, landTiles = 280),
        IoPlayerResult(2, "clara", points = 1, kills = 0, landTiles = 40),
        IoPlayerResult(3, null, points = 9, kills = 0, landTiles = 60),
    )
    val slots = state.match?.round?.slots.orEmpty().map { if (hasTeams) it.copy(team = it.slot % 2) else it }
    val teams = slots.groupBy { it.team }.map { (team, members) ->
        val score = members.sumOf { member -> players[member.slot].points }
        IoTeamResult(team = team, score = score, isAlive = team == 0, roundsWon = if (team == 0) 1 else 0)
    }
    return state.copy(
        match = state.match?.copy(
            round = state.match.round?.copy(slots = slots),
            end = IoResult(winnerTeam = 0, players = players, teams = teams),
        ),
    )
}

internal fun previewIoBreakState(): IoLiveState {
    val state = previewIoState()
    val teams = listOf(IoTeamResult(team = 0, score = 12, isAlive = true, roundsWon = 1), IoTeamResult(team = 1, score = 18, isAlive = false, roundsWon = 1))
    val result = IoResult(winnerTeam = 0, players = emptyList(), teams = teams, nextAt = 4_000L)
    return state.copy(match = state.match?.copy(round = state.match.round?.copy(round = 2, roundsToWin = 2), roundResult = result))
}

private fun previewRound(slots: List<IoSlot>) = IoRound(
    round = 1,
    startsAt = 0L,
    endsAt = 180_000L,
    protectionUntil = 5_000L,
    map = IoMap(
        size = PREVIEW_MAP_SIZE,
        radius = PREVIEW_RADIUS,
        tiles = List(PREVIEW_MAP_SIZE * PREVIEW_MAP_SIZE) { previewTile(it % PREVIEW_MAP_SIZE, it / PREVIEW_MAP_SIZE) },
        // Four quarters
        regionIds = List(PREVIEW_MAP_SIZE * PREVIEW_MAP_SIZE) {
            (if (it % PREVIEW_MAP_SIZE < 20) 0 else 1) + (if (it / PREVIEW_MAP_SIZE < 20) 0 else 2)
        },
        regions = listOf(IoRegion(0, 1, 12.5, 12.5), IoRegion(1, 2, 28.5, 12.5), IoRegion(2, 3, 12.5, 25.5), IoRegion(3, 5, 28.5, 28.5)),
    ),
    slots = slots,
    zone = listOf(IoZoneStep(startAt = 0L, endAt = 120_000L, fromRadius = PREVIEW_RADIUS, toRadius = 8.0)),
    tuning = IoTuning(tickMillis = 66, speed = 5.0, turnRate = 6.28, boostFactor = 1.6, hillFactor = 1.0, respawnMillis = 3_000),
)

private fun previewTile(x: Int, y: Int): IoTile = when {
    hypot(x + 0.5 - PREVIEW_MAP_SIZE / 2.0, y + 0.5 - PREVIEW_MAP_SIZE / 2.0) > PREVIEW_RADIUS -> IoTile.VOID
    x in 19..21 && y in 14..15 -> IoTile.LANDMARK
    x in 23..27 && y in 22..27 -> IoTile.FOREST
    x in 14..16 && y in 14..17 -> IoTile.WATER
    x in 21..24 && y in 30..32 -> IoTile.MOUNTAIN
    x in 18..22 && y in 26..29 -> IoTile.HILL
    x in 23..26 && y in 17..19 && (x + y) % 2 == 0 -> IoTile.HOUSE
    else -> IoTile.GRASS
}

private fun block(owner: Int, left: Int, top: Int, size: Int): List<List<Int>> =
    (top until top + size).map { row -> listOf(owner, row * PREVIEW_MAP_SIZE + left, size) }
