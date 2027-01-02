package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggguess

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessPlayerResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessRoundResult
import org.lerchenflo.schneaggchatv3mp.games.domain.live.GuessStanding
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveRole
import org.lerchenflo.schneaggchatv3mp.games.domain.live.computerNumberOf
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPhoto
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPlayedRound
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LIVE_PINS_SETTING
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.SchneaggguessLivePin
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.SchneaggguessPlayerPin
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.utilities.geo.distanceMeters

enum class GuessLiveStep { LOADING, GUESSING, ROUND_RESULT, MATCH_END }

/** One line of a round's result: [distanceMeters] null without a guess. */
data class GuessResultRow(
    val userId: String,
    val user: UserIdentity?,
    val isOwn: Boolean,
    val result: GuessPlayerResult,
    val distanceMeters: Double?,
    val standing: GuessStanding?,
)

@Stable
data class GuessLiveState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the first round: the server loads the photos. */
    val match: GuessMatch? = null,
    val region: SchneaggguessRegion? = null,
    /** Null until the setting is read; the maps wait for it. */
    val mapStyle: MapStyleSetting? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    val friendIds: Set<String> = emptySet(),
    /** Placed on the map but not confirmed yet. */
    val pendingGuess: LatLong? = null,
    val isPhotoLoaded: Boolean = false,
    val photoLoadFailed: Boolean = false,
    /** Bumped by Retry so the photo is requested again. */
    val photoLoadAttempt: Int = 0,
    /** Round whose result the player is done with, while the others still look. */
    val continuedRound: Int? = null,
    /** The final standings follow the last round's result. */
    val isEndShown: Boolean = false,
) {
    val step: GuessLiveStep
        get() = when {
            match == null -> GuessLiveStep.LOADING
            match.end != null && (isEndShown || match.result == null) -> GuessLiveStep.MATCH_END
            match.result != null -> GuessLiveStep.ROUND_RESULT
            match.round != null -> GuessLiveStep.GUESSING
            else -> GuessLiveStep.LOADING
        }

    val isDuel: Boolean get() = match?.mode == GuessMode.DUEL

    val ownStanding: GuessStanding? get() = match?.standing(ownUserId)

    val isPlayer: Boolean get() = lobby?.member(ownUserId)?.role == LiveRole.PLAYER

    /** Still in the match, not just looking on. */
    val isPlaying: Boolean get() = isPlayer && ownStanding?.eliminated != true

    /** Older servers don't have the setting. */
    private val hasLivePins: Boolean get() = lobby?.settings?.get(LIVE_PINS_SETTING) == "true"

    val sendsLivePins: Boolean get() = isPlaying && hasLivePins

    val seesLivePins: Boolean get() = !isPlaying && hasLivePins

    /** Where everyone's pin is right now, for who watches. */
    val livePins: List<SchneaggguessLivePin>
        get() {
            val round = match?.round ?: return emptyList()
            return round.livePins.mapNotNull { (userId, position) ->
                users[userId]?.let { SchneaggguessLivePin(player = it, position = position, isConfirmed = userId in round.guessedUserIds) }
            }
        }

    val myGuess: LatLong? get() = match?.round?.myGuess

    val canGuess: Boolean get() = isPlaying && myGuess == null && pendingGuess != null

    /** How many are expected to guess: a lost connection or an eliminated player holds nobody up. */
    val guesserCount: Int
        get() = match?.standings.orEmpty().count { !it.eliminated && (hasGuessed(it.userId) || isThere(it.userId)) }

    private fun hasGuessed(userId: String): Boolean = match?.round?.guessedUserIds.orEmpty().contains(userId)

    /** Computer players are no members of the lobby. */
    private fun isThere(userId: String): Boolean = computerNumberOf(userId) != null || lobby?.member(userId)?.connected == true

    /** The own guess with its photo spot, for the shared result map; null without a guess. */
    val ownPlayedRound: SchneaggguessPlayedRound?
        get() {
            val round = match?.round ?: return null
            val result = match.result ?: return null
            val own = result.guesses.find { it.userId == ownUserId } ?: return null
            val position = own.position ?: return null
            return SchneaggguessPlayedRound(
                guess = SchneaggguessGuess(result.round, position, own.points, own.timeMillis ?: 0L),
                photo = round.toPhoto(result),
                distanceMeters = distanceMeters(position, result.position),
            )
        }

    /** Everyone else's guess of the finished round. */
    val playerPins: List<SchneaggguessPlayerPin>
        get() {
            val result = match?.result ?: return emptyList()
            return result.guesses.filter { it.userId != ownUserId }.mapNotNull { guess ->
                val player = users[guess.userId] ?: return@mapNotNull null
                val position = guess.position ?: return@mapNotNull null
                SchneaggguessPlayerPin(
                    round = result.round,
                    player = player,
                    isFriend = guess.userId in friendIds,
                    guess = position,
                    actual = result.position,
                    points = guess.points,
                    distanceMeters = distanceMeters(position, result.position),
                )
            }
        }

    /** The finished round, best guess first. */
    val resultRows: List<GuessResultRow>
        get() {
            val result = match?.result ?: return emptyList()
            return result.guesses.sortedByDescending { it.points }.map { guess ->
                GuessResultRow(
                    userId = guess.userId,
                    user = users[guess.userId],
                    isOwn = guess.userId == ownUserId,
                    result = guess,
                    distanceMeters = guess.position?.let { distanceMeters(it, result.position) },
                    standing = match.standing(guess.userId),
                )
            }
        }
}

/** Stands for a photo spot the server keeps secret; nothing shows it. */
private val SECRET_POSITION = LatLong(lat = 0.0, long = 0.0)

/** The round's photo for the shared photo view; spot and Mapillary page are only known with the [result]. */
fun GuessRound.toPhoto(result: GuessRoundResult? = null) = SchneaggguessPhoto(
    imageId = result?.imageId ?: "live-round-$round",
    url = photo.url,
    position = result?.position ?: SECRET_POSITION,
    photographer = photo.photographer,
    mapillaryUrl = result?.mapillaryUrl.orEmpty(),
    urlExpiresAt = Long.MAX_VALUE,
    panorama = photo.panorama,
    compassAngle = photo.compassAngle,
    rotation = photo.rotation,
    originalUrl = photo.originalUrl,
)

sealed interface GuessLiveAction {
    data object OnPhotoLoaded : GuessLiveAction
    data object OnPhotoLoadFailed : GuessLiveAction
    data object OnPhotoRetryClick : GuessLiveAction
    data class OnMapClick(val position: LatLong) : GuessLiveAction
    data object OnGuessClick : GuessLiveAction

    /** On from a round's result: to the next round, or to the final standings after the last one. */
    data object OnContinueClick : GuessLiveAction
    data object OnPlayAgainClick : GuessLiveAction
    data object OnBackToLobbyClick : GuessLiveAction
}
