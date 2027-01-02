package org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails.sharedcontent

import androidx.compose.runtime.Immutable
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageFile
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.SystemEventMessage
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.chat.domain.previewText
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText

/**
 * One image shared in the chat, flattened for the grid. [messageId] is null for a message that has
 * not reached the server yet - such a row can still be shown, it just can not be jumped to.
 * [pictureUrl] is null while the file is not on this device yet (older than the auto-download
 * window): the grid shows a tap-to-download cell, [message] is what the download needs.
 */
@Immutable
data class SharedImageItem(
    val messageId: String?,
    val pictureUrl: String?,
    val message: Message,
    val caption: String,
    val senderName: UserIdentityName,
    val sendDate: Long,
)

/**
 * One url shared in the chat. A message carrying several links produces one item per link, so
 * [messageId] is not unique across the list - see [SharedContentState.links] for the list key.
 */
@Immutable
data class SharedLinkItem(
    val messageId: String?,
    val url: String,
    val senderName: UserIdentityName,
    val sendDate: Long,
)

/**
 * One message of the MESSAGES tab. [headline] is its [previewText]; a system message shows its
 * [systemEvent] instead. [messageId] is null for a message that has not reached the server yet.
 */
@Immutable
data class SharedMessageItem(
    val messageId: String?,
    val localPK: Long,
    val type: MessageType,
    val headline: UiText,
    val pictureUrl: String?,
    /** Name and size of a sent file, null for other types. */
    val file: MessageFile?,
    val systemEvent: SystemEventMessage?,
    // Names of the people the system event names (empty for other types)
    val systemEventNames: Map<String, UserIdentityName>,
    val senderName: UserIdentityName,
    val sendDate: Long,
    val poll: SharedPollInfo?,
)

/** Poll summary for a [SharedMessageItem] of type POLL. */
@Immutable
data class SharedPollInfo(
    val voterCount: Int,
    val subPollCount: Int,
    val isClosed: Boolean,
)
