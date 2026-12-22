package org.lerchenflo.schneaggchatv3mp.games.data

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.map
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.games.data.remote.GameRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.toRecap
import org.lerchenflo.schneaggchatv3mp.games.domain.Recap
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapRepository

class RemoteRecapRepository(
    private val gameRemoteDataSource: GameRemoteDataSource,
) : RecapRepository {

    override suspend fun getRecap(year: Int): DataResult<Recap, DataError> =
        gameRemoteDataSource.getRecap(year).trackConnectivity().map { it.toRecap() }
}
