package org.lerchenflo.schneaggchatv3mp.games.data.remote

import io.ktor.client.HttpClient
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.datasource.network.ServerClient
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.GameScoreResponse
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.GlobalRankingResponse
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.HighscoresResponse
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.LiveOverviewResponse
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.RecapResponse
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SubmitGameScoreRequest
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SubmitGameScoresBatchRequest

/** [GameRemoteDataSource] over Ktor, against the server URL from [Preferencemanager]. */
class KtorGameRemoteDataSource(
    httpClient: HttpClient,
    preferenceManager: Preferencemanager,
    loggingRepository: Logger,
) : GameRemoteDataSource {

    private val server = ServerClient(httpClient, preferenceManager, loggingRepository)

    override suspend fun getGameHighscores(gameId: String, difficulty: String, period: String): DataResult<HighscoresResponse, DataError> {
        return server.safeGet(endpoint = "/games/highscores?gameid=$gameId&difficulty=$difficulty&period=$period")
    }

    override suspend fun getGlobalRanking(period: String): DataResult<GlobalRankingResponse, DataError> {
        return server.safeGet(endpoint = "/games/globalranking?period=$period")
    }

    override suspend fun submitGameScore(
        request: SubmitGameScoreRequest,
    ): DataResult<GameScoreResponse, DataError> {
        return server.safePost(
            endpoint = "/games/upsert",
            body = request)
    }

    override suspend fun submitGameScoresBatch(
        request: SubmitGameScoresBatchRequest,
    ): DataResult<List<GameScoreResponse>, DataError> {
        return server.safePost(
            endpoint = "/games/upsertbatch",
            body = request)
    }

    override suspend fun getLiveOverview(): DataResult<LiveOverviewResponse, DataError> = server.safeGet(endpoint = "/games/live/overview")

    override suspend fun getRecap(year: Int?): DataResult<RecapResponse, DataError> {
        val endpoint = if (year != null) "/recap?year=$year" else "/recap"
        return server.safeGet(endpoint)
    }
}
