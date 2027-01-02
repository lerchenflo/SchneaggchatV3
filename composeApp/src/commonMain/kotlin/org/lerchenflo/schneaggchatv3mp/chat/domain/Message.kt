package org.lerchenflo.schneaggchatv3mp.chat.domain

import androidx.compose.runtime.Immutable
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.audio
import schneaggchatv3mp.composeapp.generated.resources.file
import schneaggchatv3mp.composeapp.generated.resources.image
import schneaggchatv3mp.composeapp.generated.resources.message
import schneaggchatv3mp.composeapp.generated.resources.message_unknown_type
import schneaggchatv3mp.composeapp.generated.resources.poll
import schneaggchatv3mp.composeapp.generated.resources.view_once_file
import schneaggchatv3mp.composeapp.generated.resources.view_once_file_preview
import schneaggchatv3mp.composeapp.generated.resources.view_once_photo
import schneaggchatv3mp.composeapp.generated.resources.view_once_photo_preview
import schneaggchatv3mp.composeapp.generated.resources.view_once_text
import schneaggchatv3mp.composeapp.generated.resources.view_once_text_preview
import schneaggchatv3mp.composeapp.generated.resources.view_once_voice
import schneaggchatv3mp.composeapp.generated.resources.view_once_voice_preview
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

@Serializable
data class Reaction(val userId: String, val content: String, val reactedAt: Long = 0L)

/** What kind of content a [Message] carries. The names are the server's, read with [MessageTypeSerializer]. */
@Serializable(with = MessageTypeSerializer::class)
enum class MessageType {
    TEXT,
    IMAGE,
    POLL,
    AUDIO,

    /** Any file, see [MessageFile]. */
    FILE,
    SYSTEM,

    /** A type only a newer app knows: shown as "Please update the app", never sent. */
    UNKNOWN;

    companion object {
        /**
         * The type the server calls [name], [UNKNOWN] for a name this app does not know.
         * Keywords: message type, parse, name, server, unknown, fallback
         */
        fun fromServerName(name: String): MessageType = entries.firstOrNull { it.name == name } ?: UNKNOWN
    }
}

/**
 * The word for one message of this type, e.g. "image". A filter for many uses its own plural names.
 * Keywords: message type, word, label, name, image, audio, file, poll
 */
fun MessageType.wordRes(): StringResource = when (this) {
    MessageType.IMAGE -> Res.string.image
    MessageType.AUDIO -> Res.string.audio
    MessageType.FILE -> Res.string.file
    MessageType.POLL -> Res.string.poll
    MessageType.TEXT, MessageType.SYSTEM, MessageType.UNKNOWN -> Res.string.message
}

/**
 * What a view-once message of this type is called, e.g. "Photo".
 * Keywords: message type, view once, word, label, photo, voice
 */
fun MessageType.viewOnceWordRes(): StringResource = when (this) {
    MessageType.IMAGE -> Res.string.view_once_photo
    MessageType.AUDIO -> Res.string.view_once_voice
    MessageType.FILE -> Res.string.view_once_file
    else -> Res.string.view_once_text
}

/**
 * Reads a [MessageType] by its name. A new type of the server becomes [MessageType.UNKNOWN] instead
 * of an error: one such message would else fail the whole sync page, and with it every later message.
 */
object MessageTypeSerializer : KSerializer<MessageType> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: MessageType) = encoder.encodeString(value.name)

    override fun deserialize(decoder: Decoder): MessageType = MessageType.fromServerName(decoder.decodeString())
}

/**
 * What the bubble shows of a sent file. The rest sits in fields every [Message] has: the file itself
 * under [Message.mediaPath], the caption in [Message.content]. Same form on the server and in the database.
 */
@Serializable
data class MessageFile(
    /** Name with its ending, cleaned by the server. Only for showing, never a path. The ending tells the type. */
    val name: String,
    /** In bytes. */
    val size: Long,
)

/**
 * Declared @Immutable so Compose can skip recomposing a message row whose content is unchanged
 * instead of always treating it as unstable (the compiler can't infer stability on its own here
 * because the fields below are `var`, needed for Room/DTO mapping). This is only true as long as
 * nothing mutates a Message instance once it's reached a live chat composition - see
 * MessageDisplayMapper, which is the only place in the chat display path that used to do that.
 */
