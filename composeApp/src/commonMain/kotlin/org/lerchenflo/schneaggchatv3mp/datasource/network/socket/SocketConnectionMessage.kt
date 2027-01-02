package org.lerchenflo.schneaggchatv3mp.datasource.network.socket

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.getString
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.chat.data.ChatResponseWriter
import org.lerchenflo.schneaggchatv3mp.chat.data.MessageHandler
import org.lerchenflo.schneaggchatv3mp.chat.data.UserResponseWriter
import org.lerchenflo.schneaggchatv3mp.chat.data.local.ChatLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.UserLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.notifyNewReactions
import org.lerchenflo.schneaggchatv3mp.chat.data.showMessageNotification
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.loadsWithoutTap
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.local.ChatExtensionLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.dto.toChatExtension
import org.lerchenflo.schneaggchatv3mp.datasource.network.AppJson
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatExtensionResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.ChatResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.EventResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MapEntryResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.MessageResponse
import org.lerchenflo.schneaggchatv3mp.datasource.network.dto.UserResponse
import org.lerchenflo.schneaggchatv3mp.events.data.local.EventLocalDataSource
import org.lerchenflo.schneaggchatv3mp.events.data.remote.dto.toEvent
import org.lerchenflo.schneaggchatv3mp.events.domain.EventUpdateChange
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.local.MapLocalDataSource
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.remote.dto.toMapEntry
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.userIdentityNameText
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.DecodedNotification
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NotificationContent
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NotificationKind
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NotificationManager
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NotificationManager.NotiId
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.NotificationManager.NotiIdType
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.eventFallbackNotificationContent
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.eventNotificationId
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.eventReminderNotificationContent
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.eventUpdateNotificationContent
import org.lerchenflo.schneaggchatv3mp.utilities.notifications.publicEventNotificationContent
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.event_invite_noti_title
import schneaggchatv3mp.composeapp.generated.resources.new_event_noti_title
import schneaggchatv3mp.composeapp.generated.resources.new_friend_accepted_noti
import schneaggchatv3mp.composeapp.generated.resources.new_friend_accepted_noti_body
import schneaggchatv3mp.composeapp.generated.resources.new_friend_request_noti
import schneaggchatv3mp.composeapp.generated.resources.new_friend_request_noti_body
import kotlin.time.Duration.Companion.seconds

@Serializable()
sealed interface SocketConnectionMessage {

    /** One message row. [deleted]: the row is the tombstone; merged like every row (higher version wins). */
    @Serializable
    @SerialName("messagechange")
    data class MessageChange(
        val message: MessageResponse,
        val newMessage: Boolean = false,
        val deleted: Boolean = false,
    ) : SocketConnectionMessage

    /** Many changed rows at once (read receipts, tombstones of a deleted account). No alert, no ack. */
    @Serializable
    @SerialName("messageschange")
    data class MessagesChange(val messages: List<MessageResponse> = emptyList()) : SocketConnectionMessage

    @Serializable
    @SerialName("userchange")
    data class UserChange(val user: UserResponse, val deleted: Boolean) : SocketConnectionMessage

    /**
     * A chat of mine changed ([chat] built for me: own mute). [deleted]: gone for everyone.
     * [left]: I left or was removed, the chat itself still exists (keep it read-only).
     */
    @Serializable
    @SerialName("chatchange")
    data class ChatChange(val chat: ChatResponse, val deleted: Boolean = false, val left: Boolean = false) : SocketConnectionMessage

    @Serializable
    @SerialName("friendrequest")
    data class FriendRequest(
        val requestingUser: String,
        val accepted: Boolean
    ) : SocketConnectionMessage

    @Serializable
    @SerialName("mapchange")
    data class MapChange(
        val mapEntry: MapEntryResponse,
        val newEntry: Boolean,
        val deleted: Boolean,
    ) : SocketConnectionMessage

