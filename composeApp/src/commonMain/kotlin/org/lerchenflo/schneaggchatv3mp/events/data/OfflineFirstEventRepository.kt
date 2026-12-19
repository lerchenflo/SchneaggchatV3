package org.lerchenflo.schneaggchatv3mp.events.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.asEmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.map
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.chat.data.ChatResponseWriter
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.IdTimeStamp
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.trackConnectivity
import org.lerchenflo.schneaggchatv3mp.events.data.local.EventLocalDataSource
import org.lerchenflo.schneaggchatv3mp.events.data.remote.EventRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.events.data.remote.dto.EventRequest
import org.lerchenflo.schneaggchatv3mp.events.data.remote.dto.toEvent
import org.lerchenflo.schneaggchatv3mp.events.domain.Event
import org.lerchenflo.schneaggchatv3mp.events.domain.EventParticipationStatus
import org.lerchenflo.schneaggchatv3mp.events.domain.EventRepository
import org.lerchenflo.schneaggchatv3mp.events.domain.EventVisibility
import org.lerchenflo.schneaggchatv3mp.events.domain.GroupDeleteDelay
import org.lerchenflo.schneaggchatv3mp.events.domain.chatIds
import org.lerchenflo.schneaggchatv3mp.events.domain.endMillis
import org.lerchenflo.schneaggchatv3mp.events.domain.evaluateOverTime
import org.lerchenflo.schneaggchatv3mp.events.domain.hasEnded
import org.lerchenflo.schneaggchatv3mp.events.domain.isVisibleTo
import org.lerchenflo.schneaggchatv3mp.events.domain.withWaitingAnswer
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.OfflineQueue
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedAction
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedActionSender
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.SubmitOutcome
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel
import kotlin.time.Clock

/**
 * [EventRepository] on top of the local [EventLocalDataSource] and the server via [EventRemoteDataSource].
 * [joinEvent] and [detachEvent] also write the event's GROUP chat through [ChatResponseWriter].
 * Answers to events go through the [OfflineQueue], which sends them back through this class as
 * their [QueuedActionSender]; the events read from here already show the answers that still wait.
 */
