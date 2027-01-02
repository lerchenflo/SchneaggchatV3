package org.lerchenflo.schneaggchatv3mp.games.data.live

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessLivePhoto
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessMatchEnd
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessPin
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessPlayerResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessRoundResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessStanding
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong

/** Schneaggguess live, server to app. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface GuessFrame {
    @Serializable
    @SerialName("roundStart")
    data class RoundStart(
        val round: Int,
        val rounds: Int? = null,
        val mode: String,
        val regionId: String,
        val photo: PhotoDto,
        val startsAt: Long,
        val endsAt: Long,
        val multiplier: Double = 1.0,
        val standings: List<StandingDto> = emptyList(),
    ) : GuessFrame

    @Serializable
    @SerialName("guessed")
    data class Guessed(val round: Int, val userId: String, val endsAt: Long) : GuessFrame

    /** A player set or moved their pin; only for who watches. */
    @Serializable
    @SerialName("pin")
    data class Pin(val round: Int, val userId: String, val lat: Double, val long: Double) : GuessFrame

    @Serializable
    @SerialName("roundEnd")
    data class RoundEnd(
        val round: Int,
        val imageId: String = "",
        val lat: Double,
        val long: Double,
        val mapillaryUrl: String = "",
        val guesses: List<GuessDto> = emptyList(),
        val standings: List<StandingDto> = emptyList(),
        val nextAt: Long? = null,
    ) : GuessFrame

    /** For everyone who comes into a running match. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val round: Int,
        val rounds: Int? = null,
        val mode: String,
        val regionId: String,
        val photo: PhotoDto,
        val startsAt: Long,
        val endsAt: Long,
        val multiplier: Double = 1.0,
        val standings: List<StandingDto> = emptyList(),
        val guessedUserIds: List<String> = emptyList(),
        val myGuess: PositionDto? = null,
        val pins: List<PinDto> = emptyList(),
        val lastRoundEnd: RoundEnd? = null,
    ) : GuessFrame

    @Serializable
    @SerialName("matchEnd")
    data class MatchEnd(
        val mode: String,
        val regionId: String,
        val winnerIds: List<String> = emptyList(),
        val standings: List<StandingDto> = emptyList(),
        val countsForHighscore: Boolean = false,
    ) : GuessFrame
}

/** Schneaggguess, app to server. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("t")
sealed interface GuessInput {
    @Serializable
    @SerialName("guess")
    data class Guess(val round: Int, val lat: Double, val long: Double) : GuessInput

    @Serializable
    @SerialName("pin")
    data class Pin(val round: Int, val lat: Double, val long: Double) : GuessInput

    @Serializable
    @SerialName("continue")
    data class Continue(val round: Int) : GuessInput
}

@Serializable
data class PhotoDto(
    val url: String,
    val photographer: String = "",
    val panorama: Boolean = false,
    val compassAngle: Double? = null,
    val rotation: List<Double>? = null,
    val originalUrl: String? = null,
)

@Serializable
data class PositionDto(val lat: Double, val long: Double)

@Serializable
data class PinDto(val userId: String, val lat: Double, val long: Double)

@Serializable
data class GuessDto(
    val userId: String,
    val lat: Double? = null,
    val long: Double? = null,
    val points: Int = 0,
    val timeMillis: Long? = null,
    val damage: Int = 0,
)

@Serializable
data class StandingDto(
    val userId: String,
    val place: Int,
    val totalPoints: Int = 0,
    val health: Int? = null,
    val eliminated: Boolean = false,
)

/** The match after [frame]; frames about a match this device knows nothing of change nothing. */
fun GuessMatch?.after(frame: GuessFrame): GuessMatch? = when (frame) {
    is GuessFrame.RoundStart -> frame.toMatch()
    is GuessFrame.Snapshot -> frame.toMatch()
    is GuessFrame.Guessed -> this?.withGuessed(frame.round, frame.userId, frame.endsAt)
    is GuessFrame.Pin -> this?.withLivePin(frame.round, frame.userId, LatLong(lat = frame.lat, long = frame.long))
    is GuessFrame.RoundEnd -> this?.copy(result = frame.toRoundResult(), standings = frame.standings.toStandings())
    is GuessFrame.MatchEnd -> GuessMatch(
        mode = guessModeOf(frame.mode),
        regionId = frame.regionId,
        round = this?.round,
        standings = frame.standings.toStandings(),
        result = this?.result,
        end = GuessMatchEnd(winnerIds = frame.winnerIds.toSet(), countsForHighscore = frame.countsForHighscore),
    )
}

fun GuessPin.toInput(): GuessInput = GuessInput.Pin(round = round, lat = position.lat, long = position.long)

private fun GuessFrame.RoundStart.toMatch() = GuessMatch(
    mode = guessModeOf(mode),
    regionId = regionId,
    round = GuessRound(round, rounds, photo.toPhoto(), startsAt, endsAt, multiplier),
    standings = standings.toStandings(),
)

private fun GuessFrame.Snapshot.toMatch() = GuessMatch(
    mode = guessModeOf(mode),
    regionId = regionId,
    round = GuessRound(
        round = round,
        rounds = rounds,
        photo = photo.toPhoto(),
        startsAt = startsAt,
        endsAt = endsAt,
        multiplier = multiplier,
        guessedUserIds = guessedUserIds.toSet(),
        myGuess = myGuess?.let { LatLong(lat = it.lat, long = it.long) },
        livePins = pins.associate { it.userId to LatLong(lat = it.lat, long = it.long) },
    ),
    standings = standings.toStandings(),
    // An older round's result is over, its follower is already running
    result = lastRoundEnd?.takeIf { it.round == round }?.toRoundResult(),
)

private fun GuessFrame.RoundEnd.toRoundResult() = GuessRoundResult(
    round = round,
    imageId = imageId,
    position = LatLong(lat = lat, long = long),
    mapillaryUrl = mapillaryUrl,
    guesses = guesses.map { it.toPlayerResult() },
    nextAt = nextAt,
)

private fun GuessDto.toPlayerResult() = GuessPlayerResult(
    userId = userId,
    position = if (lat != null && long != null) LatLong(lat = lat, long = long) else null,
    points = points,
    timeMillis = timeMillis,
    damage = damage,
)

private fun PhotoDto.toPhoto() = GuessLivePhoto(url, photographer, panorama, compassAngle, rotation, originalUrl)

private fun List<StandingDto>.toStandings() =
    map { GuessStanding(it.userId, it.place, it.totalPoints, it.health, it.eliminated) }

private fun guessModeOf(wireName: String): GuessMode = GuessMode.entries.find { it.name == wireName } ?: GuessMode.POINTS
