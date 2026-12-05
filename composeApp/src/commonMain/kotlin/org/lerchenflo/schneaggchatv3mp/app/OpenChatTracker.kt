package org.lerchenflo.schneaggchatv3mp.app

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Duration.Companion.milliseconds

/**
 * Tracks which chat is currently visible on screen so code outside the UI (e.g. the socket
 * message handler) can decide whether to show a notification for an incoming message.
 * Set/cleared by the chat screen; everything else only reads it.
 */
object OpenChatTracker {

    /**
     * How long a message has to stay on screen in the open chat before its notification is
     * suppressed. Leaving the app (home swipe, app switch) keeps the activity RESUMED until the
     * gesture finishes, so a message landing in that window used to be silenced although the user
     * never saw it. [isSeenAfterConfirmDelay] waits this long and then re-checks [isSeen].
     */
    val SEEN_CONFIRM_DELAY = 1500.milliseconds

    /**
     * How long the open chat waits before it marks new messages read, then re-checks [isSeen].
     * Shorter than [SEEN_CONFIRM_DELAY] (user, 2026-12-05): read marks show fast, while the
     * notification of a message during a home swipe is still not silenced.
     */
    val AUTO_READ_DELAY = 500.milliseconds

    data class OpenChat(val chatId: String)

    private val _current = MutableStateFlow<OpenChat?>(null)
    val current = _current.asStateFlow()

    fun onChatOpened(chatId: String) {
        _current.value = OpenChat(chatId)
    }

    /** Only clears if this chat is still the visible one (guards against open/close race when switching chats). */
    fun onChatClosed(chatId: String) {
        if (_current.value?.chatId == chatId) {
            _current.value = null
        }
    }

    fun isChatOpen(chatId: String): Boolean {
        return _current.value?.chatId == chatId
    }

    /** The chat is on screen right now: open and the app in the foreground. */
    fun isSeen(chatId: String): Boolean {
        return AppLifecycleManager.isAppInForeground && isChatOpen(chatId)
    }

    /**
     * Whether a message for this chat arriving now gets seen by the user: the chat is on screen
     * now and still is after [SEEN_CONFIRM_DELAY]. Suspends for that delay only when the chat is
     * on screen; returns false immediately otherwise.
     */
    suspend fun isSeenAfterConfirmDelay(chatId: String): Boolean {
        if (!isSeen(chatId)) return false
        delay(SEEN_CONFIRM_DELAY)
        return isSeen(chatId)
    }
}