class OfflineFirstEventRepository(
    private val eventLocalDataSource: EventLocalDataSource,
    private val chatResponseWriter: ChatResponseWriter,
    private val eventRemoteDataSource: EventRemoteDataSource,
    private val offlineQueue: OfflineQueue,
    private val loggingRepository: Logger,
) : EventRepository, QueuedActionSender {

    /** The own answers that still wait for the connection, by event id. */
    private val waitingAnswersFlow: Flow<Map<String, QueuedAction.EventAnswer>> =
        offlineQueue.waitingActions.map { actions ->
            actions.filterIsInstance<QueuedAction.EventAnswer>().associateBy { it.eventId }
        }

    /**
     * Without the events the own user lost at their sign-up deadline. The server removes them at the
     * next sync; this hides them at the deadline itself, so nothing offers a join it would refuse.
     * A waiting answer counts before that, so an offline join keeps the event.
     */
    override fun getAllEventsFlow(): Flow<List<Event>> = combine(
        eventLocalDataSource.getAllEventsFlow(),
        waitingAnswersFlow,
        SessionCache.ownUserIdFlow,
    ) { events, waitingAnswers, ownUserId -> events.map { it.withWaitingAnswerOf(ownUserId, waitingAnswers) } to ownUserId }
        .evaluateOverTime(
            nextChange = { (events, _), nowMillis -> events.mapNotNull { it.signupDeadline }.filter { it > nowMillis }.minOrNull() },
        ) { (events, ownUserId), nowMillis -> events.filter { it.isVisibleTo(ownUserId, nowMillis) } }

    override fun getNotEndedEventsFlow(): Flow<List<Event>> =
        getAllEventsFlow().evaluateOverTime(
            nextChange = { events, nowMillis -> events.map { it.endMillis() }.filter { it > nowMillis }.minOrNull() },
        ) { events, nowMillis -> events.filterNot { it.hasEnded(nowMillis) } }

    override fun getEventFlowForChat(chatId: String): Flow<Event?> = combine(
        eventLocalDataSource.getEventFlowForChat(chatId),
        waitingAnswersFlow,
        SessionCache.ownUserIdFlow,
    ) { event, waitingAnswers, ownUserId -> event?.withWaitingAnswerOf(ownUserId, waitingAnswers) }

    private fun Event.withWaitingAnswerOf(ownUserId: String?, waitingAnswers: Map<String, QueuedAction.EventAnswer>): Event {
        val answer = waitingAnswers[id]
        return if (ownUserId == null || answer == null) this else withWaitingAnswer(ownUserId, answer.status, answer.answeredAt, answer.joinsGroup)
    }

    override fun getEventChatIdsFlow(): Flow<Set<String>> =
        eventLocalDataSource.getAllEventsFlow()
            .map { events -> events.chatIds() }
            .distinctUntilChanged()

    // ─── Event sync ───────────────────────────────────────────────────────────

    override suspend fun syncEvents(): EmptyDataResult<DataError> {
        SessionCache.requireLoggedIn() ?: return DataResult.Success(Unit)

        val localEntries = eventLocalDataSource.getEventChangeIds()
        var currentPage = 0
        var moreEntries = true
        while (moreEntries) {
            val response = eventRemoteDataSource.eventSync(
                entries = localEntries.map { IdTimeStamp(it.id, it.updatedAt) },
                page = currentPage,
            ).trackConnectivity()
            when (response) {
                is DataResult.Error -> {
                    loggingRepository.logWarning("Event sync error: ${response.error}")
                    return response
                }
                is DataResult.Success -> {
                    response.data.updatedEvents.forEach { eventLocalDataSource.upsertEvent(it.toEvent()) }
                    response.data.deletedEvents.forEach { eventLocalDataSource.deleteEvent(it) }
                    moreEntries = response.data.moreEntries
                }
            }
            currentPage++
        }
        return DataResult.Success(Unit)
    }

    // ─── Event CRUD ───────────────────────────────────────────────────────────
    // WS broadcast handles local DB upsert/delete automatically after server write.

    override suspend fun upsertEvent(
        eventId: String?,
        categoryId: String,
        tagIds: List<String>,
        targetLevels: List<TagLevel>,
        title: String,
        description: String,
        createGroup: Boolean,
        location: LatLong?,
        startDate: Long,
        closeDate: Long?,
        signupDeadline: Long?,
        invitedUsers: List<String>,
        visibility: EventVisibility,
        maxUsers: Int?,
        entryFeeCents: Long,
        membersCanAdd: Boolean,
        groupDeleteDelay: GroupDeleteDelay,
        reminderMinutes: List<Int>,
        profilePic: ByteArray?,
    ): EmptyDataResult<DataError> =
        eventRemoteDataSource.upsertEvent(
            EventRequest(
                eventId = eventId,
                categoryId = categoryId,
                tagIds = tagIds,
                // All levels go out as "none": the server's default, and the push matches everyone
                targetLevels = if (targetLevels.toSet() == TagLevel.entries.toSet()) emptyList() else targetLevels.map { it.name },
                title = title,
                description = description,
                location = location,
                startDate = startDate,
                closeDate = closeDate,
                signupDeadline = signupDeadline,
                invitedUsers = invitedUsers,
                visibility = visibility,
                maxUsers = maxUsers,
                entryFeeCents = entryFeeCents,
                membersCanAdd = membersCanAdd,
                groupDeleteDelay = groupDeleteDelay,
                createGroup = createGroup,
                reminderMinutes = reminderMinutes,
            ),
            profilePic = profilePic,
        ).trackConnectivity()
            .onSuccess { eventLocalDataSource.upsertEvent(it.toEvent()) }
            .asEmptyDataResult()

    /** Goes through the offline queue: counts at once, and without internet it is sent when the connection is back. */
    override suspend fun setEventParticipation(eventId: String, status: EventParticipationStatus): EmptyDataResult<DataError> =
        offlineQueue.submit(answerTo(eventId, status, joinsGroup = false)).asEmptyDataResult()

    /** Goes through the offline queue; the group id once the server took it, null while it waits. */
    override suspend fun joinEvent(eventId: String): DataResult<String?, DataError> =
        offlineQueue.submit(answerTo(eventId, EventParticipationStatus.ACCEPTED, joinsGroup = true))
            .map { outcome -> if (outcome == SubmitOutcome.SENT) findStoredEvent(eventId)?.chatId else null }

    private suspend fun answerTo(eventId: String, status: EventParticipationStatus, joinsGroup: Boolean) =
        QueuedAction.EventAnswer(
            eventId = eventId,
            eventTitle = findStoredEvent(eventId)?.title.orEmpty(),
            status = status,
            joinsGroup = joinsGroup,
            answeredAt = Clock.System.now().toEpochMilliseconds(),
        )

    private suspend fun findStoredEvent(eventId: String): Event? =
        eventLocalDataSource.getAllEventsFlow().first().firstOrNull { it.id == eventId }

    // ─── Offline queue sender ─────────────────────────────────────────────────

    override fun handles(action: QueuedAction): Boolean = action is QueuedAction.EventAnswer

    override suspend fun send(action: QueuedAction): EmptyDataResult<DataError> {
        val answer = action as? QueuedAction.EventAnswer
            ?: return DataResult.Error(DataError.BadRequest(debugInfo = "Not an event answer: $action"))
        return if (answer.joinsGroup) sendJoin(answer.eventId) else sendParticipation(answer.eventId, answer.status)
    }

    /**
     * The server answers with the full event, so the local row is fresh before the EventChange push
     * arrives, or with nothing when the own user can't see the event any more.
     */
    private suspend fun sendParticipation(eventId: String, status: EventParticipationStatus): EmptyDataResult<DataError> =
        eventRemoteDataSource.setEventParticipation(eventId, status)
            .onSuccess { event ->
                if (event != null) eventLocalDataSource.upsertEvent(event.toEvent()) else eventLocalDataSource.deleteEvent(eventId)
            }
            .asEmptyDataResult()

    /** Stores the event and its group chat. */
    private suspend fun sendJoin(eventId: String): EmptyDataResult<DataError> =
        eventRemoteDataSource.joinEvent(eventId)
            .onSuccess { response ->
                // The joiner is not necessarily in the event's push audience (a stranger joining a
                // public event is neither invited nor a friend of the creator), so their own
                // ACCEPTED would otherwise only land on the next full sync
                response.event?.let { eventLocalDataSource.upsertEvent(it.toEvent()) }

                SessionCache.requireLoggedIn()?.userId?.let { ownId -> chatResponseWriter.writeAndLoad(response.chat, ownId) }
            }
            .asEmptyDataResult()

    /**
     * Breaks the event <-> group link. Both flags false detaches only - the event and its group
     * both survive, and the local DB catches up via the `eventchange` WS broadcast. [chatId] only
     * matters when [deleteGroup] is true - the local chat delete here is just an optimistic fast
     * path, the server's chatchange and the chat sync converge on the same result regardless.
     */
    override suspend fun detachEvent(eventId: String, chatId: String?, deleteGroup: Boolean, deleteEvent: Boolean): EmptyDataResult<DataError> =
        eventRemoteDataSource.detachEvent(eventId, deleteGroup, deleteEvent).trackConnectivity()
            .onSuccess {
                if (deleteEvent) {
                    eventLocalDataSource.deleteEvent(eventId)
                }
                if (deleteGroup && chatId != null) {
                    chatResponseWriter.delete(chatId)
                }
            }
            .asEmptyDataResult()
}
