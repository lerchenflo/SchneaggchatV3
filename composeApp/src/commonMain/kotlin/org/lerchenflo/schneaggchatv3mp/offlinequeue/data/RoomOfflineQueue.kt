package org.lerchenflo.schneaggchatv3mp.offlinequeue.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.isTransient
import org.lerchenflo.schneaggchatv3mp.app.domain.rejectsForGood
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.offlinequeue.data.local.entity.QueuedActionEntity
import org.lerchenflo.schneaggchatv3mp.offlinequeue.data.local.entity.toEntity
import org.lerchenflo.schneaggchatv3mp.offlinequeue.data.local.entity.toQueuedActionOrNull
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.OfflineQueue
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedAction
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedActionSender
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.Refusal
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.SubmitOutcome
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** After this many unclear errors an action counts as refused, so it can't wait forever. */
private const val MAX_ATTEMPTS = 10

/**
 * The only class that sends queued actions. One send at a time, so two actions for the same thing
 * can't overtake each other on the way to the server. A sender stores the server's answer before
 * the action is removed: the screen never falls back to the old value in between, and a crash in
 * between only sends it again, which changes nothing (every queued request ignores a repeat).
 */
class RoomOfflineQueue(
    private val database: AppDatabase,
    /** Lazy: the senders are repositories that use this queue themselves. */
    private val senders: Lazy<List<QueuedActionSender>>,
    private val logger: Logger,
) : OfflineQueue {

    private val sendLock = Mutex()

    override val waitingActions: Flow<List<QueuedAction>> =
        database.queuedActionDao().getWaitingFlow()
            .map { rows -> rows.mapNotNull { it.toQueuedActionOrNull() } }

    override val refusals: Flow<List<Refusal>> =
        database.queuedActionDao().getRefusedFlow().map { rows ->
            rows.mapNotNull { row ->
                row.toQueuedActionOrNull()?.let { Refusal(id = row.id, action = it, reason = row.refusal.orEmpty()) }
            }
        }

    override suspend fun dismissRefusal(id: String) = database.queuedActionDao().delete(id)

    override suspend fun submit(action: QueuedAction): DataResult<SubmitOutcome, DataError> {
        val row = store(action) ?: return DataResult.Success(SubmitOutcome.WAITING)
        // A running send picks the new row up, so a tap during it doesn't wait for it
        if (!SessionCache.isOnline() || !sendLock.tryLock()) return DataResult.Success(SubmitOutcome.WAITING)
        return try {
            when (val outcome = send(row, callerWaits = true)) {
                SendOutcome.Sent -> DataResult.Success(SubmitOutcome.SENT)
                SendOutcome.Stopped, SendOutcome.Skipped -> DataResult.Success(SubmitOutcome.WAITING)
                is SendOutcome.Refused -> DataResult.Error(outcome.error)
            }
        } finally {
            sendLock.unlock()
        }
    }

    override suspend fun sendWaiting() {
        if (!sendLock.tryLock()) return
        try {
            val tried = mutableSetOf<String>()
            while (true) {
                // Read again after every send: a newer action may have replaced a row or come in
                val row = database.queuedActionDao().getWaiting().firstOrNull { it.id !in tried } ?: break
                tried += row.id
                if (send(row, callerWaits = false) == SendOutcome.Stopped) break
            }
        } finally {
            sendLock.unlock()
        }
    }

    /** Stores [action], replacing the waiting one for the same target. Null when that one may not be replaced. */
    private suspend fun store(action: QueuedAction): QueuedActionEntity? {
        val dao = database.queuedActionDao()
        val waiting = dao.getByTarget(action.target)?.toQueuedActionOrNull()
        if (waiting != null && !action.canReplace(waiting)) return null

        val row = action.toEntity(id = Uuid.random().toString(), createdAt = Clock.System.now().toEpochMilliseconds())
        dao.insertReplacingTarget(row)
        return row
    }

    private suspend fun send(row: QueuedActionEntity, callerWaits: Boolean): SendOutcome {
        val action = row.toQueuedActionOrNull()
        val sender = action?.let { readable -> senders.value.firstOrNull { it.handles(readable) } }
        if (action == null || sender == null) {
            database.queuedActionDao().delete(row.id)
            logger.logWarning("Offline queue: dropped ${row.target}, this app version can't read or send it")
            return SendOutcome.Skipped
        }

        return when (val result = sender.send(action).trackConnectivity()) {
            is DataResult.Success -> {
                database.queuedActionDao().delete(row.id)
                SendOutcome.Sent
            }
            is DataResult.Error -> onSendError(row, action, result.error, callerWaits)
        }
    }

    private suspend fun onSendError(
        row: QueuedActionEntity,
        action: QueuedAction,
        error: DataError,
        callerWaits: Boolean,
    ): SendOutcome = when {
        error.isTransient() -> SendOutcome.Stopped
        // The server took it, only its answer couldn't be read: the next sync brings the row
        error is DataError.SerializationError -> {
            database.queuedActionDao().delete(row.id)
            SendOutcome.Sent
        }
        error.rejectsForGood() || row.attempts + 1 >= MAX_ATTEMPTS -> refuse(row, action, error, callerWaits)
        else -> {
            database.queuedActionDao().countFailedAttempt(row.id)
            SendOutcome.Skipped
        }
    }

    /**
     * Undoes the change (the action leaves [waitingActions]). A waiting caller shows the error itself;
     * otherwise the reason is kept to show the next time the app is open, unless the kind is silent.
     */
    private suspend fun refuse(
        row: QueuedActionEntity,
        action: QueuedAction,
        error: DataError,
        callerWaits: Boolean,
    ): SendOutcome {
        if (callerWaits || action.silentOnRefusal) {
            database.queuedActionDao().delete(row.id)
        } else {
            database.queuedActionDao().markRefused(row.id, error.message.orEmpty())
        }
        logger.logWarning("Offline queue: server refused ${row.target} (${error.errorCode}): ${error.debugInfo}")
        return SendOutcome.Refused(error)
    }

    private sealed interface SendOutcome {
        data object Sent : SendOutcome
        /** No connection, rate limit, session or server trouble: the run stops, everything keeps waiting. */
        data object Stopped : SendOutcome
        /** Unclear error or unreadable action: the run goes on with the next one. */
        data object Skipped : SendOutcome
        data class Refused(val error: DataError) : SendOutcome
    }
}
