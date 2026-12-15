package org.lerchenflo.schneaggchatv3mp.offlinequeue.domain

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult

/**
 * Changes that wait for the connection. The tables keep only what the server said; repositories
 * lay [waitingActions] over it when reading, so the change shows at once and a sync can't undo it.
 */
interface OfflineQueue {

    /** Actions that still wait to be sent, oldest first. Refused ones are not in it. */
    val waitingActions: Flow<List<QueuedAction>>

    /**
     * Stores [action], replacing a waiting one for the same target, then sends it right away unless
     * the app knows it is offline. A refusal while online comes back as the error, as before the queue.
     */
    suspend fun submit(action: QueuedAction): DataResult<SubmitOutcome, DataError>

    /** Sends everything that waits, oldest first. Runs once at a time; a second call while one runs does nothing. */
    suspend fun sendWaiting()

    /** Actions the server refused while no caller waited (sent later), to tell the user once; oldest first. */
    val refusals: Flow<List<Refusal>>

    /** Removes a refusal once the user was told. */
    suspend fun dismissRefusal(id: String)
}

/** [action] was refused for good; [reason] is the server's readable text, empty when it gave none. */
data class Refusal(val id: String, val action: QueuedAction, val reason: String)

enum class SubmitOutcome {
    /** The server accepted it and its answer is stored. */
    SENT,
    /** No connection or a passing server problem: it is sent by itself later. */
    WAITING,
}

/**
 * Sends the actions of one feature and stores the server's answer. Implemented by the feature's
 * repository, which uses [OfflineQueue] for the same actions: online and offline run the same code.
 * The queue loads its senders lazily, so this is no dependency cycle.
 */
interface QueuedActionSender {

    /** Whether this sender is the one for [action]. */
    fun handles(action: QueuedAction): Boolean

    suspend fun send(action: QueuedAction): EmptyDataResult<DataError>
}
