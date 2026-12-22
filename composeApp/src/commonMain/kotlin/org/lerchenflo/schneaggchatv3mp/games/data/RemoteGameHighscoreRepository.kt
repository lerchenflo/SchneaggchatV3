package org.lerchenflo.schneaggchatv3mp.games.data

import kotlin.uuid.Uuid
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.asEmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.map
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.games.data.remote.GameRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.BatchScoreEntryRequest
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SubmitGameScoreRequest
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SubmitGameScoresBatchRequest
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.toGlobalRankingEntry
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.toHighscoreEntry
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GlobalRankingEntry
import org.lerchenflo.schneaggchatv3mp.games.domain.HighscoreEntry
import org.lerchenflo.schneaggchatv3mp.games.domain.LeaderboardPeriod
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.OfflineQueue
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedAction
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedActionSender

class RemoteGameHighscoreRepository(
    private val gameRemoteDataSource: GameRemoteDataSource,
    private val offlineQueue: OfflineQueue,
) : GameHighscoreRepository, QueuedActionSender {

    override suspend fun getHighscores(
        game: GameId,
        difficulty: GameDifficulty,
        period: LeaderboardPeriod,
    ): DataResult<List<HighscoreEntry>, DataError> {
        return gameRemoteDataSource.getGameHighscores(game.name, difficulty.name, period.name).trackConnectivity().map { response ->
            response.entries.map { it.toHighscoreEntry() }
        }
    }

    override suspend fun getGlobalRanking(
        period: LeaderboardPeriod,
    ): DataResult<List<GlobalRankingEntry>, DataError> {
        return gameRemoteDataSource.getGlobalRanking(period.name).trackConnectivity().map { response ->
            response.entries.map { it.toGlobalRankingEntry() }
        }
    }

    override suspend fun submitScore(
        game: GameId,
        difficulty: GameDifficulty,
        score: Long,
        timeMillis: Long,
    ): EmptyDataResult<DataError> {
        // In-dev games have no real leaderboard yet - don't pollute it with test scores.
        if (game.indev) return DataResult.Success(Unit)

        return submitThroughQueue(game, difficulty, score, timeMillis, friendId = null)
    }

    override suspend fun submitFriendScore(
        game: GameId,
        difficulty: GameDifficulty,
        friendId: String,
        score: Long,
        timeMillis: Long,
    ): EmptyDataResult<DataError> {
        if (game.indev) return DataResult.Success(Unit)

        return submitThroughQueue(game, difficulty, score, timeMillis, friendId)
    }

    override suspend fun submitSchneaggguessScore(game: SchneaggguessGame): EmptyDataResult<DataError> = offlineQueue.submit(
        QueuedAction.GameScore(
            playId = Uuid.random().toString(),
            game = GameId.SCHNEAGGGUESS,
            difficulty = GameDifficulty.MEDIUM,
            score = game.totalPoints.toLong(),
            timeMillis = game.totalTimeMillis,
            regionId = game.regionId.takeUnless { game.isDaily },
            dailyDay = game.dailyDay,
        )
    ).asEmptyDataResult()

    private suspend fun submitThroughQueue(
        game: GameId,
        difficulty: GameDifficulty,
        score: Long,
        timeMillis: Long,
        friendId: String?,
    ): EmptyDataResult<DataError> = offlineQueue.submit(
        QueuedAction.GameScore(
            playId = Uuid.random().toString(),
            game = game,
            difficulty = difficulty,
            score = score,
            timeMillis = timeMillis,
            friendId = friendId,
        )
    ).asEmptyDataResult()

    override suspend fun submitBatchScores(
        game: GameId,
        difficulty: GameDifficulty,
        scores: Map<String, Long>,
    ): EmptyDataResult<DataError> {
        if (game.indev || scores.isEmpty()) return DataResult.Success(Unit)

        return gameRemoteDataSource.submitGameScoresBatch(
            SubmitGameScoresBatchRequest(
                gameId = game.name,
                difficulty = difficulty.name,
                scores = scores.map { (userId, score) -> BatchScoreEntryRequest(userId = userId, score = score) },
            )
        ).trackConnectivity().asEmptyDataResult()
    }

    // ─── Offline queue sender ─────────────────────────────────────────────────

    override fun handles(action: QueuedAction): Boolean = action is QueuedAction.GameScore

    override suspend fun send(action: QueuedAction): EmptyDataResult<DataError> {
        val result = action as? QueuedAction.GameScore
            ?: return DataResult.Error(DataError.BadRequest(debugInfo = "Not a game score: $action"))
        return if (result.friendId == null) sendOwnScore(result) else sendFriendScore(result, result.friendId)
    }

    private suspend fun sendOwnScore(result: QueuedAction.GameScore): EmptyDataResult<DataError> =
        gameRemoteDataSource.submitGameScore(
            SubmitGameScoreRequest(
                gameId = result.game.name,
                difficulty = result.difficulty.name,
                score = result.score,
                timeMillis = result.timeMillis,
                regionId = result.regionId,
                dailyDay = result.dailyDay,
            )
        ).asEmptyDataResult()

    /** The batch endpoint: the server only allows it for accepted friends and games that permit friend scores. */
    private suspend fun sendFriendScore(result: QueuedAction.GameScore, friendId: String): EmptyDataResult<DataError> =
        gameRemoteDataSource.submitGameScoresBatch(
            SubmitGameScoresBatchRequest(
                gameId = result.game.name,
                difficulty = result.difficulty.name,
                scores = listOf(BatchScoreEntryRequest(userId = friendId, score = result.score, timeMillis = result.timeMillis)),
            )
        ).asEmptyDataResult()
}
