package org.lerchenflo.schneaggchatv3mp.games.domain.live

import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPhoto
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong

/** Health everyone starts a duel with. */
const val GUESS_DUEL_HEALTH = 6000

enum class GuessMode { POINTS, DUEL }

/** The photo of a live round. Where it was taken stays on the server until the round is over. */
data class GuessLivePhoto(
    val url: String,
    val photographer: String,
    val panorama: Boolean,
    val compassAngle: Double?,
    /** As in [SchneaggguessPhoto], like [originalUrl]. */
    val rotation: List<Double>? = null,
    val originalUrl: String? = null,
)

data class GuessStanding(
    val userId: String,
    val place: Int,
    val totalPoints: Int,
    /** Only in a duel. */
    val health: Int?,
    val eliminated: Boolean,
)

data class GuessRound(
    val round: Int,
    /** Null when the number of rounds isn't fixed (duel). */
    val rounds: Int?,
    val photo: GuessLivePhoto,
    val startsAt: Long,
    /** Moves forward in a rush game after the first guess. */
    val endsAt: Long,
    /** How much a point costs in a duel; grows in later rounds. */
    val multiplier: Double,
    val guessedUserIds: Set<String> = emptySet(),
    val myGuess: LatLong? = null,
    /** By user id, where everyone's pin is right now. Only the server's watchers get them. */
    val livePins: Map<String, LatLong> = emptyMap(),
)

/** The own pin was set or moved, not confirmed yet. */
data class GuessPin(val round: Int, val position: LatLong) : LiveMove

/** [position] null: no guess in time. */
data class GuessPlayerResult(
    val userId: String,
    val position: LatLong?,
    val points: Int,
    val timeMillis: Long?,
    val damage: Int,
)

data class GuessRoundResult(
    val round: Int,
    val imageId: String,
    val position: LatLong,
    val mapillaryUrl: String,
    val guesses: List<GuessPlayerResult>,
    /** Server time of the next round, null after the last one. */
    val nextAt: Long?,
)

data class GuessMatchEnd(val winnerIds: Set<String>, val countsForHighscore: Boolean)

/** Schneaggguess live. [result] is set between two rounds, [end] once the match is over. */
data class GuessMatch(
    val mode: GuessMode,
    val regionId: String,
    /** Null only when the user came back into a lobby whose match is already over. */
    val round: GuessRound?,
    val standings: List<GuessStanding>,
    val result: GuessRoundResult? = null,
    val end: GuessMatchEnd? = null,
) : LiveMatch {

    fun standing(userId: String): GuessStanding? = standings.find { it.userId == userId }

    fun withGuessed(round: Int, userId: String, endsAt: Long): GuessMatch = updateRound(round) {
        it.copy(guessedUserIds = it.guessedUserIds + userId, endsAt = endsAt)
    }

    fun withLivePin(round: Int, userId: String, position: LatLong): GuessMatch = updateRound(round) {
        it.copy(livePins = it.livePins + (userId to position))
    }

    /** Shown at once, the server confirms it with [withGuessed]. */
    fun withMyGuess(round: Int, position: LatLong): GuessMatch = updateRound(round) { it.copy(myGuess = position) }

    /** The server refused the guess, so the player can place another one. */
    fun withoutMyGuess(): GuessMatch = round?.let { current -> updateRound(current.round) { it.copy(myGuess = null) } } ?: this

    private fun updateRound(number: Int, change: (GuessRound) -> GuessRound): GuessMatch {
        val current = round?.takeIf { it.round == number } ?: return this
        return copy(round = change(current))
    }
}
