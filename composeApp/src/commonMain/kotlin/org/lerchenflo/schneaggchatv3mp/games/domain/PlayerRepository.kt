package org.lerchenflo.schneaggchatv3mp.games.domain

import kotlinx.coroutines.flow.Flow

/** A player added by name on this device, without an account. */
data class SavedPlayer(
    val id: String,
    val name: String,
)

/** The players added by name for the shared-device games. */
interface PlayerRepository {

    fun getAllPlayersFlow(): Flow<List<SavedPlayer>>

    suspend fun addPlayer(name: String)

    suspend fun deletePlayer(playerId: String)
}
