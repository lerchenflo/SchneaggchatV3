package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat

import assertk.assertThat
import assertk.assertions.containsExactly
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageDisplayItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageReader
import org.lerchenflo.schneaggchatv3mp.testutil.testMessage
import kotlin.test.Test

/**
 * The reader bar: each reader's picture under the newest message they read. Read times come from
 * the reader's clock (the `setread` timestamp), the reader of an own message is stored with the
 * server's send time, so the two can't be compared.
 */
class MessageDisplayMapperTest {

    private val chatId = "chat"
    private val ownId = "me"
    private val readerId = "anna"

    private fun message(id: String, senderId: String, sendDate: Long, vararg readers: Pair<String, Long>) =
        testMessage(id = id, senderId = senderId, chatId = chatId, sendDate = sendDate, myMessage = senderId == ownId)
            .copy(readers = readers.map { (userId, readAt) -> MessageReader(messageId = id, readerId = userId, readDate = readAt.toString()) })

    private fun readerBars(messages: List<Message>): List<Pair<String, List<String>>> =
        MessageDisplayMapper().map(
            messages = messages,
            olderReplyTargets = emptyMap(),
            users = emptyMap(),
            chatType = ChatType.DIRECT,
            members = emptyList(),
            newMessagesBoundaryId = null,
            ownId = ownId,
            ownTagIds = emptySet(),
            nameText = { "" },
        )
            .filterIsInstance<MessageDisplayItem.ReaderBar>()
            .map { bar -> bar.id to bar.readerList.map { it.id } }

    @Test
    fun `the reader sits under their own answer even when their phone clock is ahead`() {
        // Anna's phone is 30 s ahead: she read "hi" at real 11_000, stored as 41_000, then answered at 20_000
        val hi = message("hi", senderId = ownId, sendDate = 10_000, ownId to 10_000, readerId to 41_000)
        val answer = message("answer", senderId = readerId, sendDate = 20_000, readerId to 20_000)

        assertThat(readerBars(listOf(answer, hi))).containsExactly(
            "readers_answer" to listOf(readerId),
            "readers_hi" to listOf(ownId),
        )
    }
}
