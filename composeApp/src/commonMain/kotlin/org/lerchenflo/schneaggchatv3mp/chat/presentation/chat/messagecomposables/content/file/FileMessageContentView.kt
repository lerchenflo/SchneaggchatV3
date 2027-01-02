package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.file

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.lerchenflo.voicemessages.VoiceMessageFiles
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageFile
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MediaDownloadTracker
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MessageAction
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.FileRow
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.text.TextMessageContentView
import org.lerchenflo.schneaggchatv3mp.utilities.format.formatFileSize
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.decimal_separator
import schneaggchatv3mp.composeapp.generated.resources.media_downloading
import schneaggchatv3mp.composeapp.generated.resources.media_expired_file
import kotlin.math.roundToInt

/**
 * A file message bubble: icon, name and size of the file, and the caption below. A file that is not on
 * this device yet is loaded with a tap, else a tap opens it in another app; one the server deleted says so.
 * Keywords: message, bubble, file, document, name, size, download, open, caption
 */
@Composable
fun FileMessageContentView(
    message: Message,
    ownId: String,
    modifier: Modifier = Modifier,
    /** Group chat: the caption highlights the own name in messages of others. */
    inGroupChat: Boolean = false,
    useMD: Boolean = false,
    myMessage: Boolean = false,
    onAction: (MessageAction) -> Unit = {},
    // The sent files lie in the voice messages' folder
    voiceFiles: VoiceMessageFiles = koinInject(),
    mediaDownloadTracker: MediaDownloadTracker = koinInject(),
) {
    val storedName = message.mediaPath.orEmpty()
    val downloadingIds by mediaDownloadTracker.downloading.collectAsState()
    val downloading = message.id in downloadingIds
    val progress by mediaDownloadTracker.fileProgressOf(message.id ?: storedName)
    val hasFile = remember(storedName, downloading) { storedName.isNotBlank() && voiceFiles.exists(storedName) }

    FileMessageBubble(
        message = message,
        ownId = ownId,
        hasFile = hasFile,
        downloading = downloading,
        progress = progress,
        inGroupChat = inGroupChat,
        useMD = useMD,
        myMessage = myMessage,
        onDownload = { onAction(MessageAction.DownloadMedia(message)) },
        onOpen = { onAction(MessageAction.OpenFile(message)) },
        modifier = modifier,
    )
}

/**
 * The finished part, 0 to 1, of the running upload or download with [key] (see [MediaDownloadTracker.fileProgress]),
 * null when none runs. Only this file's part, so the other bubbles are not redrawn with every percent.
 * Keywords: file, progress, percent, upload, download, state
 */
@Composable
internal fun MediaDownloadTracker.fileProgressOf(key: String): State<Float?> =
    remember(key, this) { fileProgress.map { it[key] }.distinctUntilChanged() }.collectAsState(initial = fileProgress.value[key])

/**
 * [FileMessageContentView] without the lookups, so it shows in a preview. [hasFile]: the file is on this device.
 * [progress]: the finished part of a running upload or download, 0 to 1, null when none runs.
 * Keywords: message, bubble, file, name, size, state, caption
 */
@Composable
private fun FileMessageBubble(
    message: Message,
    ownId: String,
    hasFile: Boolean,
    downloading: Boolean,
    progress: Float?,
    inGroupChat: Boolean,
    useMD: Boolean,
    myMessage: Boolean,
    onDownload: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = if (myMessage) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    // Deleted on the server, or an unsent message whose file is gone: it will never come
    val gone = !hasFile && (message.mediaExpired || message.id == null)
    val canDownload = !hasFile && !gone
    val loading = downloading || progress != null

    val size = formatFileSize(message.file?.size ?: 0L, stringResource(Res.string.decimal_separator))

    Column(modifier = modifier) {
        FileRow(
            icon = if (canDownload) Icons.Outlined.Download else Icons.AutoMirrored.Outlined.InsertDriveFile,
            name = message.file?.name.orEmpty(),
            info = when {
                gone -> stringResource(Res.string.media_expired_file)
                progress != null -> "${(progress * 100).roundToInt()} % · $size"
                downloading -> stringResource(Res.string.media_downloading)
                else -> size
            },
            loading = loading,
            progress = progress,
            color = color,
            modifier = Modifier.clickable(enabled = hasFile || (!gone && !loading), onClick = if (hasFile) onOpen else onDownload),
        )

        if (message.content.isNotEmpty()) {
            TextMessageContentView(
                useMD = useMD,
                message = message,
                myMessage = myMessage,
                ownId = ownId,
                inGroupChat = inGroupChat,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Preview
@Composable
private fun FileMessageBubblePreview() {
    val message = Message(
        id = "1",
        msgType = MessageType.FILE,
        content = "Please sign page 3",
        file = MessageFile(name = "Rental contract 2027.pdf", size = 3_560_000),
        senderId = "2",
        chatId = "3",
        myMessage = true,
        readByMe = true,
        readers = emptyList(),
    )
    SchneaggchatTheme {
        Surface(color = MaterialTheme.colorScheme.primaryContainer) {
            Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FileMessageBubble(message, "2", hasFile = true, downloading = false, progress = null, inGroupChat = false, useMD = false, myMessage = true, onDownload = {}, onOpen = {})
                FileMessageBubble(message, "2", hasFile = false, downloading = true, progress = 0.42f, inGroupChat = false, useMD = false, myMessage = true, onDownload = {}, onOpen = {})
                FileMessageBubble(
                    message.copy(content = "", mediaExpired = true), "2",
                    hasFile = false, downloading = false, progress = null, inGroupChat = false, useMD = false, myMessage = true, onDownload = {}, onOpen = {},
                )
            }
        }
    }
}
