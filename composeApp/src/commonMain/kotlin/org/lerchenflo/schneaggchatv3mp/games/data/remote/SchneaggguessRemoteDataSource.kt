package org.lerchenflo.schneaggchatv3mp.games.data.remote

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.HighscoresResponse
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SchneaggguessDailyGuessRequest
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SchneaggguessDailyGuessResponse
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SchneaggguessDailyRankingResponse
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SchneaggguessDailyStartResponse
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SchneaggguessFriendGuessResponse
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SchneaggguessRegionOverviewResponse
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SchneaggguessRegionsResponse
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SchneaggguessStartRequest
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SchneaggguessStartResponse

/** Server calls of the Schneaggguess geo guesser; the score itself goes through the normal games upsert. */
interface SchneaggguessRemoteDataSource {

    suspend fun getRegions(knownVersion: String?): DataResult<SchneaggguessRegionsResponse, DataError>

    suspend fun startGame(request: SchneaggguessStartRequest): DataResult<SchneaggguessStartResponse, DataError>

    /** The first call of the day uses the daily up; later calls return the same attempt. */
    suspend fun startDaily(): DataResult<SchneaggguessDailyStartResponse, DataError>

    suspend fun submitDailyGuess(request: SchneaggguessDailyGuessRequest): DataResult<SchneaggguessDailyGuessResponse, DataError>

    /** 403 until the caller guessed [round] themselves. */
    suspend fun getDailyFriendGuesses(day: Long, round: Int): DataResult<List<SchneaggguessFriendGuessResponse>, DataError>

    suspend fun getDailyRanking(day: Long): DataResult<SchneaggguessDailyRankingResponse, DataError>

    suspend fun getRegionOverview(): DataResult<List<SchneaggguessRegionOverviewResponse>, DataError>

    /** All-time board of one region. */
    suspend fun getRegionHighscores(regionId: String): DataResult<HighscoresResponse, DataError>
}
