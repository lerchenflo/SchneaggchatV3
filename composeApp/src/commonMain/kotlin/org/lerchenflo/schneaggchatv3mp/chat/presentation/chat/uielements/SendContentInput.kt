package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.uielements

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.lerchenflo.voicemessages.VoicePlaybackState
import io.github.lerchenflo.voicemessages.VoiceRecordingController
import io.github.lerchenflo.voicemessages.VoiceRecordingState
import io.github.lerchenflo.voicemessages.ui.VoiceMessageRecordingBar
import io.github.lerchenflo.voicemessages.ui.VoiceMessageRecordingBarTexts
import kotlinx.coroutines.flow.StateFlow
import kotlinx.io.Buffer
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.ChatAction
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MessageAction
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.SendMessageContent
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.audio.voiceMessagePlayerTexts
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.PickedFile
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.ComboInputField
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.chat_discard_recording
import schneaggchatv3mp.composeapp.generated.resources.file_available_days
import schneaggchatv3mp.composeapp.generated.resources.message
import schneaggchatv3mp.composeapp.generated.resources.remove
import schneaggchatv3mp.composeapp.generated.resources.send_image_full_quality
import schneaggchatv3mp.composeapp.generated.resources.voice_message_recording_level

/**
 * The staged-content editor in the chat input row: a plain text field, a caption field with the
 * picked images or files above it, or the audio recording/preview bar - whichever
 * [content] currently holds.
 */
@Composable
fun RowScope.SendContentInput(
    content: SendMessageContent,
    isEditing: Boolean,
    maxVoiceMsgTime: Long,
    mentionContextIds: Set<String>,
    playbackProgress: StateFlow<VoicePlaybackState>,
    recordingLevels: StateFlow<List<Float>>,
    onAction: (ChatAction) -> Unit,
) {
    when (content) {
        is SendMessageContent.TextContent -> {
            ComboInputField(
                value = content.textMessage,
                onValueChange = { newValue ->
                    onAction(ChatAction.OnSendContentChange(SendMessageContent.TextContent(newValue)))
                },
                contextIds = mentionContextIds,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .sendOnEnter(
                        currentText = content.textMessage,
                        onInsertNewline = { newValue ->
                            onAction(ChatAction.OnSendContentChange(SendMessageContent.TextContent(newValue)))
                        },
                        isEditing = isEditing,
                        onSend = { onAction(ChatAction.OnSendClick) },
                        onConfirmEdit = { onAction(ChatAction.OnConfirmEditClick) },
                    ),
                placeholder = { Text(stringResource(Res.string.message) + " ...") }
            )
        }

        is SendMessageContent.ImageContent -> {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Multi-image preview row
                ImageAttachmentRow(
                    images = content.images,
                    onToggleLayer = { image ->
                        val images = content.images.map { if (it === image) it.withLayerShown(!it.layerShown) else it }
                        onAction(ChatAction.OnSendContentChange(content.copy(images = images)))
                    },
                    onRemoveImage = { image ->
                        val remaining = content.images.filterNot { it === image }
                        onAction(ChatAction.OnSendContentChange(
                            if (remaining.isEmpty())
                                SendMessageContent.TextContent(content.text)
                            else
                                content.copy(images = remaining)
                        ))
                    }
                )

                // Off for every new pick; on sends the originals with all their metadata
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 4.dp)
                        .toggleable(
                            value = content.fullQuality,
                            role = Role.Checkbox,
                            onValueChange = { checked ->
                                onAction(ChatAction.OnSendContentChange(content.copy(fullQuality = checked)))
                            }
                        )
                ) {
                    Checkbox(checked = content.fullQuality, onCheckedChange = null)
                    Text(
                        text = stringResource(Res.string.send_image_full_quality),
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp)
                    )
                }

                CaptionField(
                    text = content.text,
                    onTextChange = { onAction(ChatAction.OnSendContentChange(content.copy(text = it))) },
                    isEditing = isEditing,
                    mentionContextIds = mentionContextIds,
                    onAction = onAction,
                )
            }
        }

        is SendMessageContent.FileContent -> {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                FileAttachmentList(
                    files = content.files,
                    onRemoveFile = { file ->
                        val remaining = content.files - file
                        onAction(ChatAction.OnSendContentChange(
                            if (remaining.isEmpty())
                                SendMessageContent.TextContent(content.text)
                            else
                                content.copy(files = remaining)
                        ))
                    }
                )

                Text(
                    text = stringResource(Res.string.file_available_days),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                CaptionField(
                    text = content.text,
                    onTextChange = { onAction(ChatAction.OnSendContentChange(content.copy(text = it))) },
                    isEditing = isEditing,
                    mentionContextIds = mentionContextIds,
                    onAction = onAction,
                )
            }
        }

        is SendMessageContent.AudioContent -> {
            val draftId = VoiceRecordingController.DRAFT_PLAYBACK_ID
            val recorded = content.recording as? VoiceRecordingState.Recorded
            VoiceMessageRecordingBar(
                state = content.recording,
                levels = recordingLevels,
                playback = playbackProgress,
                maxDurationMs = maxVoiceMsgTime,
                texts = VoiceMessageRecordingBarTexts(
                    recording = stringResource(Res.string.voice_message_recording_level),
                    discard = stringResource(Res.string.chat_discard_recording),
                    player = voiceMessagePlayerTexts(),
                ),
                onPlay = {
                    recorded?.let { onAction(ChatAction.OnMessageAction(MessageAction.PlayAudio(draftId, it.fileName))) }
                },
                onPause = { onAction(ChatAction.OnMessageAction(MessageAction.PauseAudio())) },
                onSeek = { position -> onAction(ChatAction.OnMessageAction(MessageAction.SeekAudio(draftId, position))) },
                onDiscard = { onAction(ChatAction.OnDiscardRecording) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * The text field under staged pictures or files.
 * Keywords: caption, text, input, field, picture, file
 */
@Composable
private fun CaptionField(
    text: TextFieldValue,
    onTextChange: (TextFieldValue) -> Unit,
    isEditing: Boolean,
    mentionContextIds: Set<String>,
    onAction: (ChatAction) -> Unit,
) {
    ComboInputField(
        value = text,
        onValueChange = onTextChange,
        contextIds = mentionContextIds,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .sendOnEnter(
                currentText = text,
                onInsertNewline = onTextChange,
                isEditing = isEditing,
                onSend = { onAction(ChatAction.OnSendClick) },
                onConfirmEdit = { onAction(ChatAction.OnConfirmEditClick) },
            ),
        placeholder = { Text(stringResource(Res.string.message) + " ...") }
    )
}

/**
 * The files staged for sending, one per line with a remove button; scrolls from the fourth one on.
 * Keywords: files, attachment, list, staged, preview, remove
 */
@Composable
private fun FileAttachmentList(
    files: List<PickedFile>,
    onRemoveFile: (PickedFile) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 160.dp)
            .verticalScroll(rememberScrollState())
    ) {
        files.forEach { file ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.InsertDriveFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface
                )
                // Cut in the middle, so the ending always shows
                Text(
                    text = file.name,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                IconButton(onClick = { onRemoveFile(file) }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(Res.string.remove),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun FileAttachmentListPreview() {
    SchneaggchatTheme {
        FileAttachmentList(
            files = listOf("Rechnung 2026.pdf", "A very long name of a file that does not fit into one line.docx")
                .map { name -> PickedFile(name = name, size = 1_000, open = { Buffer() }) },
            onRemoveFile = {},
        )
    }
}
