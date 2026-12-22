package org.lerchenflo.schneaggchatv3mp.games.domain.cchallenge

data class CChallengeStreak(
    /** Days solved in a row, ending today or yesterday; 0 once a day was missed or failed. */
    val current: Int = 0,
    val best: Int = 0,
)

/** Local daily streak of the C challenge. */
interface CChallengeStreakRepository {

    suspend fun load(todayEpochDay: Long): CChallengeStreak

    /** Records the result of [epochDay]'s challenge once; later calls for the same day are ignored. */
    suspend fun recordResult(epochDay: Long, solved: Boolean)
}
