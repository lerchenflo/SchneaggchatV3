package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.audio
import schneaggchatv3mp.composeapp.generated.resources.image

/**
 * What a message says in one line, where its content itself has no room (answer preview, shared
 * messages). [text] is the message text, the caption of an image or the title of a poll. SYSTEM
 * messages have their own text, see [systemEventText].
 */
@Composable
fun messageHeadline(type: MessageType, text: String): String = when (type) {
    MessageType.AUDIO -> stringResource(Res.string.audio)
    MessageType.IMAGE -> text.ifBlank { stringResource(Res.string.image) }
    MessageType.TEXT, MessageType.POLL, MessageType.SYSTEM -> text
}