    /** Any write to a chat extension or one of its items; carries the whole extension. */
    @Serializable
    @SerialName("chatextensionchange")
    data class ChatExtensionChange(
        val extension: ChatExtensionResponse,
        val deleted: Boolean,
    ) : SocketConnectionMessage

    @Serializable
    @SerialName("eventchange")
    data class EventChange(
        val event: EventResponse,
        val newEntry: Boolean,
        val deleted: Boolean,
        /** The group member who invited this user (only on that user's newEntry frame), else null. */
        val inviterId: String? = null,
    ) : SocketConnectionMessage

    /**
     * A new public event: socket twin of the `public_event` push. [tagId] when it fits one of the
     * user's hobbies, [areaName] when it lies in a named notification area. Carries the whole
     * event, since the receiver is usually no friend of the creator.
     */
    @Serializable
    @SerialName("publicevent")
    data class PublicEvent(
        val event: EventResponse,
        val tagId: String? = null,
        val areaName: String? = null,
    ) : SocketConnectionMessage

    /**
     * A reminder before an event the user is going to; with [signupDeadline] one for someone without a
     * final answer that sign-up ends then. The event data itself comes with [EventChange].
     */
    @Serializable
    @SerialName("eventreminder")
    data class EventReminder(
        val eventId: String = "",
        val eventTitle: String = "",
        val startDate: Long = 0L,
        val leadMinutes: Int = 0,
        val signupDeadline: Long? = null,
    ) : SocketConnectionMessage

    /** What to tell the user about a changed or cancelled event. The event data itself comes with [EventChange]. */
    @Serializable
    @SerialName("eventupdatealert")
    data class EventUpdateAlert(
        val eventId: String = "",
        val eventTitle: String = "",
        val changes: List<String> = emptyList(),
        val startDate: Long = 0L,
        val actorId: String = "",
    ) : SocketConnectionMessage

    /** Socket twin of the `game_invite` push: a friend invites to a live online game. */
    @Serializable
    @SerialName("gameinvite")
    data class GameInvite(
        val lobbyId: String = "",
        val gameId: String = "",
        val inviterId: String = "",
        val inviterName: String = "",
        val message: String = "",
        val expiresAt: Long? = null,
    ) : SocketConnectionMessage

    /**
     * OUTBOUND (client -> server): our own current location. Only lat/long are mandatory.
     * [altitude]/[batteryLevel] are sent whenever location sharing is on at all; [speed]/
     * [heading] are more revealing live driving telemetry, only sent when "Advanced location
     * sharing" is enabled.
     */
    /** OUTBOUND: confirms a new [MessageChange] arrived, so the server drops its held push
     * fallback for it. The server only waits for this from clients announcing it in the
     * handshake (see SocketConnectionManager.ACK_SUPPORT_HEADER). */
    @Serializable
    @SerialName("messageack")
    data class MessageAck(val messageId: String) : SocketConnectionMessage

    @Serializable
    @SerialName("locationupdate")
    data class LocationUpdate(
        val lat: Double,
        val long: Double,
        val speed: Double? = null,
        val heading: Double? = null,
        val altitude: Double? = null,
        val batteryLevel: Int? = null,
    ) : SocketConnectionMessage

    /** INBOUND: a single friend's live location, pushed when that friend moves. Position only -
     * the snail trail no longer rides along here, it grows via [SnailTrailPointAdded]. */
    @Serializable
    @SerialName("friendlocationchange")
    data class FriendLocationChange(val friend: FriendLocationPayload) : SocketConnectionMessage

    /** INBOUND: all friends' current locations, pushed once when we connect (initial load). */
    @Serializable
    @SerialName("friendlocationssnapshot")
    data class FriendLocationsSnapshot(val friends: List<FriendLocationSnapshotEntry>) : SocketConnectionMessage

