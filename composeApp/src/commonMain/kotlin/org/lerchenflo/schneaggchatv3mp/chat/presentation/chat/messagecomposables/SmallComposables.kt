package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.theme.readableOn
import org.lerchenflo.schneaggchatv3mp.chat.domain.ReaderUi
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.ProfilePictureView
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToString
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.check
import schneaggchatv3mp.composeapp.generated.resources.new_messages
import schneaggchatv3mp.composeapp.generated.resources.something_wrong_message

@Composable
fun ReplyArrow(
    modifier: Modifier = Modifier.fillMaxHeight()
){
    Box(
        modifier = modifier
    ){
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Reply,
            contentDescription = "reply",
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(
                    start = 16.dp,
                    end = 20.dp
                )
        )
    }
}

@Composable
fun ErrorMessage(
    //message: Message,
    modifier: Modifier = Modifier
){
    Text(
        text = stringResource(Res.string.something_wrong_message)
    )
}


@Composable
fun NewMessagesDivider() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
        Text(
            text = stringResource(Res.string.new_messages),
            modifier = Modifier.padding(horizontal = 8.dp),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelMedium
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
    }
}


/**
 * Inert, centered WhatsApp-style pill for a [org.lerchenflo.schneaggchatv3mp.chat.domain.MessageDisplayItem.SystemMessage]
 * ("Flo added Max to the group"). Never a chat bubble - no avatar, no sender row, no read
 * receipts, and deliberately not wrapped in reply/react/edit/delete/copy affordances at the
 * Chat.kt call site.
 */
@Composable
fun SystemMessageItem(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center
        )
    }
}


@Composable
fun DayDivider(millis: Long) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalDivider(modifier = Modifier.fillMaxWidth())
        Text(
            text = millisToString(millis, "dd.MM.yyyy"), // you can format this
            modifier = Modifier.padding(vertical = 4.dp)
        )
        HorizontalDivider(modifier = Modifier.fillMaxWidth())
    }
}


@Composable
fun ReaderBar(readers: List<ReaderUi>) {

    val loggedIn = SessionCache.authStateValue as? SessionCache.AuthState.LoggedIn
        ?: return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.End // Aligns the Column's children to the right
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            // This is the key line to align items to the right:
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {

            readers
                .filter { it.id != loggedIn.userId }
                .forEach { reader ->
                    ProfilePictureView(
                        filepath = reader.picturePath,
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .size(16.dp),
                    )
                }
        }
    }
}

/** The error red disappears on an own bubble in some themes, this one stays readable. */
internal val ColorScheme.errorOnOwnBubble: Color
    get() = error.readableOn(background = primaryContainer, textColor = onPrimaryContainer)

@Composable
fun ReadIndicator(
    state: ReadState,
    modifier: Modifier = Modifier
) {
    when (state) {
        ReadState.None -> { /* Don't show anything */ }

        ReadState.NotSent -> {
            // Cloud off icon for not sent
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = "Not sent",
                modifier = modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.errorOnOwnBubble
            )
        }

        ReadState.Sent -> {
            // Single grey check - sent but not read
            Icon(
                painter = painterResource(Res.drawable.check),
                contentDescription = "Sent",
                modifier = modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
        }

        ReadState.Read -> {
            // Double checks - read (use onPrimaryContainer for better contrast)
            Box(modifier = modifier.size(14.dp)) {
                Icon(
                    painter = painterResource(Res.drawable.check),
                    contentDescription = null,
                    modifier = Modifier
                        .size(14.dp)
                        .offset(x = (-2).dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Icon(
                    painter = painterResource(Res.drawable.check),
                    contentDescription = "Read",
                    modifier = Modifier
                        .size(14.dp)
                        .offset(x = 2.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }
    }
}

enum class ReadState {
    None,      // Not your message
    NotSent,   // Message failed to send
    Sent,      // One gray check - sent but not read
    Read       // Two blue/primary checks - read
}