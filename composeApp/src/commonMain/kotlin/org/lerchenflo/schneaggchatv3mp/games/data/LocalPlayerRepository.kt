package org.lerchenflo.schneaggchatv3mp.games.data

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.games.data.local.PlayerLocalDataSource
import org.lerchenflo.schneaggchatv3mp.games.domain.PlayerRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.SavedPlayer

class LocalPlayerRepository(
    private val playerLocalDataSource: PlayerLocalDataSource,
) : PlayerRepository {

    override fun getAllPlayersFlow(): Flow<List<SavedPlayer>> = playerLocalDataSource.getAllPlayersFlow()

    override suspend fun addPlayer(name: String) = playerLocalDataSource.addPlayer(name)

    override suspend fun deletePlayer(playerId: String) = playerLocalDataSource.deletePlayer(playerId)
}
