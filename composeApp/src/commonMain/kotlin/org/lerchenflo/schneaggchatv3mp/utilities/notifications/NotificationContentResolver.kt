package org.lerchenflo.schneaggchatv3mp.utilities.notifications

import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.description
import org.lerchenflo.schneaggchatv3mp.games.domain.live.title
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.policeActiveUntil
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.radarActiveUntil
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames
import org.lerchenflo.schneaggchatv3mp.utilities.device.LanguageService
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.audio
import schneaggchatv3mp.composeapp.generated.resources.event_invite_noti_title
import schneaggchatv3mp.composeapp.generated.resources.friend_birthday_noti_body
import schneaggchatv3mp.composeapp.generated.resources.friend_birthday_noti_title
import schneaggchatv3mp.composeapp.generated.resources.image
import schneaggchatv3mp.composeapp.generated.resources.live_invite_text
import schneaggchatv3mp.composeapp.generated.resources.live_invite_unknown_text
import schneaggchatv3mp.composeapp.generated.resources.map_sighting_noti_police
import schneaggchatv3mp.composeapp.generated.resources.map_sighting_noti_police_area
import schneaggchatv3mp.composeapp.generated.resources.map_sighting_noti_radar
import schneaggchatv3mp.composeapp.generated.resources.map_sighting_noti_radar_area
import schneaggchatv3mp.composeapp.generated.resources.message
import schneaggchatv3mp.composeapp.generated.resources.new_event_noti_title
import schneaggchatv3mp.composeapp.generated.resources.new_friend_accepted_noti
import schneaggchatv3mp.composeapp.generated.resources.new_friend_accepted_noti_body
import schneaggchatv3mp.composeapp.generated.resources.new_friend_request_noti
import schneaggchatv3mp.composeapp.generated.resources.new_friend_request_noti_body
import schneaggchatv3mp.composeapp.generated.resources.new_message_reaction
import schneaggchatv3mp.composeapp.generated.resources.notification_fallback_body
import schneaggchatv3mp.composeapp.generated.resources.own_birthday_noti_body
import schneaggchatv3mp.composeapp.generated.resources.own_birthday_noti_title
import schneaggchatv3mp.composeapp.generated.resources.poll
import schneaggchatv3mp.composeapp.generated.resources.public_event_noti_area
import schneaggchatv3mp.composeapp.generated.resources.public_event_noti_hobby
import schneaggchatv3mp.composeapp.generated.resources.public_event_noti_hobby_area
import schneaggchatv3mp.composeapp.generated.resources.public_event_noti_nearby
import kotlin.math.absoluteValue
import kotlin.time.Clock
import kotlin.time.Instant

//Title of a last-resort notification when not even a sender name is known
internal const val NOTIFICATION_FALLBACK_TITLE = "Schneaggchat"

/**
 * The banner for a push. Null when there is nothing to show; always null for messages and reactions,
 * whose banner is decided together with the socket path in `chat/data/MessageNotifications.kt`.
 */
suspend fun resolveLocalizedContent(
    decoded: DecodedNotification,
): NotificationContent? = when (decoded) {
    is DecodedNotification.Message       -> null
    is DecodedNotification.FriendRequest -> resolveFriendRequest(decoded)
    is DecodedNotification.System        -> resolveSystem(decoded)
    is DecodedNotification.Birthday      -> resolveBirthday(decoded)
    //Wakes never go through the normal notification path - the alarm service owns its own
    //foreground notification, so there is nothing for the Notifier to show.
    is DecodedNotification.Wake          -> null
    is DecodedNotification.Event         -> resolveEvent(decoded)
    is DecodedNotification.PublicEvent   -> publicEventNotificationContent(
        eventId = decoded.eventId,
        eventTitle = decoded.eventTitle,
        creatorId = decoded.creatorId,
        tagNames = decoded.tagNames,
        areaName = decoded.areaName,
    )
    is DecodedNotification.MapSighting   -> resolveMapSighting(decoded)
    is DecodedNotification.EventReminder -> eventReminderNotificationContent(
        eventId = decoded.eventId,
        eventTitle = decoded.eventTitle,
        leadMinutes = decoded.leadMinutes,
        startDate = decoded.startDate,
        signupDeadline = decoded.signupDeadline,
    )
    is DecodedNotification.EventUpdate   -> eventUpdateNotificationContent(
        eventId = decoded.eventId,
        eventTitle = decoded.eventTitle,
        changes = decoded.changes,
        startDate = decoded.startDate,
        actorName = decoded.actorName,
    )
    is DecodedNotification.GameInvite    -> gameInviteNotificationContent(decoded)
}

