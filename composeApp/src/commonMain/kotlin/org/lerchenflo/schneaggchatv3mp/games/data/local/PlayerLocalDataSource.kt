package org.lerchenflo.schneaggchatv3mp.games.data.local

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.games.domain.SavedPlayer

interface PlayerLocalDataSource {

    fun getAllPlayersFlow(): Flow<List<SavedPlayer>>

    suspend fun addPlayer(name: String)

    suspend fun deletePlayer(playerId: String)
}
