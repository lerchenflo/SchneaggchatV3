package org.lerchenflo.schneaggchatv3mp.chatextensions.domain

import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMember

/** The server's rule: who added the entry, who created the extension, and group admins. */
fun ChatExtension.canDeleteItem(itemCreatedBy: String, userId: String?, members: List<ChatMember>): Boolean =
    userId != null && (
        itemCreatedBy == userId ||
            createdBy == userId ||
            members.any { it.userId == userId && it.admin }
        )
