package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_chat

/** The chat of the lobby, to be opened from inside a game. */
internal data class LiveChatAccess(val hasUnread: Boolean, val onOpen: () -> Unit)

/** Null in games without time to type. */
internal val LocalLiveChat = compositionLocalOf<LiveChatAccess?> { null }

/** Title bar of a running game; the chat is up here, because below it would cover the cards or the board. */
@Composable
internal fun LiveGameTitle(title: String, onBackClick: () -> Unit, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    val chat = LocalLiveChat.current
    ActivityTitle(
        title = title,
        onBackClick = onBackClick,
        modifier = modifier,
        isTitleScrollable = false,
        actions = {
            actions()
            if (chat != null) OpenChatButton(chat)
        },
    )
}

@Composable
private fun OpenChatButton(chat: LiveChatAccess) {
    IconButton(onClick = chat.onOpen) {
        BadgedBox(badge = { if (chat.hasUnread) Badge() }) {
            Icon(imageVector = Icons.AutoMirrored.Filled.Chat, contentDescription = stringResource(Res.string.live_chat))
        }
    }
}

@Preview
@Composable
private fun LiveGameTitlePreview() {
    SchneaggchatTheme { LiveGameTitle(title = "Jass", onBackClick = {}, actions = { OpenChatButton(LiveChatAccess(hasUnread = true, onOpen = {})) }) }
}
