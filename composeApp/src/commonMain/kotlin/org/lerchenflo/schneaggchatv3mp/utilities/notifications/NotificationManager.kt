package org.lerchenflo.schneaggchatv3mp.utilities.notifications

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import kotlin.math.absoluteValue

object NotificationManager {

    private var initialized = false

    fun initialize() {
        if (initialized) return
        initialized = true
        //println("NotificationManager initialized")
    }

    sealed interface NotiId {
        val asInt: Int

        data class Integ(val value: Int) : NotiId {
            override val asInt: Int get() = value
        }

        data class HexString(val value: String) : NotiId {
            override val asInt: Int get() = value.hashCode().absoluteValue
        }
    }

    enum class NotiIdType(val baseId: Int) {
        SERVERMESSAGE(2),
        FRIEND_REQUEST(3),
        GENERIC_MESSAGES(7), //6 is the Android chat summary (CHAT_SUMMARY_ID in AndroidNotifier)
    }

    /** [avatarUserId]: user whose profile picture the notification shows, if any. */
    fun showNotification(
        titletext: String,
        bodytext: String,
        notiId: NotiId,
        avatarUserId: String? = null,
        kind: NotificationKind = NotificationKind.GENERAL,
    ) {
        notifier().showLocalNotification(NotificationContent(notiId.asInt, titletext, bodytext, avatarUserId = avatarUserId, kind = kind))
    }

    fun showNotification(content: NotificationContent) {
        notifier().showLocalNotification(content)
    }

    fun showNotification(message: Message, senderName: String, inGroupChat: Boolean, groupName: String? = null) {
        runBlocking {
            notifier().showLocalNotification(message.toNotificationContent(senderName, inGroupChat, groupName))
        }
    }

    /** An invite that came over a socket instead of as a push. */
    suspend fun showGameInvite(invite: DecodedNotification.GameInvite) {
        val content = try {
            gameInviteNotificationContent(invite)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            resolveFallbackContent(invite)
        }
        content?.let { showNotification(it) }
    }

    /**
     * Removes the notification of an invite to [lobbyId] that was answered or is over.
     * Keywords: remove, notification, game, invite, lobby, joined, closed
     */
    fun removeGameInvite(lobbyId: String) = notifier().cancelGameInvite(lobbyId)

    fun removeNotification(notiId: Int? = null) {
        if (notiId == null) {
            NotiIdType.entries.forEach { notifier().cancelNotification(it.baseId) }
        } else {
            notifier().cancelNotification(notiId)
        }
    }

    fun removeNotifications(ids: List<Int>) {
        notifier().cancelNotifications(ids)
    }

    fun removeAllNotifications() {
        notifier().cancelAllNotifications()
    }

    fun removeMessageNotifications(ids: List<Int>) {
        notifier().cancelMessageNotifications(ids)
    }

    /** Removes everything shown for this chat - messages and reactions. See [Notifier.cancelChatNotifications]. */
    fun removeChatNotifications(chatId: String) {
        notifier().cancelChatNotifications(chatId)
    }

    suspend fun getToken(): String = notifier().getToken() ?: ""

    suspend fun removeToken() {
        notifier().removeToken()
    }

    private fun notifier(): Notifier = KoinPlatform.getKoin().get()
}
