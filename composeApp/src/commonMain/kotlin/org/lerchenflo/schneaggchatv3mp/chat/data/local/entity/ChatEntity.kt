package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.HistoryVisibility
import org.lerchenflo.schneaggchatv3mp.chat.domain.MembershipState

/** One DIRECT or GROUP chat. See [org.lerchenflo.schneaggchatv3mp.chat.domain.Chat]. */
@Entity(
    tableName = "chats",
    indices = [
        // ChatDao.getDirectChatIdForUser: the DIRECT chat of a friend
        Index(value = ["partnerUserId"]),
    ]
)
data class ChatEntity(
    @PrimaryKey(autoGenerate = false)
    val id: String,
    val type: ChatType,
    /** DIRECT: the other member. Null for GROUP. */
    val partnerUserId: String? = null,
    val name: String = "",
    var profilePictureUrl: String = "",
    val description: String = "",
    val createDate: Long,
    val updatedAt: Long,
    val profilePicUpdatedAt: Long = 0L,
    val expiresAt: Long? = null,
    val membersCanAdd: Boolean = false,
    val membershipVersion: Long = 0L,
    val historyVisibility: HistoryVisibility = HistoryVisibility.FULL,
    /** The own mute flag (private, synced through the server). */
    val muted: Boolean = false,
    val membershipState: MembershipState = MembershipState.ACTIVE,
    /** The four fork columns are all set on a forked GROUP chat, all null otherwise. */
    val forkParentChatId: String? = null,
    val forkParentName: String? = null,
    val forkedAt: Long? = null,
    val forkedBy: String? = null,
)
