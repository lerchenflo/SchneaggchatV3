package org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto

import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.PollVisibility
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse

/** A new text message, or the caption of a file. */
@Serializable
data class MessageRequest(
    val messageId: String?, //Objectid

    val chatId: String,
    val msgType: MessageType,
    val content: String,
    val answerId: String?,
    val clientMessageId: String,
    val viewOnce: Boolean = false,
)

/** A new picture message, [content] is its caption. */
@Serializable
data class ImageMessageRequest(
    val messageId: String?, //Objectid

    val chatId: String,
    val msgType: MessageType,
    val content: String,
    val answerId: String?,
    val clientMessageId: String,
    val viewOnce: Boolean = false,
)

/** A new voice message. */
@Serializable
data class AudioMessageRequest(
    val messageId: String?, //Objectid

    val chatId: String,
    val msgType: MessageType,
    //val content: String,
    val answerId: String?,
    val clientMessageId: String,
    val viewOnce: Boolean = false,
)

@Serializable
data class PollMessageRequest(
    val chatId: String,
    val msgType: MessageType,
    val answerId: String?,
    val poll: PollCreateRequest,
    val clientMessageId: String,
)

@Serializable
data class PollCreateRequest(
    val title: String,
    val description: String?,

    val maxAnswers: Int?, // null = unlimited
    val customAnswersEnabled: Boolean,
    val maxAllowedCustomAnswers: Int?, // null = unlimited

    val visibility: PollVisibility,

    val closeDate: Long?,

    val voteOptions: List<PollVoteOptionCreateRequest>,

    val allowDeleteOptions: Boolean = false,
    val showCheckboxes: Boolean = true,

    //Only read on sub polls: may users who didn't pick the parent option look at it
    val visibleToAll: Boolean = true,
)

/**
 * Data class needed for appending options when creating a poll
 */
@Serializable
data class PollVoteOptionCreateRequest(
    val text: String,
    val maxVoters: Int? = null, // null = unlimited
    val subPoll: PollCreateRequest? = null, //Follow-up poll for users who pick this option
    //Only read on a poll edit: the existing option this entry stands for. Null = new option
    val id: String? = null,
)

/**
 * Edit a poll: [poll] is the whole poll as the creator wants it to be.
 */
@Serializable
data class PollEditRequest(
    val messageId: String,
    val poll: PollCreateRequest,
    //Options the creator removed, sub polls included. An option that is neither here nor in [poll] stays
    val deletedOptionIds: List<String>,
)

/**
 * Vote in a poll
 */
@Serializable
data class PollVoteRequest(
    val messageId: String,
    val id: String?, //Pass if available, else this is a new custom option
    val text: String?, //Pass if the id is null (New custom option with this text)
    val maxAllowedAnswers: Int?, //Pass if the user creates a custom entry and the poll supports restricting the entries for votes
    val selected: Boolean, //Did the user select or unselect this item
    val parentOptionId: String? = null, //New custom option only: the option whose sub poll gets it (null = root poll)
)

/**
 * Delete a vote option from a poll
 */
@Serializable
data class PollOptionDeleteRequest(
    val messageId: String,
    val optionId: String,
)

/** One `/messages/sync` page. A deleted message is a tombstone row in [updatedMessages]. */
@Serializable
data class MessageSyncResponse(
    val updatedMessages: List<MessageResponse>,
    val newVersion: Long,
    val moreMessages: Boolean
)

/**
 * `GET /messages/initial` (empty database): the newest 100 visible messages of every chat I'm a
 * member of, tombstones excluded, one flat list; [cursor] is where `/messages/sync` starts.
 */
@Serializable
data class InitialMessagesResponse(
    val cursor: Long,
    val messages: List<MessageResponse>,
)

@Serializable
data class EditMessageRequest(
    val messageId: String,
    val newContent: String,
)

/** Notes that the own user opened a view-once message, heard a voice message or keeps a view-once picture. */
@Serializable
data class OpenMessageRequest(
    val messageId: String,
)

@Serializable
data class ReactionRequest(
    val messageId: String,
    val content: String,
    /** True puts the own reaction on, false takes it off; a repeat changes nothing (server 3.1.2 requires it). */
    val add: Boolean,
)
