package org.lerchenflo.schneaggchatv3mp.utilities.notifications

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.app.AppLifecycleManager
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.login.domain.AuthRepository

class IosPushDelegateBridge {

    fun onTokenReceived(hexToken: String) {
        IosPushTokenStore.saveToken(hexToken)
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                if (SessionCache.authState.value is SessionCache.AuthState.LoggedIn) {
                    KoinPlatform.getKoin().get<AuthRepository>().setNotificationToken(hexToken)
                }
            }
        }
    }

    fun onForegroundPayload(data: Map<String, String>) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val prefs = KoinPlatform.getKoin().get<Preferencemanager>()
                if (SessionCache.loginIfValid(tokens = prefs.getTokens(), developer = false)) {
                    val messageRepository = KoinPlatform.getKoin().get<MessageRepository>()
                    // A foreground push never reaches the NSE queue, so upsert directly here
                    // before the sync below - mirrors AppFirebaseMessagingService on Android.
                    (PayloadDecoder.decode(data) as? DecodedNotification.Message)?.let {
                        messageRepository.applyPushMessage(it)
                    }
                    messageRepository.syncMessages()
                }
            }
        }
    }

    /**
     * Applies every message queued by the Notification Service Extension while the app was not
     * running Kotlin (background/killed push), then clears the queue. Call on app activation
     * (cold start and foreground) so a background push is visible the moment the chat opens.
     */
    fun drainPendingPushMessages() {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val prefs = KoinPlatform.getKoin().get<Preferencemanager>()
                if (SessionCache.loginIfValid(tokens = prefs.getTokens(), developer = false)) {
                    val messageRepository = KoinPlatform.getKoin().get<MessageRepository>()
                    SharedNotificationDefaults.takePendingPushMessages().forEach { raw ->
                        (PayloadDecoder.decode(raw) as? DecodedNotification.Message)?.let {
                            messageRepository.applyPushMessage(it)
                        }
                    }
                }
            }
        }
    }

    fun onNotificationTap(data: Map<String, String>) {
        // Extract chat info from the push payload for deep-navigation, reusing the same
        // decoder + chat-target logic the Android FCM service uses.
        val decoded = PayloadDecoder.decode(data)
        val message = decoded as? DecodedNotification.Message

        AppLifecycleManager.notifyNotificationOpened(
            chatId = message?.chatId,
            mapEntryId = (decoded as? DecodedNotification.MapSighting)?.entryId,
            eventId = when (decoded) {
                is DecodedNotification.Event -> decoded.eventId
                is DecodedNotification.PublicEvent -> decoded.eventId
                is DecodedNotification.EventReminder -> decoded.eventId
                is DecodedNotification.EventUpdate -> decoded.eventId
                else -> null
            },
            liveLobbyId = (decoded as? DecodedNotification.GameInvite)?.lobbyId,
        )
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val prefs = KoinPlatform.getKoin().get<Preferencemanager>()
                if (SessionCache.loginIfValid(tokens = prefs.getTokens(), developer = false)) {
                    KoinPlatform.getKoin().get<DataSyncCoordinator>().dataSync(reason = "iosNotificationTap")
                }
            }
        }
    }
}
