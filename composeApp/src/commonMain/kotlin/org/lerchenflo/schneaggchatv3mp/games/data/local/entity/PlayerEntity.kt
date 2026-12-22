package org.lerchenflo.schneaggchatv3mp.games.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.lerchenflo.schneaggchatv3mp.games.domain.SavedPlayer
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Entity(tableName = "players")
data class PlayerEntity(
    @PrimaryKey
    val id: String = Uuid.random().toString(),
    val name: String
)

fun PlayerEntity.toSavedPlayer(): SavedPlayer = SavedPlayer(id = id, name = name)
