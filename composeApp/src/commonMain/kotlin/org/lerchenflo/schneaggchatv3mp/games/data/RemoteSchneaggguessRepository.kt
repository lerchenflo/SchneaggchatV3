package org.lerchenflo.schneaggchatv3mp.games.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.asEmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.map
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.games.data.local.SchneaggguessRegionFile
import org.lerchenflo.schneaggchatv3mp.games.data.remote.SchneaggguessRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SchneaggguessRegionsResponse
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SchneaggguessStartRequest
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.toPlayerGuess
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.toGuess
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.toPhoto
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.toRegionOrNull
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.toRegionOverview
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.toRequest
import org.lerchenflo.schneaggchatv3mp.games.domain.HighscoreEntry
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessDailyAttempt
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPlayerGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGame
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessGuess
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegionOverview
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRepository
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.toHighscoreEntry
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.OfflineQueue
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedAction
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedActionSender
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.SubmitOutcome

/**
 * [SchneaggguessRepository] live via [SchneaggguessRemoteDataSource], with the region list kept in [SchneaggguessRegionFile].
 * Daily guesses go through the [OfflineQueue], so a round played without internet still reaches the server.
 */
class RemoteSchneaggguessRepository(
    private val remoteDataSource: SchneaggguessRemoteDataSource,
    private val regionFile: SchneaggguessRegionFile,
    private val offlineQueue: OfflineQueue,
) : SchneaggguessRepository, QueuedActionSender {

    private val storedRegionsLock = Mutex()
    private val currentRegions = MutableStateFlow<RegionList?>(null)

    override fun observeRegions(): Flow<List<SchneaggguessRegion>> = flow {
        loadStoredRegions()
        emitAll(currentRegions.filterNotNull().map { it.regions })
    }

    override suspend fun refreshRegions(): EmptyDataResult<DataError> {
        val knownVersion = loadStoredRegions()?.version
        return remoteDataSource.getRegions(knownVersion).trackConnectivity()
            .onSuccess { response -> if (response.regions != null) storeRegions(response) }
            .asEmptyDataResult()
    }

    override suspend fun getRegions(): DataResult<List<SchneaggguessRegion>, DataError> {
        if (loadStoredRegions() == null) {
            val refresh = refreshRegions()
            if (refresh is DataResult.Error) return DataResult.Error(refresh.error)
        }
        return DataResult.Success(currentRegions.value?.regions.orEmpty())
    }

    /** Reads the file once per app start, later calls get the list from memory. */
    private suspend fun loadStoredRegions(): RegionList? = storedRegionsLock.withLock {
        currentRegions.value ?: regionFile.read()?.toRegionList()?.also { currentRegions.value = it }
    }

    private suspend fun storeRegions(response: SchneaggguessRegionsResponse) = storedRegionsLock.withLock {
        currentRegions.value = response.toRegionList()
        regionFile.write(response)
    }

    override suspend fun startGame(region: SchneaggguessRegion): DataResult<SchneaggguessGame, DataError> =
        remoteDataSource.startGame(SchneaggguessStartRequest(regionId = region.id)).trackConnectivity().map { response ->
            SchneaggguessGame(
                regionId = response.regionId,
                diagonalMeters = region.diagonalMeters,
                photos = response.photos.map { it.toPhoto() },
            )
        }

    override suspend fun startDaily(dailyRegion: SchneaggguessRegion): DataResult<SchneaggguessDailyAttempt, DataError> =
        remoteDataSource.startDaily().trackConnectivity().map { response ->
            SchneaggguessDailyAttempt(
                game = SchneaggguessGame(
                    regionId = response.regionId,
                    diagonalMeters = dailyRegion.diagonalMeters,
                    photos = response.photos.map { it.toPhoto() },
                    guesses = response.guesses.map { it.toGuess() }.sortedBy { it.round },
                    dailyDay = response.day,
                ),
                scoreSubmitted = response.scoreSubmitted,
            )
        }

    override suspend fun submitDailyGuess(day: Long, guess: SchneaggguessGuess): DataResult<SubmitOutcome, DataError> =
        offlineQueue.submit(
            QueuedAction.SchneaggguessDailyGuess(
                day = day,
                round = guess.round,
                lat = guess.position.lat,
                long = guess.position.long,
                points = guess.points,
                timeMillis = guess.timeMillis,
            )
        )

    override suspend fun getDailyGuesses(day: Long, round: Int): DataResult<List<SchneaggguessPlayerGuess>, DataError> =
        remoteDataSource.getDailyGuesses(day, round).trackConnectivity().map { guesses ->
            guesses.map { it.toPlayerGuess() }
        }

    override suspend fun getDailyRanking(day: Long): DataResult<List<HighscoreEntry>, DataError> =
        remoteDataSource.getDailyRanking(day).trackConnectivity().map { response ->
            response.entries.map { it.toHighscoreEntry() }
        }

    override suspend fun getRegionOverview(): DataResult<List<SchneaggguessRegionOverview>, DataError> =
        remoteDataSource.getRegionOverview().trackConnectivity().map { overviews ->
            overviews.map { it.toRegionOverview() }
        }

    override suspend fun getRegionLeaderboard(regionId: String): DataResult<List<HighscoreEntry>, DataError> =
        remoteDataSource.getRegionHighscores(regionId).trackConnectivity().map { response ->
            response.entries.map { it.toHighscoreEntry() }
        }

    // ─── Offline queue sender ─────────────────────────────────────────────────

    override fun handles(action: QueuedAction): Boolean = action is QueuedAction.SchneaggguessDailyGuess

    override suspend fun send(action: QueuedAction): EmptyDataResult<DataError> {
        val guess = action as? QueuedAction.SchneaggguessDailyGuess
            ?: return DataResult.Error(DataError.BadRequest(debugInfo = "Not a Schneaggguess daily guess: $action"))
        return remoteDataSource.submitDailyGuess(guess.toRequest()).asEmptyDataResult()
    }
}

private class RegionList(val version: String, val regions: List<SchneaggguessRegion>)

/** Without the regions of a level this app version doesn't know. */
private fun SchneaggguessRegionsResponse.toRegionList() =
    RegionList(version = version, regions = regions.orEmpty().mapNotNull { it.toRegionOrNull() })