/**
 * Someone reacted to one of our messages. Shows the reactor's profile picture and opens the chat
 * the message lives in ([chatId], null when unknown). Used by the push path and by the socket path
 * (which spots new reactions itself).
 */
suspend fun reactionNotificationContent(
    msgId: String,
    chatId: String?,
    inGroupChat: Boolean,
    reactorId: String,
    reactorName: String,
    emoji: String,
    messageType: MessageType,
): NotificationContent {
    val typeWord = getString(
        when (messageType) {
            MessageType.TEXT  -> Res.string.message
            MessageType.IMAGE -> Res.string.image
            MessageType.AUDIO -> Res.string.audio
            MessageType.POLL  -> Res.string.poll
            MessageType.SYSTEM -> Res.string.message
        }
    )

    val title = getString(Res.string.new_message_reaction, reactorName, typeWord)

    return NotificationContent(
        id = reactionNotificationId(msgId, reactorName, emoji),
        title = title,
        body = emoji,
        chatId = chatId?.ifBlank { null },
        inGroupChat = inGroupChat,
        avatarUserId = reactorId.ifBlank { null },
        kind = NotificationKind.REACTION,
    )
}

private fun reactionNotificationId(msgId: String, reactorName: String, emoji: String): Int =
    "reaction:$msgId:$reactorName:$emoji".hashCode().absoluteValue

private suspend fun resolveFriendRequest(
    decoded: DecodedNotification.FriendRequest,
): NotificationContent {
    val title: String
    val body: String
    if (decoded.accepted) {
        title = getString(Res.string.new_friend_accepted_noti)
        body = getString(Res.string.new_friend_accepted_noti_body, decoded.requesterName)
    } else {
        title = getString(Res.string.new_friend_request_noti, decoded.requesterName)
        body = getString(Res.string.new_friend_request_noti_body, decoded.requesterName)
    }
    return NotificationContent(
        id = NotificationManager.NotiIdType.FRIEND_REQUEST.baseId,
        title = title,
        body = body,
        avatarUserId = decoded.requesterId.takeIf { it.isNotBlank() },
        kind = NotificationKind.SOCIAL,
    )
}

private fun resolveSystem(
    decoded: DecodedNotification.System,
): NotificationContent = NotificationContent(
    id = NotificationManager.NotiIdType.SERVERMESSAGE.baseId,
    title = decoded.title,
    body = decoded.message,
)

private suspend fun resolveBirthday(
    decoded: DecodedNotification.Birthday,
): NotificationContent {
    val title: String
    val body: String
    if (decoded.ownBirthday) {
        title = getString(Res.string.own_birthday_noti_title)
        body = getString(Res.string.own_birthday_noti_body)
    } else {
        title = getString(Res.string.friend_birthday_noti_title, decoded.birthdayUserName)
        body = getString(Res.string.friend_birthday_noti_body)
    }
    return NotificationContent(
        id = birthdayNotificationId(decoded),
        title = title,
        body = body,
        avatarUserId = decoded.birthdayUserId.ifBlank { null },
        kind = NotificationKind.SOCIAL,
    )
}

private suspend fun resolveEvent(
    decoded: DecodedNotification.Event,
): NotificationContent {
    // A member's invite names the member, not the creator
    val invited = decoded.inviterName.isNotBlank()
    val title = if (invited) {
        getString(Res.string.event_invite_noti_title, decoded.inviterName)
    } else {
        getString(Res.string.new_event_noti_title, decoded.creatorName)
    }
    val avatarUserId = if (invited) decoded.inviterId else decoded.creatorId
    return NotificationContent(
        id = eventNotificationId(decoded.eventId),
        title = title,
        body = decoded.eventTitle,
        avatarUserId = avatarUserId.ifBlank { null },
        eventId = decoded.eventId,
        kind = NotificationKind.SOCIAL,
    )
}

/**
 * A friend invites to a live game: "X invites you to Y" with the friend's own words below, else what
 * the game is about. Tapping it joins the lobby. Push and socket share it.
 */
suspend fun gameInviteNotificationContent(invite: DecodedNotification.GameInvite): NotificationContent {
    val gameId = LiveGameId.ofWireId(invite.gameId)
    return gameInviteContent(
        invite = invite,
        title = if (gameId != null) {
            getString(Res.string.live_invite_text, invite.inviterName, getString(gameId.title))
        } else {
            getString(Res.string.live_invite_unknown_text, invite.inviterName)
        },
        body = invite.message.ifBlank { getString(gameId.description) },
    )
}

