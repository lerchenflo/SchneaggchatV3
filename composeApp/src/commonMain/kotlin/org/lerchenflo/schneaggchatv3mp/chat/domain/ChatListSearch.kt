package org.lerchenflo.schneaggchatv3mp.chat.domain

import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatselector.ChatFilter

/**
 * Search and filter an already built chat list. Runs in memory so typing in the chat selector never
 * re-subscribes to the database.
 */
fun List<ChatListItem>.applySearchAndFilter(
    searchTerm: String,
    filter: ChatFilter
): List<ChatListItem> {
    val loweredSearch = searchTerm.trim().lowercase()

    return asSequence()
        .filter {
            loweredSearch.isEmpty()
                    || it.name.lowercase().contains(loweredSearch)
                    || it.nickName?.lowercase()?.contains(loweredSearch) == true
        }
        .filter {
            when (filter) {
                ChatFilter.NONE -> true
                ChatFilter.UNREAD -> it.unreadMessageCount > 0
                ChatFilter.GROUPS -> it.type == ChatType.GROUP
                ChatFilter.PERSONS -> it.type == ChatType.DIRECT
            }
        }
        .toList()
}

/**
 * Only the DIRECT chats whose partner is in [friendIds] (the chat selector's tag filter, on top of
 * [applySearchAndFilter]); null keeps the list as it is.
 */
fun List<ChatListItem>.onlyFriendsIn(friendIds: Set<String>?): List<ChatListItem> =
    if (friendIds == null) this else filter { it.type == ChatType.DIRECT && it.partnerUserId in friendIds }
