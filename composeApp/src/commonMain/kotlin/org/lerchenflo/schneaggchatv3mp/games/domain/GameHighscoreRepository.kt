package org.lerchenflo.schneaggchatv3mp.games.domain

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame

/** Server leaderboards: reading boards and submitting finished runs. */
interface GameHighscoreRepository {

    suspend fun getHighscores(
        game: GameId,
        difficulty: GameDifficulty,
        period: LeaderboardPeriod = LeaderboardPeriod.ALL_TIME,
    ): DataResult<List<HighscoreEntry>, DataError>

    /** Cross-game leaderboard over all games and difficulties. */
    suspend fun getGlobalRanking(
        period: LeaderboardPeriod = LeaderboardPeriod.ALL_TIME,
    ): DataResult<List<GlobalRankingEntry>, DataError>

    /**
     * Through the offline queue: a game played without internet is sent when the connection is back.
     * It counts for the day / week it reaches the server.
     */
    suspend fun submitScore(
        game: GameId,
        difficulty: GameDifficulty,
        score: Long,
        timeMillis: Long,
    ): EmptyDataResult<DataError>

    /**
     * Submits [score] for the friend [friendId] - a friend who rode along in the player's run
     * (Schneagg Rodeo). Through the offline queue, like [submitScore].
     */
    suspend fun submitFriendScore(
        game: GameId,
        difficulty: GameDifficulty,
        friendId: String,
        score: Long,
        timeMillis: Long,
    ): EmptyDataResult<DataError>

    /**
     * A finished Schneaggguess game on its region board, or a daily on the daily board (the server
     * also counts it for Vorarlberg). Through the offline queue; a daily the server already has (409)
     * is dropped silently.
     */
    suspend fun submitSchneaggguessScore(game: SchneaggguessGame): EmptyDataResult<DataError>

    /**
     * Uploads the results of a shared-device game for several platform users at once.
     * [scores] maps user id to score. Only call this after the user explicitly agreed to upload.
     * Online only, not through the offline queue: these games count wins, so a repeat would count twice.
     */
    suspend fun submitBatchScores(
        game: GameId,
        difficulty: GameDifficulty,
        scores: Map<String, Long>,
    ): EmptyDataResult<DataError>
}