/**
 * One notification per lobby, so a new invite to the same one replaces the old one.
 * Keywords: notification, id, game, invite, lobby, replace
 */
fun gameInviteNotificationId(lobbyId: String): Int =
    "game_invite:$lobbyId".hashCode().absoluteValue

private fun gameInviteContent(invite: DecodedNotification.GameInvite, title: String, body: String) = NotificationContent(
    id = gameInviteNotificationId(invite.lobbyId),
    title = title,
    body = body,
    avatarUserId = invite.inviterId.ifBlank { null },
    liveLobbyId = invite.lobbyId,
    expiresAt = invite.expiresAt?.let(Instant::fromEpochMilliseconds),
    kind = NotificationKind.SOCIAL,
)

/**
 * A new public event: "New event for your hobby X" when [tagNames] is set (named in the app
 * language), else "New event near you", each with "in {area}" for a named [areaName]; the event
 * title below. Push and socket share it.
 */
suspend fun publicEventNotificationContent(
    eventId: String,
    eventTitle: String,
    creatorId: String,
    tagNames: TagNames?,
    areaName: String?,
): NotificationContent {
    val tagName = tagNames?.nameFor(appLanguage())
    return NotificationContent(
        id = eventNotificationId(eventId),
        title = when {
            tagName != null && areaName != null -> getString(Res.string.public_event_noti_hobby_area, tagName, areaName)
            tagName != null -> getString(Res.string.public_event_noti_hobby, tagName)
            areaName != null -> getString(Res.string.public_event_noti_area, areaName)
            else -> getString(Res.string.public_event_noti_nearby)
        },
        body = eventTitle,
        avatarUserId = creatorId.ifBlank { null },
        eventId = eventId,
        kind = NotificationKind.SOCIAL,
    )
}

/** The app language for texts built outside composables; English while Koin is not up yet. */
private suspend fun appLanguage(): LanguageSetting =
    KoinPlatform.getKoinOrNull()?.getOrNull<LanguageService>()?.getAppLanguage() ?: LanguageSetting.ENGLISH

private suspend fun resolveMapSighting(
    decoded: DecodedNotification.MapSighting,
): NotificationContent = NotificationContent(
    id = mapSightingNotificationId(decoded.entryId),
    title = decoded.areaName?.let { area ->
        getString(
            when (decoded.sightingType) {
                MapSightingType.POLICE -> Res.string.map_sighting_noti_police_area
                MapSightingType.RADAR -> Res.string.map_sighting_noti_radar_area
            },
            area
        )
    } ?: getString(
        when (decoded.sightingType) {
            MapSightingType.POLICE -> Res.string.map_sighting_noti_police
            MapSightingType.RADAR -> Res.string.map_sighting_noti_radar
        }
    ),
    body = decoded.entryName,
    mapEntryId = decoded.entryId,
    expiresAt = mapSightingExpiry(decoded.sightingType),
    kind = NotificationKind.MAP_SIGHTING,
)

//One notification per entry: a new sighting replaces the older one of the same place
/**
 * One notification per event, so a second event doesn't replace the first. Every notification of
 * the same event (new, changed, reminder) shares it, so the newest replaces the older one.
 */
fun eventNotificationId(eventId: String): Int =
    "event:$eventId".hashCode().absoluteValue

private fun mapSightingNotificationId(entryId: String): Int =
    "map_sighting:$entryId".hashCode().absoluteValue

/** As long as the map highlights the sighting. The push has no last seen, so it counts from its arrival. */
private fun mapSightingExpiry(type: MapSightingType): Instant {
    val now = Clock.System.now()
    return when (type) {
        MapSightingType.POLICE -> policeActiveUntil(now)
        MapSightingType.RADAR -> radarActiveUntil(now, TimeZone.currentSystemDefault())
    }
}

/**
 * One notification per birthday user, so two birthdays on the same day (or the own birthday and a
 * friend's) don't replace each other.
 */
private fun birthdayNotificationId(decoded: DecodedNotification.Birthday): Int =
    "birthday:${decoded.birthdayUserId}".hashCode().absoluteValue

/**
 * Last-resort content for when [resolveLocalizedContent] failed or timed out: built from the raw
 * push fields only, no database lookups. Never throws. Null for wakes - the alarm service owns those.
 */
