package org.lerchenflo.schneaggchatv3mp.events.domain

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel

/**
 * Events: reads come from the local database, writes go to the server first and update the local
 * row with the server's answer. Write calls return their error, the caller maps it to UI.
 */
interface EventRepository {

    fun getAllEventsFlow(): Flow<List<Event>>

    /**
     * The events that have not ended yet. Emits again on every change and at the moment the next
     * event ends, so an ended event drops out without a database write.
     */
    fun getNotEndedEventsFlow(): Flow<List<Event>>

    /** The event connected to the chat [chatId], null if the chat has none. */
    fun getEventFlowForChat(chatId: String): Flow<Event?>

    /** Ids of all chats that are connected to an event, for marking them in chat lists. */
    fun getEventChatIdsFlow(): Flow<Set<String>>

    /**
     * Pulls changed and deleted events from the server into the local database.
     * @return the error that stopped the sync; the pages before it are stored.
     */
    suspend fun syncEvents(): EmptyDataResult<DataError>

    /** Creates ([eventId] null) or updates an event. */
    suspend fun upsertEvent(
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
        profilePic: ByteArray? = null,
    ): EmptyDataResult<DataError>

    /**
     * Records how the current user responded to an event (opened it, accepted or dismissed it).
     * Also works offline: it counts at once and is sent when the connection is back.
     */
    suspend fun setEventParticipation(eventId: String, status: EventParticipationStatus): EmptyDataResult<DataError>

    /**
     * Joins the event and stores the group belonging to it. Also works offline, like [setEventParticipation].
     * @return The id of the group belonging to the event, null while the join waits for the connection
     */
    suspend fun joinEvent(eventId: String): DataResult<String?, DataError>

    /**
     * Breaks the event <-> chat link, optionally deleting the chat (a group) and/or the event.
     * [chatId] only matters when [deleteGroup] is true.
     */
    suspend fun detachEvent(
        eventId: String,
        chatId: String? = null,
        deleteGroup: Boolean = false,
        deleteEvent: Boolean = false,
    ): EmptyDataResult<DataError>
}
