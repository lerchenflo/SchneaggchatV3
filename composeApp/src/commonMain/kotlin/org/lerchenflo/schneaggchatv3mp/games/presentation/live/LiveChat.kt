package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveChatMessage
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_chat
import schneaggchatv3mp.composeapp.generated.resources.live_salt_say

private val CHAT_HEIGHT = 280.dp

/** What was said, name and text, the newest at the bottom. For every game where people talk. */
@Composable
internal fun LiveTalk(lines: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    LaunchedEffect(lines.size) { if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex) }
    LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier.fillMaxWidth()) {
        items(lines) { (name, text) ->
            Text(text = "$name: $text", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** The chat of everybody in the lobby, also during a match. */
@Composable
internal fun LobbyChat(state: LiveGamesState, onAction: (LiveGamesAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.imePadding()) {
        LiveTalk(lines = state.chat.map { state.users[it.userId]?.name.text() to it.text }, modifier = Modifier.height(CHAT_HEIGHT))
        LiveTextInput(
            typed = state.typedChat,
            onChange = { onAction(LiveGamesAction.OnChatTextChange(it)) },
            onSend = { onAction(LiveGamesAction.OnChatSend) },
            placeholder = stringResource(Res.string.live_salt_say),
        )
    }
}

/** Floats over the lobby and the games and opens the chat; a dot says that there is something new. */
@Composable
internal fun LobbyChatButton(hasUnread: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    BadgedBox(badge = { if (hasUnread) Badge() }, modifier = modifier) {
        SmallFloatingActionButton(onClick = onClick) {
            Icon(imageVector = Icons.AutoMirrored.Filled.Chat, contentDescription = stringResource(Res.string.live_chat))
        }
    }
}

@Preview
@Composable
private fun LobbyChatPreview() {
    val state = previewLobbyState().copy(chat = listOf(LiveChatMessage("ben", "Jass?"), LiveChatMessage("anna", "Yes, one round")))
    SchneaggchatTheme { LobbyChat(state = state, onAction = {}) }
}

@Preview
@Composable
private fun LobbyChatButtonPreview() {
    SchneaggchatTheme { LobbyChatButton(hasUnread = true, onClick = {}) }
}
