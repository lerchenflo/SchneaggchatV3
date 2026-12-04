package org.lerchenflo.schneaggchatv3mp.chat.domain

/**
 * What [org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository.changeGroupMembers]
 * does with a member of a GROUP chat. Domain copy of the network enum `NetworkChatMemberAction`,
 * entry for entry.
 */
enum class ChatMemberAction {
    ADD_USER,
    REMOVE_USER,
    MAKE_ADMIN,
    REMOVE_ADMIN
}