    /** INBOUND: one new snail-trail point for a friend (~once/minute). Append-only - never
     * replaces the existing trail. */
    @Serializable
    @SerialName("snailtrailpointadded")
    data class SnailTrailPointAdded(val userId: String, val point: SnailTrailPointPayload) : SocketConnectionMessage

    /** INBOUND: a single friend's live online/offline change, pushed on connect/disconnect. */
    @Serializable
    @SerialName("friendonlinestatuschange")
    data class FriendOnlineStatusChange(val userId: String, val online: Boolean) : SocketConnectionMessage

    /** INBOUND: all currently-online friends, pushed once when we connect (initial load). */
    @Serializable
    @SerialName("friendonlinestatussnapshot")
    data class FriendOnlineStatusSnapshot(val onlineFriendIds: List<String> = emptyList()) : SocketConnectionMessage

    /** INBOUND: the tag catalog changed on the server, broadcast to everyone. Null [newVersion]: always pull. */
    @Serializable
    @SerialName("tagcatalogchange")
    data class TagCatalogChange(val newVersion: Long? = null) : SocketConnectionMessage
}

/** Wire shape of a friend's live location, pushed over the WebSocket. */
@Serializable
data class FriendLocationPayload(
    val userId: String,
    val coordinates: LatLong,
    val locationTime: Long,
    val speed: Double? = null,
    val heading: Double? = null,
    val altitude: Double? = null,
    val batteryLevel: Int? = null,
    val distanceTraveled24h: Double? = null,
)

@Serializable
data class SnailTrailPointPayload(
    val coordinates: LatLong,
    val locationTime: Long,
    val speed: Double? = null,
    val heading: Double? = null,
)

/** One friend's entry in a `FriendLocationsSnapshot` - their position plus the trail the server
 * currently retains for them (seed data only; further points arrive via [SocketConnectionMessage.SnailTrailPointAdded]). */
@Serializable
data class FriendLocationSnapshotEntry(
    val position: FriendLocationPayload,
    val snailTrail: List<SnailTrailPointPayload> = emptyList(),
)


private suspend fun showGameInvite(message: SocketConnectionMessage.GameInvite) = NotificationManager.showGameInvite(
    DecodedNotification.GameInvite(
        lobbyId = message.lobbyId,
        gameId = message.gameId,
        inviterId = message.inviterId,
        inviterName = message.inviterName,
        message = message.message,
        expiresAt = message.expiresAt,
    )
)