@Immutable
data class Message(
    var localPK: Long = 0L,
    var id: String? = null,
    var msgType: MessageType,

    var content: String = "",
    var poll: PollMessage? = null,
    var systemEvent: SystemEventMessage? = null,
    /** Name and size of a sent file, null for every other message. Stays when the file [mediaExpired]. */
    val file: MessageFile? = null,
    /** Name of the picture, voice message or sent file in the app's storage, null until it is here. */
    var mediaPath: String? = null,

    /** Null for SYSTEM messages: the server writes them, the actor is in [systemEvent]. */
    var senderId: String?,
    /** The chat this message belongs to, DIRECT or GROUP. */
    var chatId: String,
    var sendDate: String = "",
    var changeDate: String = "",
    var deleted: Boolean = false,
    var edited: Boolean = false,

    var answerId: String? = null,
    var sent: Boolean = false,
    var myMessage: Boolean,
    var readByMe: Boolean,
    var minimizeMessage: MessageMinimal = MessageMinimal.NONE,
    var senderColor: Int = 0,
    var readers : List<MessageReader>,
    var reactions: List<Reaction> = emptyList(),
    var version: Long = 0L,
    /**
     * The server version this message was created with; never changes. 0 for rows that never came
     * from the server (pending send, push row). The loaded history of a chat is cut by it.
     */
    var createdVersion: Long = 0L,
    var clientMessageId: String? = null,
    /**
     * The server deleted the content: never download it again. A picture or voice message after 60
     * days, a file after 5, a [viewOnce] message (text too) after everybody opened it or 5 days unopened.
     * For a [viewOnce] message of somebody else already true once the own user opened it.
     */
    var mediaExpired: Boolean = false,
    /** Can be opened only once, then the content is gone. Who opened it: [MessageReader.openedAt]. */
    val viewOnce: Boolean = false,
) {
    /**
     * A [viewOnce] message whose content is gone for the own user: opened, or deleted on the server. Nothing
     * of it is left on this device, unlike a normal message with [mediaExpired], which keeps its copy.
     */
    val isViewOnceGone: Boolean get() = viewOnce && mediaExpired

    fun isPicture(): Boolean = msgType == MessageType.IMAGE
    fun isAudio(): Boolean = msgType == MessageType.AUDIO

    fun isText() : Boolean = msgType == MessageType.TEXT

    fun getSendDateAsLong(): Long = sendDate.toLongOrNull() ?: 0L

    fun wasSentToday(): Boolean =
        Clock.System.todayIn(TimeZone.currentSystemDefault()) == Instant.fromEpochMilliseconds(getSendDateAsLong()).toLocalDateTime(
        TimeZone.currentSystemDefault()).date

    fun isReadById(id: String): Boolean =
        readers.any { it.readerId == id }

    /**
     * Whether this user opened this [viewOnce] message, or heard this normal voice message to its end. Needs [readers].
     * Keywords: view once, opened, heard, voice, reader, user
     */
    fun isOpenedById(id: String): Boolean =
        readers.any { it.readerId == id && it.openedAt != null }

    /** The user ids a one-line preview of this message names: the people of a system message, else the sender. */
    fun previewUserIds(): List<String> = systemEvent?.userIds() ?: listOfNotNull(senderId)

    /**
     * Every user id this message shows a name or picture for: the sender (a system message has
     * none), readers, reactions, poll voters, and the people a system message names.
     */
    fun shownUserIds(): Set<String> = buildSet {
        senderId?.let { add(it) }
        readers.forEach { add(it.readerId) }
        reactions.forEach { add(it.userId) }
        poll?.let { addAll(it.voterIds()) }
        systemEvent?.let { addAll(it.userIds()) }
    }

    // The own changes that still wait for the connection (offline queue), laid over the server's
    // state so the chat shows them at once. A waiting delete needs nothing here: the message is left out.

    /** With the own reaction [content] put on ([add]) or taken off. */
    fun withWaitingReaction(ownUserId: String, content: String, add: Boolean, reactedAt: Long): Message {
        val isOn = reactions.any { it.userId == ownUserId && it.content == content }
        if (isOn == add) return this
        val others = reactions.filterNot { it.userId == ownUserId && it.content == content }
        return copy(reactions = if (add) others + Reaction(userId = ownUserId, content = content, reactedAt = reactedAt) else others)
    }

    /** With the own vote on [optionId], in the poll or one of its sub polls. */
    fun withWaitingVote(ownUserId: String, optionId: String, selected: Boolean, votedAt: Long): Message {
        val poll = poll ?: return this
        return copy(poll = poll.withOwnVote(ownUserId, optionId, selected, votedAt))
    }

    /**
     * With the own user as somebody who heard this voice message. An earlier time stays.
     * Keywords: voice, heard, played, reader, waiting, offline
     */
    fun withWaitingHeard(ownUserId: String, heardAt: Long): Message {
        if (isOpenedById(ownUserId)) return this
        val reader = readers.firstOrNull { it.readerId == ownUserId }
            ?: MessageReader(messageId = id.orEmpty(), readerId = ownUserId, readDate = heardAt.toString())
        return copy(readers = readers.filterNot { it.readerId == ownUserId } + reader.copy(openedAt = heardAt))
    }

    /** With the new text of an own message. */
    fun withWaitingEdit(content: String): Message = copy(content = content, edited = true)

    /** Ids and flags only: the text never goes into logs. */
    override fun toString(): String = buildString {
        appendLine("Message {")
        appendLine("  id: $id")
        appendLine("  type: $msgType")
        appendLine("  chat: $chatId")
        appendLine("  from: $senderId")
        appendLine("  myMessage: $myMessage")
        appendLine("  readByMe: $readByMe")
        appendLine("  sent: $sent")
        appendLine("  deleted: $deleted")
        appendLine("  readers: ${readers.size}")
        appendLine("  sendDate:\t\t $sendDate")
        appendLine("  lastChanged:\t $changeDate")
        appendLine("  version: $version (created $createdVersion)")
        if (answerId != null) appendLine("  answerId: $answerId")
        append("}")
    }
}

