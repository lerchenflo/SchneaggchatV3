package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.layout.defaultMinSize
import org.lerchenflo.schneaggchatv3mp.games.domain.live.title
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveChatMessage
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.LimitedProfilePictures
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_chat
import schneaggchatv3mp.composeapp.generated.resources.live_chat_empty
import schneaggchatv3mp.composeapp.generated.resources.live_lobby_of
import schneaggchatv3mp.composeapp.generated.resources.live_salt_say

private val CHAT_HEIGHT = 280.dp
private val UNREAD_BADGE_SIZE = 22.dp
private const val MAX_UNREAD_SHOWN = 99
private val TALK_AVATAR_SIZE = 32.dp
private val BUBBLE_MAX_WIDTH = 280.dp

/** The small corner points to the one who said it. */
private val OWN_BUBBLE_SHAPE = RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
private val OTHER_BUBBLE_SHAPE = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)

/** Something somebody said, in a chat or in a meeting. */
internal class LiveTalkLine(val user: UserIdentity?, val text: String, val isOwn: Boolean)

/** What was said, the newest at the bottom: the own words on the right. For every game where people talk. */
@Composable
internal fun LiveTalk(lines: List<LiveTalkLine>, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    LaunchedEffect(lines.size) { if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex) }
    LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom), modifier = modifier.fillMaxWidth()) {
        itemsIndexed(lines) { index, line ->
            val isFirstOfUser = lines.getOrNull(index - 1)?.user?.userId != line.user?.userId
            if (line.isOwn) {
                Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.fillMaxWidth()) { TalkBubble(line = line, isNameShown = false) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isFirstOfUser) LiveAvatar(user = line.user, size = TALK_AVATAR_SIZE) else Spacer(modifier = Modifier.width(TALK_AVATAR_SIZE))
                    TalkBubble(line = line, isNameShown = isFirstOfUser)
                }
            }
        }
    }
}

@Composable
private fun TalkBubble(line: LiveTalkLine, isNameShown: Boolean) {
    val color = if (line.isOwn) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    Surface(color = color, shape = if (line.isOwn) OWN_BUBBLE_SHAPE else OTHER_BUBBLE_SHAPE, modifier = Modifier.widthIn(max = BUBBLE_MAX_WIDTH)) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (isNameShown) Text(text = line.user?.name.text(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text(text = line.text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** The chat of everybody in the lobby, also during a match. */
@Composable
internal fun LobbyChat(state: LiveGamesState, onAction: (LiveGamesAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.imePadding()) {
        state.lobby?.let { LobbyChatTitle(state = state, lobby = it) }
        HorizontalDivider()
        if (state.chat.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f, fill = false).fillMaxWidth().height(CHAT_HEIGHT)) {
                Text(
                    text = stringResource(Res.string.live_chat_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LiveTalk(
                lines = state.chat.map { LiveTalkLine(user = state.users[it.userId], text = it.text, isOwn = it.userId == state.ownUserId) },
                // Gets smaller before the text field has no space
                modifier = Modifier.weight(1f, fill = false).height(CHAT_HEIGHT),
            )
        }
        LiveTextInput(
            typed = state.typedChat,
            onChange = { onAction(LiveGamesAction.OnChatTextChange(it)) },
            onSend = { onAction(LiveGamesAction.OnChatSend) },
            placeholder = stringResource(Res.string.live_salt_say),
        )
    }
}

/** Whose game this is, what is played and who can read along. */
@Composable
private fun LobbyChatTitle(state: LiveGamesState, lobby: LiveLobby) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        LiveGameIcon(gameId = lobby.gameId)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.live_lobby_of, state.users[lobby.hostId]?.name.text()),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(lobby.gameId.title),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LimitedProfilePictures(
            filepaths = lobby.members.map { state.users[it.userId]?.profilePictureUrl.orEmpty() },
            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
            pictureSize = TALK_AVATAR_SIZE,
        )
    }
}

/** How many messages are new; big enough to be noticed in the middle of a game. */
@Composable
internal fun UnreadChatBadge(count: Int, modifier: Modifier = Modifier) {
    if (count == 0) return
    Badge(modifier = modifier.defaultMinSize(minWidth = UNREAD_BADGE_SIZE, minHeight = UNREAD_BADGE_SIZE)) {
        Text(
            text = if (count > MAX_UNREAD_SHOWN) "$MAX_UNREAD_SHOWN+" else count.toString(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Floats over the lobby and opens the chat; a dot says that there is something new. */
@Composable
internal fun LobbyChatButton(unreadCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    BadgedBox(badge = { UnreadChatBadge(unreadCount) }, modifier = modifier) {
        SmallFloatingActionButton(onClick = onClick) {
            Icon(imageVector = Icons.AutoMirrored.Filled.Chat, contentDescription = stringResource(Res.string.live_chat))
        }
    }
}

@Preview
@Composable
private fun LobbyChatPreview() {
    val state = previewLobbyState().copy(chat = listOf(LiveChatMessage("ben", "Jass?", number = 1), LiveChatMessage("anna", "Yes, one round", number = 2)))
    SchneaggchatTheme { LobbyChat(state = state, onAction = {}) }
}

@Preview
@Composable
private fun LobbyChatButtonPreview() {
    SchneaggchatTheme { LobbyChatButton(unreadCount = 12, onClick = {}) }
}
