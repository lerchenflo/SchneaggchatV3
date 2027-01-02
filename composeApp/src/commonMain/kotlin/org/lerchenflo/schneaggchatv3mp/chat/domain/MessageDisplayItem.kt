package org.lerchenflo.schneaggchatv3mp.chat.domain

import androidx.compose.runtime.Immutable

/**
 * Sealed class representing different types of items that can be displayed in the chat screen.
 * This allows efficient mixing of messages and date dividers in a single LazyColumn.
 *
 * All variants (and the [Message] they wrap) are safe to mark @Immutable: the mapper that builds
 * them (MessageDisplayMapper) never mutates a Message or MessageReader after construction. That
 * lets Compose skip recomposing a row whose item didn't change, instead of always treating it as
 * unstable because Message happens to declare its fields `var`.
 */
@Immutable
sealed class MessageDisplayItem {
    abstract val id: String

    /**
     * A message item with pre-resolved sender information.
     * Sender name and color are computed once in the flow transformation
     * to avoid repeated lookups during UI recomposition.
     */
    @Immutable
    data class MessageItem(
        override val id: String,
        val message: Message,
        val sender: SenderInfo,  // Pre-resolved name + per-member color
        val messageMinimal: MessageMinimal,
        val resolvedVoters: Map<String, UserIdentity> = emptyMap(), // poll voter id -> name and picture
        val resolvedReaderList: List<ReaderUi> = emptyList(), // full per-message reader list (details dialog)
        val resolvedReactions: Map<String, String> = emptyMap(), // userId -> userName, pre-resolved
        // The message this one answers, pre-resolved so the row needs no list scan - and found
        // even when it lies outside the chat screen's loaded window.
        val replyMessage: Message? = null,
        val replySender: SenderInfo? = null,
        /** Mentions me or answers one of my messages, in a group: the bubble keeps an accent. */
        val isAboutMe: Boolean = false,
        /** Who opened it so far, only for an own sent view-once message that is not gone yet. */
        val viewOnceOpened: ViewOnceOpened? = null,
        /** Only for an own view-once picture that a receiver kept in the chat. */
        val viewOnceKept: ViewOnceKept? = null,
        /** A received voice message the own user has not heard to its end yet. */
        val notHeard: Boolean = false,
    ) : MessageDisplayItem() {
        /** Who heard this own voice message to its end, empty for every other message. */
        val heardBy: List<ReaderUi> = if (message.myMessage) resolvedReaderList.filter { it.heardAtMillis != null } else emptyList()
    }

    /**
     * A date divider to separate messages by day.
     * Date string is pre-formatted to avoid repeated date parsing in UI.
     */
    @Immutable
    data class DateDivider(
        override val id: String,  // e.g., "divider_2023-12-25"
        val dateMillis: Long,
        val dateString: String     // Pre-formatted date string
    ) : MessageDisplayItem()

    @Immutable
    data class ReaderBar(
        override val id: String,
        val readerList: List<ReaderUi>
    ): MessageDisplayItem()

    /**
     * A server-authored WhatsApp-style event line (group renamed, member added, wake sent, ...).
     * Rendered as an inert centered pill - never a bubble, no sender row, no read receipts.
     */
    @Immutable
    data class SystemMessage(
        override val id: String,  // e.g. "sys_${localPK}"
        val event: SystemEventMessage,
        val names: Map<String, UserIdentityName>, // the actor and targets, pre-resolved
    ) : MessageDisplayItem()

    data object NewMessagesDivider : MessageDisplayItem() {
        override val id: String = "new_messages_divider"
    }
}

/** An own view-once picture is a normal one now. [byName]: who kept it, null in a group, where nobody knows who it was. */
@Immutable
data class ViewOnceKept(val byName: String?)

/** How many people [opened] an own view-once message, [of] all who can open it. */
@Immutable
data class ViewOnceOpened(val opened: Int, val of: Int)
