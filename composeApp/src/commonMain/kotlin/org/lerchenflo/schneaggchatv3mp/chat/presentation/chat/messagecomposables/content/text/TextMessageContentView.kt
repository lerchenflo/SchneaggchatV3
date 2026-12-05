package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.text

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.ComboText

@Composable
fun TextMessageContentView(
    useMD: Boolean = false,
    message: Message,
    myMessage: Boolean,
    ownId: String,
    /** Group chat: the own name stands out in messages of others. */
    inGroupChat: Boolean = false,
    modifier: Modifier = Modifier
){

    ComboText(
        text = message.content,
        useMD = useMD,
        textColor = if (myMessage) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        // My name stands out in group messages of others only (user decision 2026-11-21)
        highlightUserId = ownId.takeIf { inGroupChat && !myMessage },
        modifier = modifier
    )
}