suspend fun handleSocketConnectionMessage(ownId: String, message: String) {

    //println("handling socket connection message: $message")

    val dataSyncCoordinator = KoinPlatform.getKoin().get<DataSyncCoordinator>()
    val userLocalDataSource = KoinPlatform.getKoin().get<UserLocalDataSource>()
    val chatLocalDataSource = KoinPlatform.getKoin().get<ChatLocalDataSource>()
    val mapLocalDataSource = KoinPlatform.getKoin().get<MapLocalDataSource>()
    val chatExtensionLocalDataSource = KoinPlatform.getKoin().get<ChatExtensionLocalDataSource>()
    val eventLocalDataSource = KoinPlatform.getKoin().get<EventLocalDataSource>()
    val userRepository = KoinPlatform.getKoin().get<UserRepository>()
    val messageRepository = KoinPlatform.getKoin().get<MessageRepository>()
    val messageHandler = KoinPlatform.getKoin().get<MessageHandler>()
    val applicationScope = KoinPlatform.getKoin().get<ApplicationScope>()

    try {
        val socketMessage = AppJson.instance.decodeFromString<SocketConnectionMessage>(message)

        when (socketMessage) {

            //A message got updated (a deleted one arrives as its tombstone row)
            is SocketConnectionMessage.MessageChange -> {
                val messageId = socketMessage.message.messageId
                // Null: the chat is still unknown after a chat sync, the row was dropped. No ack,
                // so the server pushes it and the push shows the banner.
                val result = messageHandler.applySocket(socketMessage.message, ownId) ?: return
                if (!socketMessage.deleted) {
                    val message = result.message
                    // SYSTEM messages are server-authored event lines (group renamed, member
                    // added, wake sent, ...) - never worth a notification banner or a media fetch.
                    val newUserMessage = socketMessage.newMessage && message.msgType != MessageType.SYSTEM

                    if (newUserMessage) showMessageNotification(message, chatLocalDataSource, applicationScope)

                    // Stored and notified (or the seen-check scheduled) - tell the server, so it
                    // drops the push it holds back for this message. No ack means it pushes after a
                    // few seconds. Sent before the media download, which can take longer than that.
                    if (socketMessage.newMessage) {
                        val ack = SocketConnectionMessage.MessageAck(messageId)
                        KoinPlatform.getKoin().get<SocketConnectionManager>()
                            .sendMessage(AppJson.instance.encodeToString<SocketConnectionMessage>(ack))
                    }

                    // Sent from another own device: a server may send it without newMessage
                    val newFromOtherOwnDevice = message.myMessage && result.previous == null && message.version == message.createdVersion
                    if ((newUserMessage || newFromOtherOwnDevice || result.isKeptPictureToLoad) && message.loadsWithoutTap()) {
                        when (message.msgType) {
                            MessageType.IMAGE -> messageRepository.getPicturesForMessageIds(listOf(messageId))
                            MessageType.AUDIO -> messageRepository.getAudiosForMessageIds(listOf(messageId))
                            // Not waited for: the next socket messages would wait minutes for a large file
                            MessageType.FILE -> applicationScope.launch { messageRepository.getFilesForMessageIds(listOf(messageId)) }
                            else -> Unit
                        }
                    }

                    // A reaction arrives as a plain update of the message. While we are connected
                    // the server sends no push for it, so the notification has to come from here.
                    val previous = result.previous
                    if (!socketMessage.newMessage && result.applied && previous != null) {
                        notifyNewReactions(ownId, messageId, before = previous, after = message, chatLocalDataSource, applicationScope)
                    }
                }
            }

            is SocketConnectionMessage.UserChange -> {
                println("Recieved socket connection update: Userchange")

                val userResponseWriter = KoinPlatform.getKoin().get<UserResponseWriter>()
                if (socketMessage.deleted) {
                    userResponseWriter.delete(socketMessage.user.id)
                } else if (userResponseWriter.write(socketMessage.user)) {
                    userRepository.getProfilePicturesForUserIds(listOf(socketMessage.user.id))
                }
            }

            //Read receipts, tombstones and kept view-once pictures in bulk, merged like every row
            is SocketConnectionMessage.MessagesChange -> {
                val kept = messageHandler.applySocketBatch(socketMessage.messages, ownId).filter { it.isKeptPictureToLoad }
                if (kept.isNotEmpty()) messageRepository.getPicturesForMessageIds(kept.mapNotNull { it.message.id })
            }

            //A chat of mine changed, was left (stays read-only) or deleted
            is SocketConnectionMessage.ChatChange -> {
                val chatResponseWriter = KoinPlatform.getKoin().get<ChatResponseWriter>()
                val chatId = socketMessage.chat.id
                when {
                    socketMessage.deleted -> chatResponseWriter.delete(chatId)
                    socketMessage.left -> chatResponseWriter.markLeft(chatId)
                    else -> chatResponseWriter.writeAndLoad(socketMessage.chat, ownId)
                }
            }

            //Friend request was sent
            is SocketConnectionMessage.FriendRequest -> {
                //Notify before the sync: it can be slow or fail, and the notification must not wait for it
                val requesterName = notificationNameOf(socketMessage.requestingUser)
                if (socketMessage.accepted) {
                    NotificationManager.showNotification(
                        titletext = getString(Res.string.new_friend_accepted_noti),
                        bodytext = getString(
                            Res.string.new_friend_accepted_noti_body,
                            requesterName
                        ),
                        notiId = NotiId.Integ(NotiIdType.FRIEND_REQUEST.baseId),
                        avatarUserId = socketMessage.requestingUser,
                        kind = NotificationKind.SOCIAL,
                    )
                } else {
                    NotificationManager.showNotification(
                        titletext = getString(Res.string.new_friend_request_noti, requesterName),
                        bodytext = getString(Res.string.new_friend_request_noti_body, requesterName),
                        notiId = NotiId.Integ(NotiIdType.FRIEND_REQUEST.baseId),
                        avatarUserId = socketMessage.requestingUser,
                        kind = NotificationKind.SOCIAL,
                    )
                }
                dataSyncCoordinator.dataSync(reason = "socketFriendRequest")
            }

            is SocketConnectionMessage.MapChange -> {
                if (socketMessage.deleted) {
                    mapLocalDataSource.deleteMapEntry(socketMessage.mapEntry.id)
                } else {
                    mapLocalDataSource.upsertIfNewer(socketMessage.mapEntry.toMapEntry())
                }
            }

            is SocketConnectionMessage.ChatExtensionChange -> {
                if (socketMessage.deleted) {
                    chatExtensionLocalDataSource.deleteExtension(socketMessage.extension.id)
                } else {
                    chatExtensionLocalDataSource.upsertExtension(socketMessage.extension.toChatExtension())
                }
            }

            is SocketConnectionMessage.EventChange -> {
                if (socketMessage.deleted) {
                    eventLocalDataSource.deleteEvent(socketMessage.event.id)
                } else {
                    eventLocalDataSource.upsertEvent(socketMessage.event.toEvent())

                    // The creator's own devices get the new event too, but no "X created an event" notification
                    if (socketMessage.newEntry && socketMessage.event.creatorId != ownId) {
                        val content = try {
                            // A member's invite names the member, like the offline push
                            val inviterId = socketMessage.inviterId?.takeIf { it.isNotBlank() }
                            val namedUserId = inviterId ?: socketMessage.event.creatorId
                            val name = notificationNameOf(namedUserId)
                            NotificationContent(
                                id = eventNotificationId(socketMessage.event.id),
                                title = if (inviterId != null) {
                                    getString(Res.string.event_invite_noti_title, name)
                                } else {
                                    getString(Res.string.new_event_noti_title, name)
                                },
                                body = socketMessage.event.title,
                                avatarUserId = namedUserId,
                                eventId = socketMessage.event.id,
                                kind = NotificationKind.SOCIAL,
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            eventFallbackNotificationContent(socketMessage.event.id, socketMessage.event.title)
                        }
                        NotificationManager.showNotification(content)
                    }
                }
            }

            is SocketConnectionMessage.PublicEvent -> {
                val event = socketMessage.event
                eventLocalDataSource.upsertEvent(event.toEvent())
                val content = try {
                    // The socket names no tag: its names come from the synced catalog
                    val tagNames = socketMessage.tagId?.let { tagId ->
                        KoinPlatform.getKoin().get<TagRepository>().getAllTagsFlow().first().firstOrNull { it.id == tagId }?.names
                    }
                    publicEventNotificationContent(event.id, event.title, event.creatorId, tagNames, socketMessage.areaName?.ifBlank { null })
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    eventFallbackNotificationContent(event.id, event.title)
                }
                NotificationManager.showNotification(content)
            }

            // Building the text can fail (resources); the plain fallback still tells the user
            is SocketConnectionMessage.EventReminder -> {
                val content = try {
                    eventReminderNotificationContent(
                        eventId = socketMessage.eventId,
                        eventTitle = socketMessage.eventTitle,
                        leadMinutes = socketMessage.leadMinutes,
                        startDate = socketMessage.startDate,
                        signupDeadline = socketMessage.signupDeadline,
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    eventFallbackNotificationContent(socketMessage.eventId, socketMessage.eventTitle)
                }
                NotificationManager.showNotification(content)
            }

            is SocketConnectionMessage.EventUpdateAlert -> {
                val content = try {
                    eventUpdateNotificationContent(
                        eventId = socketMessage.eventId,
                        eventTitle = socketMessage.eventTitle,
                        changes = EventUpdateChange.parse(socketMessage.changes),
                        startDate = socketMessage.startDate,
                        actorName = notificationNameOf(socketMessage.actorId),
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    eventFallbackNotificationContent(socketMessage.eventId, socketMessage.eventTitle)
                }
                NotificationManager.showNotification(content)
            }

            is SocketConnectionMessage.GameInvite -> showGameInvite(socketMessage)

            //A friend's location changed (live push) - position only, trail is untouched here
            is SocketConnectionMessage.FriendLocationChange -> {
                userLocalDataSource.updateFriendLocation(socketMessage.friend)
            }

            //Initial snapshot of all friends' locations + their current trail, pushed once on connect
            is SocketConnectionMessage.FriendLocationsSnapshot -> {
                userLocalDataSource.updateFriendLocations(socketMessage.friends)
            }

            //One new point appended to a friend's snail trail (~once/minute)
            is SocketConnectionMessage.SnailTrailPointAdded -> {
                userLocalDataSource.appendSnailTrailPoint(socketMessage.userId, socketMessage.point)
            }

            //A friend connected or disconnected (live push)
            is SocketConnectionMessage.FriendOnlineStatusChange -> {
                userLocalDataSource.setFriendOnline(socketMessage.userId, socketMessage.online)
                if (!socketMessage.online) {
                    //Best-effort local lastSeen, corrected later by the server's authoritative value via dataSync
                    userLocalDataSource.updateUserLastSeenNow(socketMessage.userId)
                }
            }

            //Initial snapshot of all currently-online friends, pushed once on connect
            is SocketConnectionMessage.FriendOnlineStatusSnapshot -> {
                userLocalDataSource.setOnlineFriendIds(socketMessage.onlineFriendIds.toSet())
            }

            // In the app scope: a slow catalog pull must not hold up the socket messages behind it
            is SocketConnectionMessage.TagCatalogChange -> {
                val tagRepository = KoinPlatform.getKoin().get<TagRepository>()
                KoinPlatform.getKoin().get<ApplicationScope>().launch {
                    try {
                        val newVersion = socketMessage.newVersion
                        if (newVersion != null) tagRepository.syncCatalogIfOutdated(newVersion)
                        else tagRepository.syncCatalog()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        logSocketError("Tag catalog sync after a catalog change failed", e)
                    }
                }
            }

            //Outbound-only - we send these ourselves, the server never echoes them back
            is SocketConnectionMessage.LocationUpdate -> Unit
            is SocketConnectionMessage.MessageAck -> Unit

        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        e.printStackTrace()
        logSocketError("Handling a socket message failed", e)
    }
}

/** Socket problems go to the app log too, not only to the console. Never throws. */
internal suspend fun logSocketError(message: String, e: Throwable) {
    runCatching {
        KoinPlatform.getKoin().get<Logger>().logError("[Socket] $message: ${e::class.simpleName}: ${e.message}")
    }
}

// A notification waits at most this long for a name lookup; after that an outdated stored name
// (or "Unknown user") shows, and the lookup finishes in the background
private val NOTIFICATION_NAME_TIMEOUT = 3.seconds

/**
 * The shown name of [userId] for a notification: the own nickname for them, else their name. A user
 * this device does not know (or only knows from more than a day ago) is looked up first, for at
 * most [NOTIFICATION_NAME_TIMEOUT].
 */
internal suspend fun notificationNameOf(userId: String): String =
    userIdentityNameText()(
        KoinPlatform.getKoin().get<UserIdentityRepository>().getUser(userId, maxWait = NOTIFICATION_NAME_TIMEOUT).name
    )
