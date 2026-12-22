package org.lerchenflo.schneaggchatv3mp.games.data.remote.dto

import org.lerchenflo.schneaggchatv3mp.games.domain.GlobalRankingEntry
import org.lerchenflo.schneaggchatv3mp.games.domain.HighscoreEntry

fun HighscoreEntryResponse.toHighscoreEntry(): HighscoreEntry = HighscoreEntry(
    rank = rank,
    userId = userId,
    username = username,
    score = score,
    timeMillis = timeMillis,
    achievedAt = achievedAt,
)

fun GlobalRankingEntryResponse.toGlobalRankingEntry(): GlobalRankingEntry = GlobalRankingEntry(
    rank = rank,
    userId = userId,
    username = username,
    points = points,
    boardsPlayed = boardsPlayed,
    gamesPlayed = gamesPlayed,
)
