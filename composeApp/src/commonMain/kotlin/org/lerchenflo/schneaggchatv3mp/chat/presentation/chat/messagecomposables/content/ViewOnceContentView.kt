package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.ViewOnceCover
import org.lerchenflo.schneaggchatv3mp.chat.domain.viewOnceWordRes
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MediaDownloadTracker
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MessageAction
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.file.fileProgressOf
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.view_once_file_closed
import schneaggchatv3mp.composeapp.generated.resources.view_once_opened
import schneaggchatv3mp.composeapp.generated.resources.view_once_photo_closed
import schneaggchatv3mp.composeapp.generated.resources.view_once_text_closed
import schneaggchatv3mp.composeapp.generated.resources.view_once_unavailable
import schneaggchatv3mp.composeapp.generated.resources.view_once_voice_closed

/**
 * In place of the content of a view-once [message]: a colored box to tap while it is closed, one line once
 * it is gone. Shows nothing of the content, not even its size.
 * Keywords: view once, bubble, closed, opened, tap, cover
 */
@Composable
fun ViewOnceContentView(
    message: Message,
    cover: ViewOnceCover,
    myMessage: Boolean,
    onAction: (MessageAction) -> Unit,
    modifier: Modifier = Modifier,
    mediaDownloadTracker: MediaDownloadTracker = koinInject(),
) {
    if (cover == ViewOnceCover.CLOSED) {
        val loadingIds by mediaDownloadTracker.downloading.collectAsState()
        val progress by mediaDownloadTracker.fileProgressOf(message.id.orEmpty())
        ViewOnceClosedBox(
            type = message.msgType,
            loading = message.id in loadingIds,
            progress = progress,
            onClick = { onAction(MessageAction.OpenViewOnce(message)) },
            modifier = modifier,
        )
    } else {
        ViewOnceGoneLine(type = message.msgType, opened = cover == ViewOnceCover.OPENED, myMessage = myMessage, modifier = modifier)
    }
}

/**
 * The closed view-once message: what it is and that a tap opens it (saves it, for a file). A spinner while it
 * opens, for a file a ring filled up to [progress] (0 to 1).
 * Keywords: view once, closed, box, tap, open, photo, voice, file
 */
@Composable
private fun ViewOnceClosedBox(
    type: MessageType,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float? = null,
) {
    val color = MaterialTheme.colorScheme.onPrimary
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(MaterialTheme.colorScheme.primary)
            .clickable(enabled = !loading, onClick = onClick)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundMediaIcon(icon = if (type == MessageType.FILE) Icons.Outlined.Download else type.viewOnceIcon(), loading = loading, color = color, progress = progress)
        Text(
            text = stringResource(
                when (type) {
                    MessageType.IMAGE -> Res.string.view_once_photo_closed
                    MessageType.AUDIO -> Res.string.view_once_voice_closed
                    MessageType.FILE -> Res.string.view_once_file_closed
                    else -> Res.string.view_once_text_closed
                }
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            modifier = Modifier.padding(end = 4.dp),
        )
    }
}

/**
 * What stays of a view-once message: "Photo · opened", or that it is no longer available.
 * Keywords: view once, opened, gone, line, placeholder
 */
@Composable
private fun ViewOnceGoneLine(
    type: MessageType,
    opened: Boolean,
    myMessage: Boolean,
    modifier: Modifier = Modifier,
) {
    val word = stringResource(type.viewOnceWordRes())
    MediaPlaceholder(
        icon = type.viewOnceIcon(),
        text = stringResource(if (opened) Res.string.view_once_opened else Res.string.view_once_unavailable, word),
        color = if (myMessage) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/**
 * The icon for a view-once message of this type.
 * Keywords: icon, view once, message type, photo, voice, text
 */
private fun MessageType.viewOnceIcon(): ImageVector = when (this) {
    MessageType.IMAGE -> Icons.Outlined.Photo
    MessageType.AUDIO -> Icons.Outlined.Mic
    MessageType.FILE -> Icons.AutoMirrored.Outlined.InsertDriveFile
    else -> Icons.AutoMirrored.Outlined.Chat
}

@Preview
@Composable
private fun ViewOnceContentPreview() {
    SchneaggchatTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
            Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ViewOnceClosedBox(MessageType.IMAGE, loading = false, onClick = {})
                ViewOnceClosedBox(MessageType.AUDIO, loading = false, onClick = {})
                ViewOnceClosedBox(MessageType.TEXT, loading = true, onClick = {})
                ViewOnceClosedBox(MessageType.FILE, loading = false, onClick = {})
                ViewOnceClosedBox(MessageType.FILE, loading = true, progress = 0.6f, onClick = {})
                ViewOnceGoneLine(MessageType.IMAGE, opened = true, myMessage = false)
                ViewOnceGoneLine(MessageType.AUDIO, opened = false, myMessage = false)
            }
        }
    }
}
