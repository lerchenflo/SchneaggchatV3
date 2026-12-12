package org.lerchenflo.schneaggchatv3mp.offlinequeue.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.events.domain.EventParticipationStatus

/**
 * A change the user made that also works without internet: it counts on this device at once and
 * is sent by [OfflineQueue] when the connection is back. Stored as JSON, so the serial names must
 * never change; an action a newer app version can't read any more is deleted.
 */
@Serializable
sealed interface QueuedAction {

    /** What this action changes. A newer action for the same target replaces the waiting one. */
    val target: String

    /** A refusal of this kind is dropped without telling the user (a message about it would only confuse). */
    val silentOnRefusal: Boolean

    /** Whether this action may replace [waiting], which waits for the same target. */
    fun canReplace(waiting: QueuedAction): Boolean = true

    /** The user's answer to an event: opened it, going (joins the group when [joinsGroup]), maybe or not interested. */
    @Serializable
    @SerialName("event_answer")
    data class EventAnswer(
        val eventId: String,
        /** Kept for the error message when the server refuses the answer later. */
        val eventTitle: String,
        val status: EventParticipationStatus,
        val joinsGroup: Boolean,
        /** Epoch millis of the tap, shown as the answer time while it waits. */
        val answeredAt: Long,
    ) : QueuedAction {

        override val target: String get() = "event:$eventId"

        override val silentOnRefusal: Boolean get() = status == EventParticipationStatus.SEEN

        /** Opening an event never replaces an answer that still waits. */
        override fun canReplace(waiting: QueuedAction): Boolean =
            status != EventParticipationStatus.SEEN ||
                (waiting as? EventAnswer)?.status == EventParticipationStatus.SEEN
    }
}
