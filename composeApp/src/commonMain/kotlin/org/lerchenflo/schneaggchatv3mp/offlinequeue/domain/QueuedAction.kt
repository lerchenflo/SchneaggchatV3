package org.lerchenflo.schneaggchatv3mp.offlinequeue.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.events.domain.EventParticipationStatus
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId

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

    /** A change to one message the server already has; the message repository sends it. */
    @Serializable
    sealed interface MessageChange : QueuedAction {
        val messageId: String
        val chatId: String
    }

    /** The own reaction [content] on a message: [add] true puts it on, false takes it off. */
    @Serializable
    @SerialName("message_reaction")
    data class MessageReaction(
        override val messageId: String,
        override val chatId: String,
        val content: String,
        val add: Boolean,
        /** Epoch millis of the tap. */
        val reactedAt: Long,
    ) : MessageChange {

        override val target: String get() = "reaction:$messageId:$content"

        override val silentOnRefusal: Boolean get() = true
    }

    /** The own vote on an existing poll option (also in a sub poll): [selected] picks it, false takes the vote back. */
    @Serializable
    @SerialName("poll_option_vote")
    data class PollOptionVote(
        override val messageId: String,
        override val chatId: String,
        val optionId: String,
        val selected: Boolean,
        /** Epoch millis of the tap. */
        val votedAt: Long,
    ) : MessageChange {

        override val target: String get() = "vote:$messageId:$optionId"

        override val silentOnRefusal: Boolean get() = true
    }

    /** The own user heard a voice message of somebody else to its end. */
    @Serializable
    @SerialName("message_heard")
    data class MessageHeard(
        override val messageId: String,
        override val chatId: String,
        /** Epoch millis, shown as the time while it waits; the server notes its own. */
        val heardAt: Long,
    ) : MessageChange {

        override val target: String get() = "heard:$messageId"

        override val silentOnRefusal: Boolean get() = true
    }

    /** The new text of an own message the server already has. */
    @Serializable
    @SerialName("message_edit")
    data class MessageEdit(
        override val messageId: String,
        override val chatId: String,
        val content: String,
    ) : MessageChange {

        override val target: String get() = "message:$messageId"

        override val silentOnRefusal: Boolean get() = false

        /** An edit never brings back a message whose delete still waits. */
        override fun canReplace(waiting: QueuedAction): Boolean = waiting !is MessageDelete
    }

    /** Deletes an own message the server already has. */
    @Serializable
    @SerialName("message_delete")
    data class MessageDelete(
        override val messageId: String,
        override val chatId: String,
    ) : MessageChange {

        override val target: String get() = "message:$messageId"

        override val silentOnRefusal: Boolean get() = false
    }

    /**
     * The own step in a friendship with [userId]: [approve] sends a request or accepts theirs,
     * false declines theirs or takes back the own one.
     */
    @Serializable
    @SerialName("friend_request")
    data class FriendRequest(
        val userId: String,
        /** For the popup when the server refuses it later. */
        val userName: String,
        val approve: Boolean,
    ) : QueuedAction {

        override val target: String get() = "friend:$userId"

        override val silentOnRefusal: Boolean get() = false
    }

    /** The result of a finished game: the own one, or that of [friendId], who rode along (Schneagg Rodeo). */
    @Serializable
    @SerialName("game_score")
    data class GameScore(
        /** Random per result, so every result waits on its own; the server keeps the best. */
        val playId: String,
        val game: GameId,
        val difficulty: GameDifficulty,
        val score: Long,
        val timeMillis: Long,
        val friendId: String? = null,
        /** Schneaggguess only: the region board, or [dailyDay] for the daily (never both). */
        val regionId: String? = null,
        val dailyDay: Long? = null,
    ) : QueuedAction {

        override val target: String get() = "score:$playId"

        override val silentOnRefusal: Boolean get() = true
    }

    /**
     * One round of the Schneaggguess daily of [day]; the server needs the rounds in order, which the
     * queue keeps by sending oldest first. Flat fields, so a change in the game classes can't break waiting ones.
     */
    @Serializable
    @SerialName("schneaggguess_daily_guess")
    data class SchneaggguessDailyGuess(
        val day: Long,
        val round: Int,
        val lat: Double,
        val long: Double,
        val points: Int,
        val timeMillis: Long,
    ) : QueuedAction {

        override val target: String get() = "schneaggguess_guess:$day:$round"

        override val silentOnRefusal: Boolean get() = true
    }
}
