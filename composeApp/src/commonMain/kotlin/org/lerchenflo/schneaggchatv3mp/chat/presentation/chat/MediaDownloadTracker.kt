package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.sendError
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.media_download_failed

/**
 * Loads the image, voice message or file of a message the user tapped (older than the auto-download window)
 * and tracks which ones are still loading: the bubbles and the shared content grid show a spinner
 * for them instead of the tap placeholder. One app-wide instance, so every screen shows the same
 * state.
 */
class MediaDownloadTracker(
    private val messageRepository: MessageRepository,
    private val errorChannel: ErrorChannel,
    private val applicationScope: ApplicationScope,
) {
    private val _downloading = MutableStateFlow<Set<String>>(emptySet())
    val downloading: StateFlow<Set<String>> = _downloading.asStateFlow()

    /** See [MessageRepository.fileProgress]: every file that moves, tapped or not, uploads too. */
    val fileProgress: StateFlow<Map<String, Float>> = messageRepository.fileProgress

    /**
     * Loads the file of [message] now. In the app scope, so leaving the screen does not cancel it; a
     * second tap while it loads does nothing, a failure gets one popup.
     */
    fun download(message: Message) {
        val messageId = message.id ?: return
        if (!start(messageId)) return
        applicationScope.launchOnMain {
            try {
                when (message.msgType) {
                    MessageType.IMAGE -> messageRepository.getPicturesForMessageIds(listOf(messageId))
                    MessageType.AUDIO -> messageRepository.getAudiosForMessageIds(listOf(messageId))
                    MessageType.FILE -> messageRepository.getFilesForMessageIds(listOf(messageId))
                    else -> return@launchOnMain
                }
                val stored = messageRepository.getMessageById(messageId)
                val loaded = !stored?.mediaPath.isNullOrBlank()
                // Expired (410) shows its own placeholder, no popup for it
                if (!loaded && stored?.mediaExpired != true) {
                    errorChannel.sendError(UiText.StringResourceText(Res.string.media_download_failed))
                }
            } finally {
                finish(messageId)
            }
        }
    }

    /**
     * Runs [load] for message [messageId] while its bubble shows as loading.
     * @return what [load] returned, null without running it when the message is loading already
     * Keywords: loading, spinner, message, once, tap, track
     */
    suspend fun <T> whileLoading(messageId: String, load: suspend () -> T): T? {
        if (!start(messageId)) return null
        return try {
            load()
        } finally {
            finish(messageId)
        }
    }

    /** Marks [messageId] as loading; false if it already was. */
    private fun start(messageId: String): Boolean {
        var started = false
        _downloading.update { ids ->
            if (messageId in ids) ids else ids.also { started = true } + messageId
        }
        return started
    }

    private fun finish(messageId: String) {
        _downloading.update { it - messageId }
    }
}
