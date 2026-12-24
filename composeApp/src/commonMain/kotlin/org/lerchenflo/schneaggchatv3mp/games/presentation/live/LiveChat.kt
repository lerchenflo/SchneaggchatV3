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
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import schneaggchatv3mp.composeapp.generated.resources.live_chat_empty
import schneaggchatv3mp.composeapp.generated.resources.live_lobby_of
import schneaggchatv3mp.composeapp.generated.resources.live_salt_say
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import schneaggchatv3mp.composeapp.generated.resources.live_chat_members
import schneaggchatv3mp.composeapp.generated.resources.live_chat_out
import schneaggchatv3mp.composeapp.generated.resources.live_chat_out_only
import schneaggchatv3mp.composeapp.generated.resources.live_chat_watching

private val CHAT_HEIGHT = 280.dp
private val UNREAD_BADGE_SIZE = 22.dp
private const val MAX_UNREAD_SHOWN = 99
private val TALK_AVATAR_SIZE = 32.dp
private val BUBBLE_MAX_WIDTH = 280.dp

/** The small corner points to the one who said it. */
private val OWN_BUBBLE_SHAPE = RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
private val OTHER_BUBBLE_SHAPE = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)

/** Something somebody said, in a chat or in a meeting. */
internal class LiveTalkLine(
    val user: UserIdentity?,
    val text: String,
    val isOwn: Boolean,
    /** Those still in the match can't read it. */
    val isOutOnly: Boolean = false,
)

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
            if (line.isOutOnly) Text(text = stringResource(Res.string.live_chat_out_only), style = MaterialTheme.typography.labelMedium, fontStyle = FontStyle.Italic)
        }
    }
}

/** The chat of everybody in the lobby, also during a match. */
@Composable
internal fun LobbyChat(state: LiveGamesState, serverNow: () -> Long, onAction: (LiveGamesAction) -> Unit) {
    val lobby = state.lobby ?: return
    var isMemberListOpen by rememberSaveable { mutableStateOf(false) }
    val isKeyboardLeavingNoRoom by rememberIsKeyboardLeavingNoRoom()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.imePadding()) {
        if (!isKeyboardLeavingNoRoom) {
            LobbyChatTitle(state = state, lobby = lobby, isMemberListOpen = isMemberListOpen, onMembersClick = { isMemberListOpen = !isMemberListOpen })
            HorizontalDivider()
            lobby.kickVotes.forEach { vote ->
                key(vote.userId) { KickVoteCard(vote = vote, state = state, serverNow = serverNow, onAction = onAction) }
            }
            if (isMemberListOpen) {
                LobbyMemberList(state = state, lobby = lobby, onAction = onAction, modifier = Modifier.weight(1f, fill = false).height(CHAT_HEIGHT))
                return@Column
            }
            // Gets smaller before the text field has no space
            LobbyChatMessages(state = state, modifier = Modifier.weight(1f, fill = false).height(CHAT_HEIGHT))
        }
        if (state.isWritingToOutOnly) OutChatHint(isOut = state.isOwnOut)
        LiveTextInput(
            typed = state.typedChat,
            onChange = { onAction(LiveGamesAction.OnChatTextChange(it)) },
            onSend = { onAction(LiveGamesAction.OnChatSend) },
            placeholder = stringResource(Res.string.live_salt_say),
        )
    }
}

@Composable
private fun LobbyChatMessages(state: LiveGamesState, modifier: Modifier = Modifier) {
    if (state.chat.isEmpty()) {
        Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxWidth()) {
            Text(
                text = stringResource(Res.string.live_chat_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    } else {
        LiveTalk(
            lines = state.chat.map { LiveTalkLine(user = state.users[it.userId], text = it.text, isOwn = it.userId == state.ownUserId, isOutOnly = it.isOutOnly) },
            modifier = modifier,
        )
    }
}

/** So nobody wonders why the others don't answer. */
@Composable
private fun OutChatHint(isOut: Boolean) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(if (isOut) Res.string.live_chat_out else Res.string.live_chat_watching),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

/** Whose game this is, what is played and who can read along; a tap on them shows everyone. */
@Composable
private fun LobbyChatTitle(state: LiveGamesState, lobby: LiveLobby, isMemberListOpen: Boolean, onMembersClick: () -> Unit) {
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(onClickLabel = stringResource(Res.string.live_chat_members), role = Role.Button, onClick = onMembersClick)
                .minimumInteractiveComponentSize(),
        ) {
            LimitedProfilePictures(
                filepaths = lobby.members.map { state.users[it.userId]?.profilePictureUrl.orEmpty() },
                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                pictureSize = TALK_AVATAR_SIZE,
            )
            Icon(
                imageVector = if (isMemberListOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = stringResource(Res.string.live_chat_members),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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

@Preview
@Composable
private fun LobbyChatPreview() {
    val state = previewLobbyState().copy(chat = listOf(LiveChatMessage("ben", "Jass?", number = 1), LiveChatMessage("anna", "Yes, one round", number = 2)))
    SchneaggchatTheme { LobbyChat(state = state, serverNow = { 0 }, onAction = {}) }
}
