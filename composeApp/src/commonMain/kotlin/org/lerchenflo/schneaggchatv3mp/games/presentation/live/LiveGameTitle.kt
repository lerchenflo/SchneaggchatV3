package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameMusicButton
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_chat

/** The chat of the lobby, opened from the title bar of the lobby and of its games. */
internal data class LiveChatAccess(val unreadCount: Int, val onOpen: () -> Unit, val hasOpenKickVote: Boolean = false)

internal fun chatAccess(state: LiveGamesState, onAction: (LiveGamesAction) -> Unit) =
    LiveChatAccess(
        unreadCount = state.unreadChatCount,
        onOpen = { onAction(LiveGamesAction.OnSheetOpen(LiveSheet.CHAT)) },
        hasOpenKickVote = state.hasOpenKickVote,
    )

/** Null in games without time to type. */
internal val LocalLiveChat = compositionLocalOf<LiveChatAccess?> { null }

/** Title bar of a running game; the chat is up here, because below it would cover the cards or the board. */
@Composable
internal fun LiveGameTitle(title: String, onBackClick: () -> Unit, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    val chat = LocalLiveChat.current
    val isKeyboardLeavingNoRoom by rememberIsKeyboardLeavingNoRoom()
    if (isKeyboardLeavingNoRoom) return
    ActivityTitle(
        title = title,
        onBackClick = onBackClick,
        modifier = modifier,
        isTitleScrollable = false,
        actions = {
            LiveSpectatorCount()
            actions()
            GameMusicButton()
            if (chat != null) OpenChatButton(chat)
        },
    )
}

@Composable
internal fun OpenChatButton(chat: LiveChatAccess) {
    // Over the button and not inside of it: its round shape would cut the badge off
    Box {
        IconButton(onClick = chat.onOpen) {
            Icon(imageVector = Icons.AutoMirrored.Filled.Chat, contentDescription = stringResource(Res.string.live_chat))
        }
        UnreadChatBadge(count = chat.unreadCount, modifier = Modifier.align(Alignment.TopEnd))
        if (chat.hasOpenKickVote) OpenKickVoteBadge(modifier = Modifier.align(Alignment.BottomEnd))
    }
}

@Preview
@Composable
private fun LiveGameTitlePreview() {
    SchneaggchatTheme { LiveGameTitle(title = "Jass", onBackClick = {}, actions = { OpenChatButton(LiveChatAccess(unreadCount = 3, onOpen = {})) }) }
}
