package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.audio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.lerchenflo.voicemessages.VoiceMessageFiles
import io.github.lerchenflo.voicemessages.VoicePlaybackState
import io.github.lerchenflo.voicemessages.ui.VoiceMessagePlayer
import io.github.lerchenflo.voicemessages.ui.VoiceMessagePlayerTexts
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MediaDownloadTracker
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MessageAction
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.MediaPlaceholder
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.VoiceDownloadPlaceholder
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.media_expired_voice
import schneaggchatv3mp.composeapp.generated.resources.media_tap_to_download_voice
import schneaggchatv3mp.composeapp.generated.resources.voice_message_not_heard
import schneaggchatv3mp.composeapp.generated.resources.voice_message_pause
import schneaggchatv3mp.composeapp.generated.resources.voice_message_play
import schneaggchatv3mp.composeapp.generated.resources.voice_message_position

/**
 * A voice message bubble: the library's player row for the stored file. [playbackProgress] is
 * null where nothing plays (previews, reply and option popups); the row then shows the length only.
 * [notHeard] adds a dot at the end, until the message was played to its end.
 * Keywords: voice, audio, message, bubble, player, heard, dot
 */
@Composable
fun AudioMessageContentView(
    message: Message,
    modifier: Modifier = Modifier,
    useMD: Boolean = false,
    myMessage: Boolean = false,
    onAction: (MessageAction) -> Unit = {},
    playbackProgress: StateFlow<VoicePlaybackState>? = null,
    notHeard: Boolean = false,
    voiceFiles: VoiceMessageFiles = koinInject(),
    mediaDownloadTracker: MediaDownloadTracker = koinInject(),
) {
    // Own id while unsent, so only the tapped one of several unsent voice messages plays
    val messageId = message.id ?: "unsent_${message.localPK}"
    // Messages store the bare file name; empty until the file is downloaded
    val fileName = message.mediaPath.orEmpty()
    val filePath = remember(fileName) { if (fileName.isBlank()) "" else voiceFiles.path(fileName) }
    val playback = playbackProgress ?: remember { MutableStateFlow(VoicePlaybackState()) }
    val color = if (myMessage) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    // Deleted on the server and not on this device: it will never come, so no player
    val hasFile = remember(fileName) { fileName.isNotBlank() && voiceFiles.exists(fileName) }
    if (message.mediaExpired && !hasFile) {
        MediaPlaceholder(
            icon = Icons.Outlined.MicOff,
            text = stringResource(Res.string.media_expired_voice),
            color = color,
            modifier = modifier,
        )
        return
    }

    // Not downloaded yet (older than the auto-download window, or still on its way): a tap loads it
    if (!hasFile) {
        val downloadingIds by mediaDownloadTracker.downloading.collectAsState()
        VoiceDownloadPlaceholder(
            text = stringResource(Res.string.media_tap_to_download_voice),
            downloading = messageId in downloadingIds,
            color = color,
            onClick = { onAction(MessageAction.DownloadMedia(message)) },
            modifier = modifier,
        )
        return
    }

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        VoiceMessagePlayer(
            id = messageId,
            filePath = filePath,
            playback = playback,
            texts = voiceMessagePlayerTexts(),
            onPlay = { onAction(MessageAction.PlayAudio(messageId = messageId, audioPath = fileName)) },
            onPause = { onAction(MessageAction.PauseAudio()) },
            onSeek = { position -> onAction(MessageAction.SeekAudio(messageId = messageId, position = position)) },
            color = color,
            modifier = Modifier.weight(1f),
        )
        if (notHeard) NotHeardDot(color = color)
    }
}

/**
 * Marks a received voice message that was not heard yet.
 * Keywords: voice, heard, unheard, dot, mark, new
 */
@Composable
private fun NotHeardDot(color: Color) {
    val description = stringResource(Res.string.voice_message_not_heard)
    Box(
        modifier = Modifier
            .padding(horizontal = 6.dp)
            .size(8.dp)
            .background(color = color, shape = CircleShape)
            .semantics { contentDescription = description }
    )
}

@Preview
@Composable
private fun NotHeardDotPreview() {
    SchneaggchatTheme {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
            NotHeardDot(color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Screen reader texts of the voice message player, shared by the bubble and the draft in the input bar. */
@Composable
fun voiceMessagePlayerTexts(): VoiceMessagePlayerTexts {
    val play = stringResource(Res.string.voice_message_play)
    val pause = stringResource(Res.string.voice_message_pause)
    val position = stringResource(Res.string.voice_message_position)
    return remember(play, pause, position) { VoiceMessagePlayerTexts(play = play, pause = pause, position = position) }
}
