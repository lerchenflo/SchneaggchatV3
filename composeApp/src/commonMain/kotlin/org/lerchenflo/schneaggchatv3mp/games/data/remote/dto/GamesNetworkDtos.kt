package org.lerchenflo.schneaggchatv3mp.games.data.remote.dto

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/** Schneaggguess sends exactly one of [regionId] / [dailyDay]; every other game leaves both out. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SubmitGameScoreRequest(
    val gameId: String,
    val difficulty: String,
    val score: Long,
    val timeMillis: Long,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val regionId: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val dailyDay: Long? = null,
)

@Serializable
data class BatchScoreEntryRequest(
    val userId: String,
    val score: Long,
    val timeMillis: Long = 0,
)

/** Results of a shared-device game; the server only accepts the requester and their friends. */
@Serializable
data class SubmitGameScoresBatchRequest(
    val gameId: String,
    val difficulty: String,
    val scores: List<BatchScoreEntryRequest>,
)

@Serializable
data class GameScoreResponse(
    val id: String,
    val gameId: String,
    val difficulty: String,
    val userId: String,
    val score: Long,
    val timeMillis: Long,
    val achievedAt: Long,
)

@Serializable
data class HighscoreEntryResponse(
    val rank: Int,
    val userId: String,
    val username: String,
    val score: Long,
    val timeMillis: Long,
    val achievedAt: Long,
)

@Serializable
data class HighscoresResponse(
    val gameId: String,
    val difficulty: String,
    val period: String = "ALL_TIME",
    // Top 20; the requester is appended with their true rank when placed below that.
    val entries: List<HighscoreEntryResponse>,
)

@Serializable
data class GlobalRankingEntryResponse(
    val rank: Int,
    val userId: String,
    val username: String,
    // Sum of percentile points: up to 100 per (game, difficulty) board played.
    val points: Long,
    val boardsPlayed: Int,
    val gamesPlayed: Int,
)

@Serializable
data class GlobalRankingResponse(
    val period: String = "ALL_TIME",
    // Top 20; the requester is appended with their true rank when placed below that.
    val entries: List<GlobalRankingEntryResponse>,
)

@Serializable
data class LiveOverviewResponse(val playersOnline: Int = 0, val openLobbies: Int = 0, val runningMatches: Int = 0)
