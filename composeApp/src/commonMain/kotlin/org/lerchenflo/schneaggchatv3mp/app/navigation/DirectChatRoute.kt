package org.lerchenflo.schneaggchatv3mp.app.navigation

import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository

/**
 * Where tapping a user who should be messaged leads: their DIRECT chat when one exists, else the
 * user popup (not friends: send or accept a request). The client never creates a DIRECT chat, the
 * server does at the friendship accept. [name] is shown in the popup until the user is stored.
 */
suspend fun ChatRepository.directChatRoute(userId: String, name: String? = null): Route =
    getDirectChatIdForUser(userId)?.let { chatId -> Route.Chat(chatId = chatId) }
        ?: Route.UserPopup(userId = userId, name = name)
