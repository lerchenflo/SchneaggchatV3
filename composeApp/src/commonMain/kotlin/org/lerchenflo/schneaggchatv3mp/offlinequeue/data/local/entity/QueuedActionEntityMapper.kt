package org.lerchenflo.schneaggchatv3mp.offlinequeue.data.local.entity

import kotlinx.serialization.SerializationException
import org.lerchenflo.schneaggchatv3mp.datasource.network.AppJson
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedAction

fun QueuedAction.toEntity(id: String, createdAt: Long): QueuedActionEntity =
    QueuedActionEntity(
        id = id,
        target = target,
        payload = AppJson.instance.encodeToString(QueuedAction.serializer(), this),
        createdAt = createdAt,
    )

/** Null when this app version can't read the stored action (an action kind that was removed or renamed). */
fun QueuedActionEntity.toQueuedActionOrNull(): QueuedAction? =
    try {
        AppJson.instance.decodeFromString(QueuedAction.serializer(), payload)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
