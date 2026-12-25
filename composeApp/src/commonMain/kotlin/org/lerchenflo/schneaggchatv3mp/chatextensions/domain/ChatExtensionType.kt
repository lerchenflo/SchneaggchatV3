package org.lerchenflo.schneaggchatv3mp.chatextensions.domain

import kotlinx.serialization.Serializable

/**
 * The kinds of extension a group can hold. The names are the wire and database values shared with
 * the server, so never rename an entry.
 */
@Serializable
enum class ChatExtensionType {
    SHARED_TEXT,
    SPLIT,
    QUOTES,
    ROUTE_PLANNER,
    GIFT_LIST;

    /** Whether users can create and see extensions of this type. */
    val isAvailable: Boolean
        get() = when (this) {
            SPLIT, SHARED_TEXT, ROUTE_PLANNER, QUOTES, GIFT_LIST -> true
        }
}
