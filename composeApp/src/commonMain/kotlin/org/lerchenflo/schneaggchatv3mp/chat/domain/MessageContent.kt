package org.lerchenflo.schneaggchatv3mp.chat.domain

/** What a message to send carries. */
sealed class MessageContent {
    data class TextContent(val message: String) : MessageContent()
    data class ImageContent(val image: ByteArray, val text: String) : MessageContent()
    data class AudioContent(val audio: ByteArray) : MessageContent()

    /**
     * A file with its caption [text] ("" = none). Only the [path] of a copy in the app's own file folder,
     * a file is too large for memory. Sending moves that copy away, so it is gone from [path] afterwards.
     */
    data class FileContent(val path: String, val file: MessageFile, val text: String) : MessageContent()

    data class PollContent(val poll: NewPoll) : MessageContent()
}
