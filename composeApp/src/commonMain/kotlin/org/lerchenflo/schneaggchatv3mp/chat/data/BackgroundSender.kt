package org.lerchenflo.schneaggchatv3mp.chat.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.AppInfoRepository
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.chat.data.local.MessageLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.OfflineQueue
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository

/**
 * Sends the waiting messages and the waiting changes of the offline queue while the app is in the
 * background or closed. Shared by Android and iOS, only what starts it (and when) is platform code.
 * The process can be a new one, so the session is restored first.
 */
class BackgroundSender(
    private val messageRepository: MessageRepository,
    messageLocalDataSource: MessageLocalDataSource,
    private val offlineQueue: OfflineQueue,
    private val appInfoRepository: AppInfoRepository,
    private val settingsRepository: SettingsRepository,
    private val preferencemanager: Preferencemanager,
    private val logger: Logger,
) {

    /** True as long as a background job is needed. */
    val hasWaitingChanges: Flow<Boolean> = combine(
        messageLocalDataSource.hasUnsentMessagesFlow(),
        offlineQueue.waitingActions.map { it.isNotEmpty() },
    ) { messagesWait, actionsWait -> messagesWait || actionsWait }

    suspend fun sendWaitingChanges() {
        val ownId = restoreOwnId() ?: return
        // Also updates the online state, which a token refresh needs after the app was offline
        if (!appInfoRepository.testServer(settingsRepository.getServerUrl())) return

        // Only logged: nobody is looking at the app, so there is no popup for a rejected message
        messageRepository.sendOfflineMessages(ownId, waitForFiles = true) { error ->
            logger.logWarning("Waiting message rejected while sending in the background: $error")
        }
        // A refused change is kept by the queue and shown the next time the app is open
        offlineQueue.sendWaiting()
    }

    /** Null without a valid session. */
    private suspend fun restoreOwnId(): String? {
        if (!SessionCache.isLoggedIn()) {
            SessionCache.loginIfValid(tokens = preferencemanager.getTokens())
        }
        return SessionCache.requireLoggedIn()?.userId
    }
}
