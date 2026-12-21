package org.lerchenflo.schneaggchatv3mp.chat.data.local.entity

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageMinimal
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.PollMessage
import org.lerchenflo.schneaggchatv3mp.chat.domain.Reaction
import org.lerchenflo.schneaggchatv3mp.chat.domain.SystemEventMessage

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["id"], unique = true),
        // One chat's messages newest first: MessageDao.getMessagesByChatIdFlow's LIMIT reads only
        // that many rows straight from the index instead of sorting the whole chat.
        Index(value = ["chatId", "sendDate"]),
        // Covers the counters of ChatDao.getChatListRowsFlow, MessageDao.getLastMessagePerChatFlow
        // and getUnreadChatCountFlow: all three re-run on every message change and would otherwise
        // scan whole rows including content/poll/reaction payloads. The leading columns are
        // getUnreadChatCountFlow's equalities; chatId follows them so it groups without a sort;
        // deleted and createdVersion let the "shown" filter (see ChatHistoryEdgeEntity) run on
        // the index too.
        Index(value = ["readByMe", "myMessage", "chatId", "msgType", "sent", "deleted", "createdVersion", "sendDate"]),
        Index(value = ["sent"]),
        // Lets sync/socket reconciliation find a still-pending row by clientMessageId when no
        // row has the server id yet. Safe as unique despite being nullable - SQLite treats every
        // NULL as distinct from every other NULL in a unique index.
        Index(value = ["clientMessageId"], unique = true),
    ]
)
data class MessageEntity(

    @PrimaryKey(autoGenerate = true)
    var localPK : Long = 0L,

    var id: String? = null,

    var msgType: MessageType,

    var content: String = "",
    var poll: PollMessage? = null,
    var systemEvent: SystemEventMessage? = null,
    // File name of the picture (IMAGE) or voice message (AUDIO) on this device, null until it is here
    var mediaPath: String? = null,

    // Null for SYSTEM messages (written by the server)
    var senderId: String?,

    // The DIRECT or GROUP chat this message belongs to
    var chatId: String,

    // Epoch millis. Stored as a number (not the domain Message's String) so it sorts and indexes
    // numerically; 0 means unknown - see Message.toEntity / MessageEntity.toMessage.
    var sendDate: Long = 0L,

    var updatedAt: String = "",

    var deleted: Boolean = false,

    var edited: Boolean = false,

    var myMessage: Boolean, //Keep track if this is a message sent by me or not
    var readByMe: Boolean,


    var answerId: String? = null,

    var sent: Boolean = false,

    var reactions: List<Reaction> = emptyList(),

    var version: Long = 0L,

    // The server version this message was created with, never changes; 0 for local rows (pending
    // send, push row). A chat shows rows from its ChatHistoryEdgeEntity.edge up.
    var createdVersion: Long = 0L,

    // Send idempotency key, generated once when the message is first queued and reused on
    // every retry (offline resend, lost response) so the server can dedup a retried send
    // instead of creating a second message. Never set on a message we received.
    var clientMessageId: String? = null,

    // Server deleted the media file (older than 60 days), see Message.mediaExpired
    var mediaExpired: Boolean = false,

    ) {
    @Ignore
    var minimizeMessage: MessageMinimal = MessageMinimal.NONE

    @Ignore
    var senderColor: Int = 0

}
