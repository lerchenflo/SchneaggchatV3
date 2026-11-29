package org.lerchenflo.schneaggchatv3mp.hobbies.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.hobbies.data.local.entity.toEntity
import org.lerchenflo.schneaggchatv3mp.hobbies.data.local.entity.toHobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby

class RoomHobbyDataSource(
    private val database: AppDatabase,
) : HobbyLocalDataSource {

    override suspend fun upsertHobbies(hobbies: List<Hobby>) {
        if (hobbies.isEmpty()) return
        database.hobbyDao().upsertAll(hobbies.map { it.toEntity() })
    }

    override suspend fun deleteHobbies(ids: List<String>) {
        if (ids.isEmpty()) return
        database.hobbyDao().deleteByIds(ids)
    }

    override suspend fun isEmpty(): Boolean =
        database.hobbyDao().count() == 0

    override fun getAllHobbiesFlow(): Flow<List<Hobby>> =
        database.hobbyDao().getAllAsFlow().map { list -> list.map { it.toHobby() } }
}