suspend fun resolveFallbackContent(decoded: DecodedNotification): NotificationContent? {
    val fallbackBody = stringOrEmpty(Res.string.notification_fallback_body)
    return when (decoded) {
        is DecodedNotification.Message -> messageFallbackContent(
            msgId = decoded.msgId,
            chatId = decoded.chatId,
            inGroupChat = decoded.inGroupChat,
            senderName = decoded.senderName,
            groupName = decoded.chatName,
            messageType = decoded.messageType,
            text = decoded.content,
            reaction = decoded.reaction,
        )
        is DecodedNotification.FriendRequest -> NotificationContent(
            id = NotificationManager.NotiIdType.FRIEND_REQUEST.baseId,
            title = decoded.requesterName.ifBlank { NOTIFICATION_FALLBACK_TITLE },
            body = fallbackBody,
            kind = NotificationKind.SOCIAL,
        )
        is DecodedNotification.System -> resolveSystem(decoded)
        is DecodedNotification.Birthday -> NotificationContent(
            id = birthdayNotificationId(decoded),
            title = decoded.birthdayUserName.ifBlank { NOTIFICATION_FALLBACK_TITLE },
            body = fallbackBody,
            kind = NotificationKind.SOCIAL,
        )
        is DecodedNotification.Wake -> null
        is DecodedNotification.Event -> NotificationContent(
            id = eventNotificationId(decoded.eventId),
            title = decoded.inviterName.ifBlank { decoded.creatorName }.ifBlank { NOTIFICATION_FALLBACK_TITLE },
            body = decoded.eventTitle.ifBlank { fallbackBody },
            eventId = decoded.eventId,
            kind = NotificationKind.SOCIAL,
        )
        is DecodedNotification.PublicEvent -> NotificationContent(
            id = eventNotificationId(decoded.eventId),
            title = decoded.creatorName.ifBlank { NOTIFICATION_FALLBACK_TITLE },
            body = decoded.eventTitle.ifBlank { fallbackBody },
            eventId = decoded.eventId,
            kind = NotificationKind.SOCIAL,
        )
        is DecodedNotification.EventReminder -> NotificationContent(
            id = eventNotificationId(decoded.eventId),
            title = decoded.eventTitle.ifBlank { NOTIFICATION_FALLBACK_TITLE },
            body = fallbackBody,
            eventId = decoded.eventId,
            kind = NotificationKind.SOCIAL,
        )
        is DecodedNotification.EventUpdate -> NotificationContent(
            id = eventNotificationId(decoded.eventId),
            title = decoded.eventTitle.ifBlank { NOTIFICATION_FALLBACK_TITLE },
            body = fallbackBody,
            eventId = decoded.eventId,
            kind = NotificationKind.SOCIAL,
        )
        is DecodedNotification.GameInvite -> gameInviteContent(
            invite = decoded,
            title = decoded.inviterName.ifBlank { NOTIFICATION_FALLBACK_TITLE },
            body = decoded.message.ifBlank { fallbackBody },
        )
        is DecodedNotification.MapSighting -> NotificationContent(
            id = mapSightingNotificationId(decoded.entryId),
            title = decoded.entryName.ifBlank { NOTIFICATION_FALLBACK_TITLE },
            body = fallbackBody,
            mapEntryId = decoded.entryId,
            expiresAt = mapSightingExpiry(decoded.sightingType),
            kind = NotificationKind.MAP_SIGHTING,
        )
    }
}

/**
 * Plain banner for a message or reaction whose normal banner failed, from fields at hand only (no
 * database lookups). Never throws. The socket and the push path share it. [text] shows for TEXT
 * messages and reactions (the emoji); every other type gets the generic body.
 */
suspend fun messageFallbackContent(
    msgId: String,
    chatId: String?,
    inGroupChat: Boolean,
    senderName: String,
    groupName: String,
    messageType: MessageType,
    text: String,
    reaction: Boolean,
): NotificationContent {
    val title = listOf(senderName, groupName)
        .filter { it.isNotBlank() }
        .joinToString(" @ ") // Same WhatsApp style as the normal title: "Sender @ Group"
        .ifBlank { NOTIFICATION_FALLBACK_TITLE }
    return NotificationContent(
        //Same id as the chat's conversation notification, so it doesn't stack a second one -
        //except for reactions, which never replace the chat's messages
        id = if (reaction || chatId == null) {
            reactionNotificationId(msgId, senderName, text)
        } else {
            chatId.hashCode().absoluteValue
        },
        title = title,
        body = text.takeIf { reaction || messageType == MessageType.TEXT }
            ?.ifBlank { null }
            ?: stringOrEmpty(Res.string.notification_fallback_body),
        chatId = chatId,
        inGroupChat = inGroupChat,
        kind = if (reaction) NotificationKind.REACTION else NotificationKind.MESSAGE,
    )
}

private suspend fun stringOrEmpty(resource: StringResource): String =
    runCatching { getString(resource) }.getOrDefault("")
