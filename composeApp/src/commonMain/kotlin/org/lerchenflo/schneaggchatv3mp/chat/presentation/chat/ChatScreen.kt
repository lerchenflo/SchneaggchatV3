package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lerchenflo.voicemessages.VoicePlaybackState
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.app.OpenChatTracker
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.uielements.ChatInputBar
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.uielements.ChatMessageList
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.uielements.ChatTopBar
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.uielements.QuickSnapDialog
import org.lerchenflo.schneaggchatv3mp.chat.presentation.imageviewer.ViewOncePictureDialog
import org.lerchenflo.schneaggchatv3mp.sharedUi.clearFocusOnTap
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.chat_left_notice

@Composable
fun ChatScreenRoot(
    chatId: String,
    highlightMessageId: String? = null,
) {
    val viewModel = koinViewModel<ChatViewModel> { parametersOf(chatId) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    ChatScreen(
        state = state,
        playbackProgress = viewModel.playbackProgress,
        recordingLevels = viewModel.recordingLevels,
        highlightMessageId = highlightMessageId,
        onAction = viewModel::onAction
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    state: ChatState,
    playbackProgress: StateFlow<VoicePlaybackState>,
    recordingLevels: StateFlow<List<Float>>,
    highlightMessageId: String?,
    onAction: (ChatAction) -> Unit,
    modifier: Modifier = Modifier
        .fillMaxSize()
){
    //Leave chat when not logged in
    SessionCache.authStateValue // reactive read: recompose once autologin finishes instead of staying blank
    val ownId = SessionCache.requireLoggedIn()?.userId ?: return

    // Track the visible chat so the socket handler can suppress notifications for it
    DisposableEffect(state.chatId) {
        OpenChatTracker.onChatOpened(state.chatId)
        onDispose { OpenChatTracker.onChatClosed(state.chatId) }
    }

    state.viewOncePicture?.let { picture ->
        ViewOncePictureDialog(
            message = picture,
            keeping = state.keepingViewOncePicture,
            onKeep = { onAction(ChatAction.OnKeepViewOncePicture) },
            onDismiss = { onAction(ChatAction.OnCloseViewOncePicture) },
        )
    }

    state.quickSnap?.let { snap ->
        QuickSnapDialog(snap = snap, onAction = onAction)
    }

    Scaffold(
        modifier = modifier.clearFocusOnTap(),
        // IOSKEYBOARDFIX: the root Scaffold in App.kt already applies systemBars + ime as
        // contentWindowInsets, so this nested Scaffold must not re-derive its own systemBars
        // inset (that used to double-count the bottom inset, which the old code below worked
        // around by only taking calculateTopPadding()). This Scaffold now only contributes the
        // top bar's height.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            // Obere Zeile (Backbutton, profilbild, name, ...)
            ChatTopBar(
                chatPartner = state.chatPartner,
                ownId = ownId,
                onBackClick = { onAction(ChatAction.OnBackClick) },
                onPartnerClick = { onAction(ChatAction.OnChatDetailsClick) },
            )
        },
    ) {innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding) // IOSKEYBOARDFIX: was only calculateTopPadding()
        ) {

            // Messages
            ChatMessageList(
                displayItems = state.displayItems,
                highlightMessageId = highlightMessageId,
                ownId = ownId,
                chatId = state.chatId,
                useMarkdown = state.markdownEnabled,
                quickReactions = state.quickReactions,
                readOnly = state.chatPartner?.left == true,
                playbackProgress = playbackProgress,
                onAction = { onAction(ChatAction.OnMessageAction(it)) },
                onLoadOlderMessages = { onAction(ChatAction.OnLoadOlderMessages) },
                onLoadMessagesUntil = { onAction(ChatAction.OnLoadMessagesUntil(it)) },
                modifier = Modifier.weight(1f)
            )

            // A group the own user left: the history stays readable, nothing can be sent
            if (state.chatPartner?.left == true) {
                LeftChatNotice()
            } else ChatInputBar(
                sendContent = state.sendContent,
                sendViewOnce = state.sendViewOnce,
                quickSnapEnabled = state.quickSnapEnabled,
                replyMessage = state.replyMessage,
                replyMessageSender = state.replyMessageSender,
                editMessage = state.editMessage,
                editPollMessage = state.editPollMessage,
                isSavingPollEdit = state.isSavingPollEdit,
                useMarkdown = state.markdownEnabled,
                chatId = state.chatId,
                ownId = ownId,
                maxVoiceMsgTime = state.maxVoiceMsgTime,
                mentionContextIds = state.mentionContextIds,
                playbackProgress = playbackProgress,
                recordingLevels = recordingLevels,
                onAction = onAction,
            )
        }
    }
}

/** In place of the composer in a group the own user left or was removed from. */
@Composable
private fun LeftChatNotice(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(Res.string.chat_left_notice),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    )
}
