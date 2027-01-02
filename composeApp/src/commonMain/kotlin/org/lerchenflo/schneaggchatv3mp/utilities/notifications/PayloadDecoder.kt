package org.lerchenflo.schneaggchatv3mp.utilities.notifications

import kotlinx.serialization.json.Json
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.events.domain.EventUpdateChange
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames

/** What a map sighting push reports. The names are wire names and must match the server. */
enum class MapSightingType { POLICE, RADAR }

sealed interface DecodedNotification {
    data class Message(
        val msgId: String,
        val senderName: String,
        val messageType: MessageType,
        /** The chat the message belongs to, DIRECT or GROUP; null when the push carries none. */
        val chatId: String?,
        val chatType: ChatType,
        /** The group's name; "" for a DIRECT chat (the sender names it). */
        val chatName: String,
        //Message text for TEXT messages, the emoji for reactions. Plaintext.
        val content: String,
        //The sender, for a reaction the reacting user
        val senderId: String,
        val reaction: Boolean = false,
        //Lets a provisional push-upserted message sort correctly without waiting for sync.
        val sendDate: Long = 0L,
        val answerId: String = "",
        /** See [org.lerchenflo.schneaggchatv3mp.chat.domain.Message.viewOnce]. [content] is "" then, except for a reaction. */
        val viewOnce: Boolean = false,
    ) : DecodedNotification {
        val inGroupChat: Boolean get() = chatType == ChatType.GROUP
    }

    data class FriendRequest(
        val requesterId: String,
        val requesterName: String,
        val accepted: Boolean,
    ) : DecodedNotification

    data class System(
        val title: String,
        val message: String,
    ) : DecodedNotification

    data class Birthday(
        val birthdayUserId: String,
        val birthdayUserName: String,
        val ownBirthday: Boolean,
    ) : DecodedNotification

    /** Someone wants to wake us. Android only - handled by the alarm service, not the Notifier. */
    data class Wake(
        val senderId: String,
        val senderName: String,
        val reason: String,
        /** The chat the wake was sent in, DIRECT or GROUP. */
        val chatId: String,
        /** The group's name; "" for a DIRECT chat. */
        val chatName: String,
        //How many people were woken by the same request, us included
        val wokenUserCount: Int,
        val wokenDeviceCount: Int,
    ) : DecodedNotification {
        // The wake push has no chat type: only a GROUP chat has a name
        val isGroupWake: Boolean get() = chatName.isNotEmpty()
    }

    /** A new event was created that this user is invited to. */
    data class Event(
        val eventId: String,
        val eventTitle: String,
        val creatorId: String,
        val creatorName: String,
        /** Set when a group member invited the user to this event; "" for a normal new-event push. */
        val inviterId: String = "",
        val inviterName: String = "",
    ) : DecodedNotification

    /**
     * A new public event (plans/LOCATION_NOTIFICATIONS_PLAN.md): [tagNames] when it fits an own
     * hobby, [areaName] when it lies in a named notification area. Tapping it opens the event.
     */
    data class PublicEvent(
        val eventId: String,
        val eventTitle: String,
        val creatorId: String,
        val creatorName: String,
        val startDate: Long,
        val tagId: String?,
        val tagNames: TagNames?,
        val areaName: String?,
    ) : DecodedNotification

    /**
     * Reminder before an event the user is going to; [leadMinutes] is the configured lead time. With
     * [signupDeadline] it reminds someone without a final answer that sign-up ends then.
     */
    data class EventReminder(
        val eventId: String,
        val eventTitle: String,
        val startDate: Long,
        val leadMinutes: Int,
        val signupDeadline: Long? = null,
    ) : DecodedNotification

    /** An event's start or location changed, it was cancelled, or its sign-up ended for a Maybe. [startDate] is the new start. */
    data class EventUpdate(
        val eventId: String,
        val eventTitle: String,
        val changes: Set<EventUpdateChange>,
        val startDate: Long,
        val actorName: String,
    ) : DecodedNotification

    /** A friend invites to a live online game; [message]: their own words, "" for none. */
    data class GameInvite(
        val lobbyId: String,
        /** Name of the game on the wire, this app version may not know it. */
        val gameId: String,
        val inviterId: String,
        val inviterName: String,
        val message: String,
        val expiresAt: Long?,
    ) : DecodedNotification

    /** Police or a mobile radar was seen. Never says who reported it. */
    data class MapSighting(
        val entryId: String,
        val entryName: String,
        val sightingType: MapSightingType,
        /** The named notification area it was seen in, if any. */
        val areaName: String? = null,
    ) : DecodedNotification
}

