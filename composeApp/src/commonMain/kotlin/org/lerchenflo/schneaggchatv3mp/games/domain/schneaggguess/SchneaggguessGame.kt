package org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.utilities.geo.distanceMeters

/** One round's photo; [url] points straight at Mapillary's image server and stops working at [urlExpiresAt]. */
@Serializable
data class SchneaggguessPhoto(
    val imageId: String,
    val url: String,
    val position: LatLong,
    val photographer: String,
    /** The photo's page on mapillary.com, opened from the photo credit. */
    val mapillaryUrl: String,
    val urlExpiresAt: Long,
    /** A 360° equirectangular photo (2:1) for the look-around view; false = a flat photo. */
    val panorama: Boolean = false,
    /** Degrees clockwise from north the photo's centre faces; null = unknown, no compass. */
    val compassAngle: Double? = null,
    /** Mapillary's corrected camera rotation, only sent when the camera was tilted enough to level the photo: see PanoramaView. */
    val rotation: List<Double>? = null,
    /** The same photo in full size, several MB: swapped in for [url] once it is loaded. Also stops working at [urlExpiresAt]. */
    val originalUrl: String? = null,
)

@Serializable
data class SchneaggguessGuess(
    /** 1-based, as the server counts daily rounds. */
    val round: Int,
    val position: LatLong,
    val points: Int,
    /** From 'photo visible' until 'Guess' was tapped, without pauses. */
    val timeMillis: Long,
)

/**
 * A running game of 5 rounds in one region, or the daily challenge when [dailyDay] is set
 * (epoch millis of 00:00 Europe/Vienna, as the server sends it).
 */
@Serializable
data class SchneaggguessGame(
    val regionId: String,
    val diagonalMeters: Long,
    val photos: List<SchneaggguessPhoto>,
    val guesses: List<SchneaggguessGuess> = emptyList(),
    val dailyDay: Long? = null,
) {
    val isDaily: Boolean get() = dailyDay != null

    val isFinished: Boolean get() = guesses.size >= photos.size

    /** 1-based number of the round being played (or the last one once finished). */
    val currentRound: Int get() = (guesses.size + 1).coerceAtMost(photos.size)

    val currentPhoto: SchneaggguessPhoto? get() = photos.getOrNull(guesses.size)

    val totalPoints: Int get() = guesses.sumOf { it.points }

    val totalTimeMillis: Long get() = guesses.sumOf { it.timeMillis }

    fun withGuess(position: LatLong, timeMillis: Long): SchneaggguessGame {
        val photo = currentPhoto ?: return this
        val guess = SchneaggguessGuess(
            round = guesses.size + 1,
            position = position,
            points = roundPoints(distanceMeters(position, photo.position), diagonalMeters),
            timeMillis = timeMillis,
        )
        return copy(guesses = guesses + guess)
    }

    val playedRounds: List<SchneaggguessPlayedRound>
        get() = guesses.mapNotNull { guess ->
            val photo = photos.getOrNull(guess.round - 1) ?: return@mapNotNull null
            SchneaggguessPlayedRound(guess, photo, distanceMeters(guess.position, photo.position))
        }

    /** Null while [round] is unplayed. */
    fun playedRound(round: Int): SchneaggguessPlayedRound? = playedRounds.firstOrNull { it.guess.round == round }

    /** A resumed game whose photo URLs no longer load is dropped (they expire after about 30 days). */
    fun hasExpiredPhotos(nowMillis: Long): Boolean = photos.any { it.urlExpiresAt <= nowMillis }
}

/** A guess together with its photo, for the round result and the end-of-game map. */
data class SchneaggguessPlayedRound(
    val guess: SchneaggguessGuess,
    val photo: SchneaggguessPhoto,
    val distanceMeters: Double,
)
