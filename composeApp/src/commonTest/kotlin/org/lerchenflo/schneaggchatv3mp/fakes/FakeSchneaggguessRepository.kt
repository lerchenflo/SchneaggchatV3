package org.lerchenflo.schneaggchatv3mp.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.games.domain.HighscoreEntry
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessDailyAttempt
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPlayerGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegionOverview
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRepository
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.SubmitOutcome

/** [SchneaggguessRepository] without any region, for screens that only show their names. Games can't be played with it. */
class FakeSchneaggguessRepository : SchneaggguessRepository {
    override fun observeRegions(): Flow<List<SchneaggguessRegion>> = flowOf(emptyList())
    override suspend fun refreshRegions(): EmptyDataResult<DataError> = DataResult.Success(Unit)
    override suspend fun getRegions(): DataResult<List<SchneaggguessRegion>, DataError> = DataResult.Success(emptyList())
    override suspend fun startGame(region: SchneaggguessRegion): DataResult<SchneaggguessGame, DataError> = notPlayable()
    override suspend fun startDaily(dailyRegion: SchneaggguessRegion): DataResult<SchneaggguessDailyAttempt, DataError> = notPlayable()
    override suspend fun submitDailyGuess(day: Long, guess: SchneaggguessGuess): DataResult<SubmitOutcome, DataError> = notPlayable()
    override suspend fun getDailyGuesses(day: Long, round: Int): DataResult<List<SchneaggguessPlayerGuess>, DataError> = notPlayable()
    override suspend fun getDailyRanking(day: Long): DataResult<List<HighscoreEntry>, DataError> = notPlayable()
    override suspend fun getRegionOverview(): DataResult<List<SchneaggguessRegionOverview>, DataError> = notPlayable()
    override suspend fun getRegionLeaderboard(regionId: String): DataResult<List<HighscoreEntry>, DataError> = notPlayable()

    private fun notPlayable(): Nothing = error("Not part of this fake")
}
