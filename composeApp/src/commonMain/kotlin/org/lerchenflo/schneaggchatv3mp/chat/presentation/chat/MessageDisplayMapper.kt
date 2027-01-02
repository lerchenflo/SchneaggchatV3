package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMember
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageDisplayItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageMinimal
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageReader
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.ReaderUi
import org.lerchenflo.schneaggchatv3mp.chat.domain.SenderInfo
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.chat.domain.ViewOnceKept
import org.lerchenflo.schneaggchatv3mp.chat.domain.ViewOnceOpened
import org.lerchenflo.schneaggchatv3mp.chat.domain.isAboutUser
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

private const val TIME_TO_MINIMIZE = 30_000L //Time between messages to remove name and space between messages (in ms)

/**
 * Turns the raw message/user/chat-member lists into the list the chat's LazyColumn renders.
 *
 * Never mutates Message or MessageReader - both are safe to treat as immutable as long as
 * nothing on this path writes to them. That, together with @Immutable on MessageDisplayItem, is
 * what lets Compose skip recomposing a row whose resolved content didn't change.
 */
class MessageDisplayMapper {

    /**
     * [olderReplyTargets] holds the replied-to messages that are not in [messages] (older than the
     * loaded window), keyed by id, so a reply's preview survives the window cut.
     *
     * [users] holds the name and picture of every user id the messages name (senders, readers,
     * reactions, system message actors and targets).
     */
    fun map(
        messages: List<Message>,
        olderReplyTargets: Map<String, Message>,
        users: Map<String, UserIdentity>,
        chatType: ChatType,
        /** The chat's members, for their colors (GROUP chats). */
        members: List<ChatMember>,
        newMessagesBoundaryId: String?,
        ownId: String,
        /** The own user's tags: a `@tag` mention of one of them makes the message about the own user. */
        ownTagIds: Set<String>,
        /** Epoch millis, see `SettingsRepository.getHeardMarksStart`. */
        heardMarksStart: Long = 0L,
        /** Shown text of a resolved name (see `userIdentityNameText`). */
        nameText: (UserIdentityName?) -> String,
    ): List<MessageDisplayItem> {
        val memberMap = members.associateBy { it.userId }
        val messagesById = messages.associateBy { it.id }
        val inGroupChat = chatType == ChatType.GROUP

        fun resolveName(userId: String?) = nameText(userId?.let { users[it]?.name })

        fun picturePathFor(userId: String) = users[userId]?.profilePictureUrl.orEmpty()

        fun senderInfoFor(userId: String?) = SenderInfo(
            name = resolveName(userId),
            color = userId?.let { memberMap[it]?.color } ?: 0,
            inGroupChat = inGroupChat,
        )

        val readersToDisplayPerMessage = newestReadPerReader(messages)

        val displayItems = mutableListOf<MessageDisplayItem>()

        messages.forEachIndexed { index, message ->
            val currentDateLong = message.sendDate.toLongOrNull() ?: 0
            val currentDate = message.sendDate.toLongOrNull()?.toLocalDate()
            val nextDate = if (index + 1 in messages.indices) {
                messages[index + 1].sendDate.toLongOrNull()?.toLocalDate()
            } else null

            // System messages are server-authored event lines, not chat bubbles - they have no
            // sender, so none of the sender/color/reader/reaction resolution below is meaningful. Emit a standalone display item instead and
            // skip straight to the shared new-messages/date-divider bookkeeping.
            if (message.msgType == MessageType.SYSTEM) {
                val event = message.systemEvent
                if (event != null) {
                    displayItems.add(
                        MessageDisplayItem.SystemMessage(
                            id = "sys_${message.localPK}",
                            event = event,
                            names = event.userIds().associateWith { users[it]?.name ?: UserIdentityName.Unknown },
                        )
                    )
                }

                if (newMessagesBoundaryId != null && message.id == newMessagesBoundaryId) {
                    displayItems.add(MessageDisplayItem.NewMessagesDivider)
                }

                if (currentDate != nextDate && currentDate != null) {
                    displayItems.add(
                        MessageDisplayItem.DateDivider(
                            id = "divider_${currentDate}",
                            dateMillis = message.sendDate.toLong(),
                            dateString = formatDate(currentDate)
                        )
                    )
                }

                return@forEachIndexed
            }

            val sender = senderInfoFor(message.senderId)

            val replyMessage = message.answerId?.let { messagesById[it] ?: olderReplyTargets[it] }

            // Poll voters with name and picture, for the poll's voter avatars and voter list
            val resolvedVoters = message.poll?.voterIds().orEmpty()
                .mapNotNull { voterId -> users[voterId]?.let { voterId to it } }
                .toMap()

            val resolvedReaderList = message.readers.map { reader ->
                ReaderUi(
                    id = reader.readerId,
                    name = resolveName(reader.readerId),
                    picturePath = picturePathFor(reader.readerId),
                    readAtMillis = reader.getReadDateAsLong(),
                    heardAtMillis = reader.openedAt.takeIf { message.isAudio() && !message.viewOnce },
                )
            }

            val resolvedReactions = message.reactions.associate { reaction ->
                reaction.userId to resolveName(reaction.userId)
            }

            // Use the message's unique ID to look up the grouped readers
            val readersAtThisMessage = readersToDisplayPerMessage[message.id]
            if (!readersAtThisMessage.isNullOrEmpty()) {
                val readerBarList = readersAtThisMessage.map { reader ->
                    ReaderUi(
                        id = reader.readerId,
                        name = resolveName(reader.readerId),
                        picturePath = picturePathFor(reader.readerId),
                        readAtMillis = reader.getReadDateAsLong(),
                    )
                }
                displayItems.add(
                    MessageDisplayItem.ReaderBar(
                        id = "readers_${message.id}",
                        readerList = readerBarList
                    )
                )
            }

            val hasPrevNeighbor = if (index + 1 in messages.indices) {
                val prevDate_ = messages[index + 1].sendDate.toLongOrNull() ?: 0
                val nextSenderId = messages[index + 1].senderId
                if (currentDateLong - prevDate_ in 0..TIME_TO_MINIMIZE && nextSenderId == message.senderId) {
                    true
                } else false
            } else false

            val hasNextNeighbor = if (index - 1 in messages.indices) {
                val nextDate_ = messages[index - 1].sendDate.toLongOrNull() ?: 0
                val nextSenderId = messages[index - 1].senderId
                if (nextDate_ - currentDateLong in 0..TIME_TO_MINIMIZE && nextSenderId == message.senderId) {
                    true
                } else false
            } else false

            val minimalState = when {
                hasPrevNeighbor && hasNextNeighbor -> MessageMinimal.MIDDLE
                hasPrevNeighbor -> MessageMinimal.LAST
                hasNextNeighbor -> MessageMinimal.FIRST
                else -> MessageMinimal.NONE
            }

            displayItems.add(
                MessageDisplayItem.MessageItem(
                    id = "msg_${message.localPK}",
                    message = message,
                    sender = sender,
                    messageMinimal = minimalState,
                    resolvedVoters = resolvedVoters,
                    resolvedReaderList = resolvedReaderList,
                    resolvedReactions = resolvedReactions,
                    replyMessage = replyMessage,
                    replySender = replyMessage?.let { senderInfoFor(it.senderId) },
                    isAboutMe = message.isAboutUser(ownId, ownTagIds, replyMessage, chatType),
                    viewOnceOpened = message.viewOnceOpened(chatType, members, ownId),
                    viewOnceKept = if (message.isKeptByReceiver()) {
                        ViewOnceKept(byName = message.readers.first { it.openedAt != null }.readerId
                            .takeIf { chatType == ChatType.DIRECT }?.let { resolveName(it) })
                    } else null,
                    notHeard = message.isAudio() && !message.viewOnce && !message.myMessage &&
                        currentDateLong >= heardMarksStart && !message.isOpenedById(ownId),
                )
            )

            if (newMessagesBoundaryId != null && message.id == newMessagesBoundaryId) {
                displayItems.add(MessageDisplayItem.NewMessagesDivider)
            }

            if (currentDate != nextDate && currentDate != null) {
                displayItems.add(
                    MessageDisplayItem.DateDivider(
                        id = "divider_${currentDate}",
                        dateMillis = message.sendDate.toLong(),
                        dateString = formatDate(currentDate)
                    )
                )
            }
        }

        return displayItems
    }