/** What the bubble of a [Message.viewOnce] message shows in place of its content, see [viewOnceCover]. */
enum class ViewOnceCover {
    /** Not opened yet: a tap opens it. */
    CLOSED,
    /** Was opened, the content is gone. */
    OPENED,
    /** The server deleted it before it was opened. */
    UNAVAILABLE,
}

/**
 * What covers the content of a view-once message, null = the content shows: a normal message, the own one
 * until the server deletes it, and one that is open right now (it has its content back then, although it
 * counts as [Message.isViewOnceGone]). Needs the readers.
 * Keywords: view once, cover, closed, opened, state, bubble
 */
fun Message.viewOnceCover(ownUserId: String): ViewOnceCover? = when {
    !viewOnce -> null
    !isViewOnceGone -> if (myMessage) null else ViewOnceCover.CLOSED
    content.isNotEmpty() || !mediaPath.isNullOrEmpty() -> null
    if (myMessage) readers.any { it.openedAt != null } else isOpenedById(ownUserId) -> ViewOnceCover.OPENED
    else -> ViewOnceCover.UNAVAILABLE
}

/**
 * Whether the server refused the upload of this unsent message (daily limit, disk full) less than a day
 * ago, so it is not tried again yet (user, 2027-01-01): each try sends the whole file. The moment of the
 * refusal is its [Message.changeDate], which is the same as [Message.sendDate] before.
 * Keywords: unsent, upload, refused, limit, wait, retry, next day
 */
fun Message.waitsAfterRefusal(nowMillis: Long): Boolean {
    val refusedAt = changeDate.toLongOrNull() ?: return false
    return !sent && refusedAt > getSendDateAsLong() && nowMillis - refusedAt < 1.days.inWholeMilliseconds
}

/**
 * What a message says in one line: the only rule for the chat list, reply quotes, shared content and
 * notifications. Its text, caption, poll title or file name; without one the word for its type. Of a
 * [Message.viewOnce] message only the type, never its content, also for the sender. May
 * hold raw mentions and links. Not for SYSTEM messages, their text comes from `systemEventText`.
 * Keywords: message, preview, one line, headline, last message, quote, notification
 */
fun Message.previewText(): UiText {
    if (viewOnce) return UiText.StringResourceText(
        when (msgType) {
            MessageType.IMAGE -> Res.string.view_once_photo_preview
            MessageType.AUDIO -> Res.string.view_once_voice_preview
            MessageType.FILE -> Res.string.view_once_file_preview
            else -> Res.string.view_once_text_preview
        }
    )
    val text = poll?.title ?: content.ifBlank { file?.name.orEmpty() }
    return when (msgType) {
        MessageType.UNKNOWN -> UiText.StringResourceText(Res.string.message_unknown_type)
        MessageType.TEXT, MessageType.SYSTEM -> UiText.DynamicString(text)
        MessageType.IMAGE, MessageType.AUDIO, MessageType.FILE, MessageType.POLL ->
            if (text.isBlank()) UiText.StringResourceText(msgType.wordRes()) else UiText.DynamicString(text)
    }
}

enum class MessageMinimal {
    NONE, FIRST, MIDDLE, LAST
}

