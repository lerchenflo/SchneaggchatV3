package org.lerchenflo.schneaggchatv3mp.utilities.notifications

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionManager
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionState
import platform.UIKit.UIApplication
import platform.UIKit.unregisterForRemoteNotifications
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.time.Instant

/** Field of the `game_invite` push that names the lobby. */
private const val LOBBY_ID_FIELD = "lobbyId"

/** `ExpiringNotifications.expiresAtKey` on the Swift side, in seconds. */
private const val EXPIRES_AT_FIELD = "expiresAt"

class IosNotifier(private val permissionManager: PermissionManager) : Notifier {

    override suspend fun getToken(): String? = IosPushTokenStore.getToken()

    override suspend fun removeToken() {
        IosPushTokenStore.clearToken()
        //UIKit is main-thread only; a logout calls this from the app-wide (IO) scope
        withContext(Dispatchers.Main) {
            UIApplication.sharedApplication.unregisterForRemoteNotifications()
        }
    }

    override suspend fun hasPermission(): Boolean =
        permissionManager.checkNotificationPermission() == PermissionState.GRANTED

    override fun showLocalNotification(content: NotificationContent) {
        val unc = UNUserNotificationCenter.currentNotificationCenter()
        val notifContent = UNMutableNotificationContent().apply {
            setTitle(content.title)
            setBody(content.body)
            setSound(UNNotificationSound.defaultSound())
            content.liveLobbyId?.let { setUserInfo(gameInviteUserInfo(it, content.expiresAt)) }
        }
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = content.id.toString(),
            content = notifContent,
            trigger = null,
        )
        unc.addNotificationRequest(request) { error ->
            if (error != null) println("[Notifier.ios] addNotificationRequest error: ${error.localizedDescription}")
        }
    }

    /**
     * What a tap ([IosPushDelegateBridge.onNotificationTap]) and the removal of outdated notifications
     * read, with the field names of the push.
     * Keywords: ios, notification, user info, game, invite, lobby, tap, expiry
     */
    private fun gameInviteUserInfo(lobbyId: String, expiresAt: Instant?): Map<Any?, *> = buildMap<Any?, Any> {
        put("_class", "game_invite")
        put(LOBBY_ID_FIELD, lobbyId)
        expiresAt?.let { put(EXPIRES_AT_FIELD, it.toEpochMilliseconds() / 1000.0) }
    }

    // A push has an identifier only the server knows, so the invite is found by its lobby
    override fun cancelGameInvite(lobbyId: String) {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.getDeliveredNotificationsWithCompletionHandler { delivered ->
            val identifiers = delivered.orEmpty()
                .filterIsInstance<UNNotification>()
                .map { it.request }
                .filter { it.content.userInfo[LOBBY_ID_FIELD] == lobbyId }
                .map { it.identifier }
            if (identifiers.isNotEmpty()) center.removeDeliveredNotificationsWithIdentifiers(identifiers)
        }
    }

    override fun cancelNotification(id: Int) {
        val ids = listOf(id.toString())
        UNUserNotificationCenter.currentNotificationCenter()
            .removeDeliveredNotificationsWithIdentifiers(ids)
        UNUserNotificationCenter.currentNotificationCenter()
            .removePendingNotificationRequestsWithIdentifiers(ids)
    }

    override fun cancelNotifications(ids: List<Int>) {
        val strIds = ids.map { it.toString() }
        UNUserNotificationCenter.currentNotificationCenter()
            .removeDeliveredNotificationsWithIdentifiers(strIds)
        UNUserNotificationCenter.currentNotificationCenter()
            .removePendingNotificationRequestsWithIdentifiers(strIds)
    }

    override fun cancelAllNotifications() {
        UNUserNotificationCenter.currentNotificationCenter().removeAllDeliveredNotifications()
        UNUserNotificationCenter.currentNotificationCenter().removeAllPendingNotificationRequests()
    }

    override fun cancelMessageNotifications(ids: List<Int>) {
        // APNs delivers notifications with server-assigned identifiers unknown to the client.
        // Per-id cancellation cannot match them, so wipe all delivered notifications.
        UNUserNotificationCenter.currentNotificationCenter().removeAllDeliveredNotifications()
        UNUserNotificationCenter.currentNotificationCenter().removeAllPendingNotificationRequests()
    }
}
