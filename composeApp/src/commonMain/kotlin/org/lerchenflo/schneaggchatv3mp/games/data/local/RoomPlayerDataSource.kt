package org.lerchenflo.schneaggchatv3mp.games.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.games.data.local.entity.PlayerEntity
import org.lerchenflo.schneaggchatv3mp.games.data.local.entity.toSavedPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.SavedPlayer

class RoomPlayerDataSource(
    private val database: AppDatabase,
) : PlayerLocalDataSource {

    override fun getAllPlayersFlow(): Flow<List<SavedPlayer>> =
        database.playerDao().getAllPlayersFlow().map { players -> players.map { it.toSavedPlayer() } }

    override suspend fun addPlayer(name: String) = database.playerDao().upsert(PlayerEntity(name = name))

    override suspend fun deletePlayer(playerId: String) = database.playerDao().delete(playerId)
}
