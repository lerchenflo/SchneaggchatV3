package org.lerchenflo.schneaggchatv3mp.chat.data

import kotlinx.coroutines.flow.Flow
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.AppInfoRepository
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.chat.data.local.MessageLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository

/**
 * Sends the waiting messages while the app is in the background or closed. Shared by Android and iOS,
 * only what starts it (and when) is platform code.
 * The process can be a new one, so the session is restored first.
 */
class BackgroundMessageSender(
    private val messageRepository: MessageRepository,
    messageLocalDataSource: MessageLocalDataSource,
    private val appInfoRepository: AppInfoRepository,
    private val settingsRepository: SettingsRepository,
    private val preferencemanager: Preferencemanager,
    private val logger: Logger,
) {

    /** True as long as a background job is needed. */
    val hasWaitingMessages: Flow<Boolean> = messageLocalDataSource.hasUnsentMessagesFlow()

    suspend fun sendWaitingMessages() {
        val ownId = restoreOwnId() ?: return
        // Also updates the online state, which a token refresh needs after the app was offline
        if (!appInfoRepository.testServer(settingsRepository.getServerUrl())) return

        // Only logged: nobody is looking at the app, so there is no popup for a rejected message
        messageRepository.sendOfflineMessages(ownId) { error ->
            logger.logWarning("Waiting message rejected while sending in the background: $error")
        }
    }

    /** Null without a valid session. */
    private suspend fun restoreOwnId(): String? {
        if (!SessionCache.isLoggedIn()) {
            SessionCache.loginIfValid(tokens = preferencemanager.getTokens())
        }
        return SessionCache.requireLoggedIn()?.userId
    }
}
