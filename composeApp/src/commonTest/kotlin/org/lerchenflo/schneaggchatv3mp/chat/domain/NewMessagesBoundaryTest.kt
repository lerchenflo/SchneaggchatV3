package org.lerchenflo.schneaggchatv3mp.chat.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.lerchenflo.schneaggchatv3mp.testutil.testMessage
import kotlin.test.Test

/**
 * The "new messages" divider as ChatViewModel builds it: captured on the first list of an open
 * chat ([newMessagesBoundary]), then checked again on every later list ([withLateNewMessages]).
 *
 * Read times come from the reader's clock (the `setread` timestamp, the server takes it when it is
 * within a minute of its own), send times from the server's clock. A read time can therefore lie
 * before the send time of a message that was read: the phone clock is behind, or a second message
 * arrived while the read request was on its way (the server marks it read with the earlier time).
 */
class NewMessagesBoundaryTest {

    private val chatId = "chat"
    private val ownId = "me"
    private val otherId = "anna"

    private fun fromOther(id: String, sendDate: Long, readAt: Long? = null, msgType: MessageType = MessageType.TEXT) =
        testMessage(id = id, senderId = otherId, chatId = chatId, sendDate = sendDate, readByMe = readAt != null, msgType = msgType)
            .copy(readers = listOfNotNull(readAt?.let { MessageReader(messageId = id, readerId = ownId, readDate = it.toString()) }))

    private fun systemLine(id: String, sendDate: Long) =
        testMessage(id = id, senderId = otherId, chatId = chatId, sendDate = sendDate, readByMe = true, msgType = MessageType.SYSTEM)
            .copy(senderId = null, readers = listOf(MessageReader(messageId = id, readerId = ownId, readDate = sendDate.toString())))

    /** First list of the opened chat, then the same chat after the sync (everything read now). */
    private fun dividerAfterOpen(firstList: List<Message>, laterList: List<Message>): String? =
        firstList.newMessagesBoundary()?.withLateNewMessages(laterList)?.messageId

    @Test
    fun `a message read live with a read time before its send time stays above the divider`() {
        // Phone 2 s behind: "hi" arrived at 10_000 and was read on screen, stored as read at 8_600
        val readLive = fromOther("hi", sendDate = 10_000, readAt = 8_600)
        val unread = fromOther("new", sendDate = 60_000)

        val divider = dividerAfterOpen(
            firstList = listOf(unread, readLive),
            laterList = listOf(unread.copy(readByMe = true), readLive),
        )

        assertThat(divider).isEqualTo("new")
    }

    @Test
    fun `a new system line stays below the divider when the read time is after its send time`() {
        // Phone 30 s ahead: "hi" was read at real 11_000, stored as 41_000; "X added Y" came at 20_000
        val read = fromOther("hi", sendDate = 10_000, readAt = 41_000)
        val added = systemLine("added", sendDate = 20_000)
        val unread = fromOther("new", sendDate = 30_000)

        val divider = dividerAfterOpen(
            firstList = listOf(unread, added, read),
            laterList = listOf(unread.copy(readByMe = true), added, read),
        )

        assertThat(divider).isEqualTo("added")
    }

    @Test
    fun `a picture the sync brings in after opening moves the divider above it`() {
        // Opened from the text push: the picture before it comes with the sync
        val read = fromOther("hi", sendDate = 10_000, readAt = 11_000)
        val picture = fromOther("picture", sendDate = 20_000, msgType = MessageType.IMAGE)
        val text = fromOther("text", sendDate = 21_000)

        val divider = dividerAfterOpen(
            firstList = listOf(text, read),
            laterList = listOf(text, picture, read),
        )

        assertThat(divider).isEqualTo("picture")
    }
}
