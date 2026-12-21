package org.lerchenflo.schneaggchatv3mp.games.data.remote

import io.ktor.client.HttpClient
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.datasource.network.ServerClient
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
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
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.LeaderboardPeriod

private const val BASE = "/games/schneaggguess"

/** [SchneaggguessRemoteDataSource] over Ktor, against the server URL from [Preferencemanager]. */
class KtorSchneaggguessRemoteDataSource(
    httpClient: HttpClient,
    preferenceManager: Preferencemanager,
    loggingRepository: Logger,
) : SchneaggguessRemoteDataSource {

    private val server = ServerClient(httpClient, preferenceManager, loggingRepository)

    override suspend fun getRegions(knownVersion: String?): DataResult<SchneaggguessRegionsResponse, DataError> {
        val versionQuery = knownVersion?.let { "?version=$it" }.orEmpty()
        return server.safeGet(endpoint = "$BASE/regions$versionQuery")
    }

    override suspend fun startGame(request: SchneaggguessStartRequest): DataResult<SchneaggguessStartResponse, DataError> {
        return server.safePost(endpoint = "$BASE/start", body = request)
    }

    override suspend fun startDaily(): DataResult<SchneaggguessDailyStartResponse, DataError> {
        return server.safePost(endpoint = "$BASE/daily/start", body = "")
    }

    override suspend fun submitDailyGuess(
        request: SchneaggguessDailyGuessRequest,
    ): DataResult<SchneaggguessDailyGuessResponse, DataError> {
        return server.safePost(endpoint = "$BASE/daily/guess", body = request)
    }

    override suspend fun getDailyFriendGuesses(day: Long, round: Int): DataResult<List<SchneaggguessFriendGuessResponse>, DataError> {
        return server.safeGet(endpoint = "$BASE/daily/friends?day=$day&round=$round")
    }

    override suspend fun getDailyRanking(day: Long): DataResult<SchneaggguessDailyRankingResponse, DataError> {
        return server.safeGet(endpoint = "$BASE/daily/ranking?day=$day")
    }

    override suspend fun getRegionOverview(): DataResult<List<SchneaggguessRegionOverviewResponse>, DataError> {
        return server.safeGet(endpoint = "$BASE/overview")
    }

    override suspend fun getRegionHighscores(regionId: String): DataResult<HighscoresResponse, DataError> {
        return server.safeGet(
            endpoint = "/games/highscores?gameid=${GameId.SCHNEAGGGUESS.name}" +
                "&difficulty=${GameDifficulty.MEDIUM.name}&period=${LeaderboardPeriod.ALL_TIME.name}&regionId=$regionId"
        )
    }
}
