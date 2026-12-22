package org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.games.domain.HighscoreEntry
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.SubmitOutcome
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong

interface SchneaggguessRepository {

    /** The list stored on this device, then every newer one; nothing until there is a list. */
    fun observeRegions(): Flow<List<SchneaggguessRegion>>

    /** Asks the server whether the list changed; a new one is stored and reaches [observeRegions]. */
    suspend fun refreshRegions(): EmptyDataResult<DataError>

    /** The stored list without asking the server; loaded only when this device has none yet. */
    suspend fun getRegions(): DataResult<List<SchneaggguessRegion>, DataError>

    /** 5 fresh photos in [region]; the server skips the player's last 50 photos there. */
    suspend fun startGame(region: SchneaggguessRegion): DataResult<SchneaggguessGame, DataError>

    /** Uses today's daily up on every device; a later call resumes the same attempt. */
    suspend fun startDaily(dailyRegion: SchneaggguessRegion): DataResult<SchneaggguessDailyAttempt, DataError>

    /** [SubmitOutcome.SENT] once the server has it, [SubmitOutcome.WAITING] while it waits in the offline queue. */
    suspend fun submitDailyGuess(day: Long, guess: SchneaggguessGuess): DataResult<SubmitOutcome, DataError>

    /** Everyone else who guessed [round], friends first, at most 50; refused until the player guessed it too. */
    suspend fun getDailyGuesses(day: Long, round: Int): DataResult<List<SchneaggguessPlayerGuess>, DataError>

    /** Finished dailies of everyone on [day]. */
    suspend fun getDailyRanking(day: Long): DataResult<List<HighscoreEntry>, DataError>

    suspend fun getRegionOverview(): DataResult<List<SchneaggguessRegionOverview>, DataError>

    /** All-time board of one region. */
    suspend fun getRegionLeaderboard(regionId: String): DataResult<List<HighscoreEntry>, DataError>
}

data class SchneaggguessDailyAttempt(
    val game: SchneaggguessGame,
    /** The total already reached the boards, the daily is over for today. */
    val scoreSubmitted: Boolean,
) {
    val isOver: Boolean get() = scoreSubmitted || game.isFinished
}

data class SchneaggguessPlayerGuess(
    val userId: String,
    val position: LatLong,
    val points: Int,
    val timeMillis: Long,
)

/** The player's best game and place in a region and the region's all-time #1 (the king). */
data class SchneaggguessRegionOverview(
    val regionId: String,
    val myBestScore: Long?,
    val myBestTimeMillis: Long?,
    /** Place on the region's all-time board, 1 is the best; null without a game there. */
    val myRank: Int?,
    val playerCount: Int,
    val kingUserId: String?,
    val kingScore: Long?,
) {
    val conquestTier: ConquestTier get() = ConquestTier.of(rank = myRank, playerCount = playerCount)
}
