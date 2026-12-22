package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggguess

import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessLivePhoto
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessPlayerResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessRoundResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessStanding
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting

// Sample data for the previews of the live Schneaggguess screens only

internal fun previewGuessState(isDuel: Boolean = false) = GuessLiveState(
    ownUserId = "anna",
    lobby = previewLobbyState().lobby,
    match = GuessMatch(
        mode = if (isDuel) GuessMode.DUEL else GuessMode.POINTS,
        regionId = "AT-8",
        round = GuessRound(
            round = 2,
            rounds = if (isDuel) null else 5,
            photo = GuessLivePhoto(url = "", photographer = "mapper", panorama = false, compassAngle = 40.0),
            startsAt = 0L,
            endsAt = 60_000L,
            multiplier = if (isDuel) 1.5 else 1.0,
            guessedUserIds = setOf("ben"),
        ),
        standings = listOf(
            GuessStanding("ben", place = 1, totalPoints = 8120, health = if (isDuel) 6000 else null, eliminated = false),
            GuessStanding("anna", place = 2, totalPoints = 7430, health = if (isDuel) 4310 else null, eliminated = false),
            GuessStanding("clara", place = 3, totalPoints = 2100, health = if (isDuel) 900 else null, eliminated = false),
        ),
    ),
    mapStyle = MapStyleSetting.entries.first(),
    users = previewUsers,
    isPhotoLoaded = true,
)

internal fun previewGuessResultState(isDuel: Boolean = false): GuessLiveState {
    val state = previewGuessState(isDuel)
    val result = GuessRoundResult(
        round = 2,
        imageId = "1",
        position = LatLong(lat = 47.24, long = 9.6),
        mapillaryUrl = "",
        guesses = listOf(
            GuessPlayerResult("anna", LatLong(lat = 47.3, long = 9.7), points = 3900, timeMillis = 21_000, damage = 1540),
            GuessPlayerResult("ben", LatLong(lat = 47.25, long = 9.61), points = 4926, timeMillis = 34_000, damage = 0),
            GuessPlayerResult("clara", position = null, points = 0, timeMillis = null, damage = 5100),
        ),
        nextAt = 12_000L,
    )
    return state.copy(match = state.match?.copy(result = result))
}

internal fun previewGuessEndState(): GuessLiveState {
    val state = previewGuessState()
    return state.copy(match = state.match?.copy(end = GuessMatchEnd(winnerIds = setOf("ben"), countsForHighscore = true)))
}
