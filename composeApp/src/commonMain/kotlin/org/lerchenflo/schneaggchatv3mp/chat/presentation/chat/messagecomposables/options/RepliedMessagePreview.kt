package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.options

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.SenderInfo
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.messageHeadline
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.rememberComboAnnotationSources
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.rememberComboPlainText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.you_sender

/**
 * Preview for the message that was replied to in an already sent message
 */
@Composable
fun RepliedMessagePreview(
    message: Message,
    sender: SenderInfo?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val annotationSources = rememberComboAnnotationSources()
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .padding(bottom = 4.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min) // Matches bar height to text height
        ) {
            // Vertical accent bar
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.dp)
                    .background(
                        color = if (message.myMessage) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
                    )
            )

            Column(
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                if (sender?.inGroupChat == true) {
                    val senderColor = sender.color
                    Text(
                        text = if (message.myMessage) stringResource(Res.string.you_sender) else sender.name.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (senderColor == 0) Color.Red else Color(senderColor.toLong() and 0xFFFFFFFFL),
                        maxLines = 1
                    )
                }

                Text(
                    // A poll's message content is empty, its text is the title
                    text = rememberComboPlainText(
                        text = messageHeadline(message.msgType, message.poll?.title ?: message.content),
                        annotationSources = annotationSources
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}