package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CarReport
import org.lerchenflo.schneaggchatv3mp.games.domain.live.DriverStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerOverview
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.CarState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.START_SPEED
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Brennerautobahn only

internal const val PREVIEW_RACER_NOW = 30_000L

private fun previewReport(place: Double) = CarReport(at = PREVIEW_RACER_NOW, state = CarState(x = 5.25, place = place, speed = 2 * START_SPEED, sideways = 0.0))

internal fun previewRacerState(): RacerLiveState {
    val match = RacerMatch(
        overview = RacerOverview(
            startsAt = 0,
            finish = 5_000.0,
            hasDrift = true,
            drivers = listOf(DriverStatus("anna", CarLook(0, 0), health = 52), DriverStatus("ben", CarLook(1, 1)), DriverStatus("clara", CarLook(2, 2), outAt = 21_000)),
        ),
        reports = mapOf("anna" to previewReport(1_310.0), "ben" to previewReport(1_620.0), "clara" to previewReport(700.0)),
    )
    return RacerLiveState(
        ownUserId = "anna",
        lobby = previewLobbyState().lobby,
        overview = match.overview,
        race = RacerRace(match, ownUserId = "anna", serverNow = PREVIEW_RACER_NOW, send = {}),
        users = previewUsers,
        pingMillis = 42,
    )
}

internal fun previewGarageState(): RacerLiveState {
    val lobby = previewLobbyState().lobby
    val members = lobby?.members.orEmpty().mapIndexed { index, member -> member.copy(look = LiveLook(model = index, paint = index)) }
    return RacerLiveState(ownUserId = "anna", lobby = lobby?.copy(members = members), ownCar = CarLook(model = 1, paint = 2), users = previewUsers)
}

internal val previewRacerEnd = RacerEnd(
    winnerIds = listOf("ben"),
    standings = listOf(
        RacerStanding("ben", place = 1, metres = 5_000, millis = 96_400, rams = 2, closePasses = 7, isOut = false),
        RacerStanding("anna", place = 2, metres = 5_000, millis = 99_100, rams = 4, closePasses = 5, isOut = false),
        RacerStanding("clara", place = 3, metres = 700, millis = null, rams = 0, closePasses = 1, isOut = true),
    ),
)
