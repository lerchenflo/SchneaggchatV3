package org.lerchenflo.schneaggchatv3mp.chat.domain

/** What a message to send carries. Becomes a [Message] once it is stored. */
sealed class MessageContent {
    /** See [Message.viewOnce]. Everything but a poll can have it. */
    open val viewOnce: Boolean = false

    data class TextContent(val message: String, override val viewOnce: Boolean = false) : MessageContent()
    data class ImageContent(val image: ByteArray, val text: String, override val viewOnce: Boolean = false) : MessageContent()
    data class AudioContent(val audio: ByteArray, override val viewOnce: Boolean = false) : MessageContent()

    /**
     * A file with its caption [text] ("" = none). Only the [path] of a copy in the app's own file folder,
     * a file is too large for memory. Sending moves that copy away, so it is gone from [path] afterwards.
     */
    data class FileContent(
        val path: String,
        val file: MessageFile,
        val text: String,
        override val viewOnce: Boolean = false,
    ) : MessageContent()

    data class PollContent(val poll: NewPoll) : MessageContent()
}
