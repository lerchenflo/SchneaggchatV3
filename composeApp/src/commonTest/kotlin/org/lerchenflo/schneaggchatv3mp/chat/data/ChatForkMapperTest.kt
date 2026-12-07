package org.lerchenflo.schneaggchatv3mp.chat.data

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toChat
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.dto.toChat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatForkInfo
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ForkInfoResponse
import org.lerchenflo.schneaggchatv3mp.testutil.testGroup
import kotlin.test.Test

/** The fork info on its way from the server into the database and back. */
class ChatForkMapperTest {

    private val forkInfo = ChatForkInfo(parentChatId = "parent", parentName = "Hiking", forkedAt = 42L, forkedBy = "anna")

    private fun response(forkInfo: ForkInfoResponse?) =
        ChatResponse(id = "fork", type = ChatType.GROUP, updatedAt = 1L, createdAt = 1L, forkInfo = forkInfo)

    @Test
    fun `the server's fork info reaches the chat`() {
        val response = response(ForkInfoResponse(parentChatId = "parent", parentName = "Hiking", forkedAt = 42L, forkedBy = "anna"))

        assertThat(response.toChat(ownId = "me").forkInfo).isEqualTo(forkInfo)
        assertThat(response(forkInfo = null).toChat(ownId = "me").forkInfo).isNull()
    }

    @Test
    fun `the database keeps the fork info`() {
        val group = testGroup("fork")

        assertThat(group.copy(forkInfo = forkInfo).toEntity().toChat().forkInfo).isEqualTo(forkInfo)
        assertThat(group.toEntity().toChat().forkInfo).isNull()
    }
}