    /**
     * Whether this own picture was sent as view once and a receiver kept it in the chat: only view-once pictures
     * ever have somebody who opened them.
     * Keywords: view once, kept, picture, sender, status
     */
    private fun Message.isKeptByReceiver(): Boolean =
        myMessage && isPicture() && !viewOnce && readers.any { it.openedAt != null }

    /**
     * Who opened this own view-once message, null for every other one. Like on the server, people who left
     * the group or joined after it was sent don't count.
     * Keywords: view once, opened, count, members, sender, status
     */
    private fun Message.viewOnceOpened(chatType: ChatType, members: List<ChatMember>, ownId: String): ViewOnceOpened? {
        if (!viewOnce || !myMessage || !sent || isViewOnceGone) return null
        val openedIds = readers.filter { it.openedAt != null }.mapTo(mutableSetOf()) { it.readerId }
        if (chatType == ChatType.DIRECT) return ViewOnceOpened(opened = openedIds.size, of = 1)
        val sentAt = getSendDateAsLong()
        val canOpen = members.filter { it.userId != ownId && (it.joinDate <= sentAt || it.userId in openedIds) }
        return ViewOnceOpened(opened = canOpen.count { it.userId in openedIds }, of = canOpen.size)
    }

    /**
     * Each reader under the newest message they read only (not repeated on every older one), keyed
     * by message id. [messages] is newest first and a read covers every older message, so a
     * reader's first hit is their place. Read times are not compared: they come from the reader's
     * clock, the reader of an own message gets the server's send time. System messages draw no
     * reader bar, so a read on one would hide the reader everywhere: they are skipped.
     */
    private fun newestReadPerReader(messages: List<Message>): Map<String, List<MessageReader>> {
        val placedReaderIds = mutableSetOf<String>()
        return messages
            .filter { it.msgType != MessageType.SYSTEM }
            .flatMap { message -> message.readers.filter { placedReaderIds.add(it.readerId) } }
            .groupBy { it.messageId }
    }

    private fun formatDate(date: LocalDate): String = "${date.day}.${date.month.ordinal}.${date.year}"

    @OptIn(ExperimentalTime::class)
    private fun Long.toLocalDate(): LocalDate {
        val instant = Instant.fromEpochMilliseconds(this)
        return instant.toLocalDateTime(TimeZone.currentSystemDefault()).date
    }
}
