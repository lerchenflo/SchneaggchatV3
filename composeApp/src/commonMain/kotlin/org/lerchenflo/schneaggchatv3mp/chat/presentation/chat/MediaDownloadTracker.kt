package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Messages whose image or voice file the user tapped to download and that are still loading: the
 * bubbles show a spinner for them instead of the tap placeholder. One app-wide instance, so a
 * bubble shows the same state wherever it is drawn.
 */
class MediaDownloadTracker {
    private val _downloading = MutableStateFlow<Set<String>>(emptySet())
    val downloading: StateFlow<Set<String>> = _downloading.asStateFlow()

    /** Marks [messageId] as loading; false if it already was (a second tap does nothing). */
    fun start(messageId: String): Boolean {
        var started = false
        _downloading.update { ids ->
            if (messageId in ids) ids else ids.also { started = true } + messageId
        }
        return started
    }

    fun finish(messageId: String) {
        _downloading.update { it - messageId }
    }
}