object PayloadDecoder {
    /**
     * The notification in a push's [data] fields, null for an unknown `_class` or a missing id.
     * Keywords: decode, push, payload, notification, firebase, fields
     */
    fun decode(data: Map<String, String>): DecodedNotification? {
        return when (data["_class"]) {
            "message" -> {
                val chatName = data["chatName"] ?: ""
                DecodedNotification.Message(
                    msgId = data["msgId"] ?: return null,
                    senderName = data["senderName"] ?: "",
                    messageType = data["messageType"]?.ifBlank { null }?.let { MessageType.fromServerName(it) } ?: MessageType.TEXT,
                    chatId = data["chatId"]?.ifBlank { null },
                    // An unreadable type: only a GROUP chat has a name
                    chatType = ChatType.entries.firstOrNull { it.name == data["chatType"] }
                        ?: if (chatName.isNotEmpty()) ChatType.GROUP else ChatType.DIRECT,
                    chatName = chatName,
                    content = data["content"] ?: "",
                    senderId = data["senderId"] ?: "",
                    reaction = data["reaction"]?.toBoolean() ?: false,
                    sendDate = data["sendDate"]?.toLongOrNull() ?: 0L,
                    answerId = data["answerId"] ?: "",
                    viewOnce = data["viewOnce"]?.toBoolean() ?: false,
                )
            }
            "friend_request" -> DecodedNotification.FriendRequest(
                requesterId = data["requesterId"] ?: "",
                requesterName = data["requesterName"] ?: "",
                accepted = data["accepted"]?.toBoolean() ?: false,
            )
            "system" -> DecodedNotification.System(
                title = data["title"] ?: "Schneaggchat",
                message = data["message"] ?: "",
            )
            "birthday" -> DecodedNotification.Birthday(
                birthdayUserId = data["birthdayUserId"] ?: "",
                birthdayUserName = data["birthdayUserName"] ?: "",
                ownBirthday = data["ownBirthday"]?.toBoolean() ?: false,
            )
            "wake" -> DecodedNotification.Wake(
                senderId = data["senderId"] ?: return null,
                senderName = data["senderName"] ?: "",
                reason = data["reason"] ?: "",
                chatId = data["chatId"] ?: "",
                chatName = data["chatName"] ?: "",
                wokenUserCount = data["wokenUserCount"]?.toIntOrNull() ?: 1,
                wokenDeviceCount = data["wokenDeviceCount"]?.toIntOrNull() ?: 1,
            )
            "event" -> DecodedNotification.Event(
                eventId = data["eventId"] ?: return null,
                eventTitle = data["eventTitle"] ?: "",
                creatorId = data["creatorId"] ?: "",
                creatorName = data["creatorName"] ?: "",
                inviterId = data["inviterId"] ?: "",
                inviterName = data["inviterName"] ?: "",
            )
            "public_event" -> DecodedNotification.PublicEvent(
                eventId = data["eventId"] ?: return null,
                eventTitle = data["eventTitle"] ?: "",
                creatorId = data["creatorId"] ?: "",
                creatorName = data["creatorName"] ?: "",
                startDate = data["startDate"]?.toLongOrNull() ?: 0L,
                tagId = data["tagId"]?.takeIf { it.isNotBlank() },
                tagNames = data["tagNameEn"]?.takeIf { it.isNotBlank() }?.let { english ->
                    TagNames(english = english, german = data["tagNameDe"], italian = data["tagNameIt"], vori = data["tagNameDeAt"])
                },
                areaName = data["areaName"]?.takeIf { it.isNotBlank() },
            )
            "event_reminder" -> DecodedNotification.EventReminder(
                eventId = data["eventId"] ?: return null,
                eventTitle = data["eventTitle"] ?: "",
                startDate = data["startDate"]?.toLongOrNull() ?: 0L,
                leadMinutes = data["leadMinutes"]?.toIntOrNull() ?: 0,
                signupDeadline = data["signupDeadline"]?.toLongOrNull(),
            )
            // `changes` arrives as a JSON array string, e.g. ["START","LOCATION"]
            "event_update" -> DecodedNotification.EventUpdate(
                eventId = data["eventId"] ?: return null,
                eventTitle = data["eventTitle"] ?: "",
                // Unreadable changes still show the alert, with the generic "updated the event" text
                changes = EventUpdateChange.parse(
                    runCatching { Json.decodeFromString<List<String>>(data["changes"] ?: "") }.getOrDefault(emptyList())
                ),
                startDate = data["startDate"]?.toLongOrNull() ?: 0L,
                actorName = data["actorName"] ?: "",
            )
            "game_invite" -> DecodedNotification.GameInvite(
                lobbyId = data["lobbyId"] ?: return null,
                gameId = data["gameId"] ?: "",
                inviterId = data["inviterId"] ?: "",
                inviterName = data["inviterName"] ?: "",
                message = data["message"] ?: "",
                expiresAt = data["expiresAt"]?.toLongOrNull(),
            )
            "map_sighting" -> DecodedNotification.MapSighting(
                entryId = data["entryId"] ?: return null,
                entryName = data["entryName"] ?: "",
                sightingType = MapSightingType.entries.firstOrNull { it.name == data["sightingType"] } ?: return null,
                areaName = data["areaName"]?.takeIf { it.isNotBlank() },
            )
            else -> null
        }
    }
}
