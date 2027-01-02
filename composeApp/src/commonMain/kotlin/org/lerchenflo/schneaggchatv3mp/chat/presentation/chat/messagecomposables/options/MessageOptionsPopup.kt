package org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.options

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.chat.domain.DEFAULT_QUICK_REACTIONS
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.ReaderUi
import org.lerchenflo.schneaggchatv3mp.chat.domain.SenderInfo
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.content.MessageContent
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.horizontalScrollWithMouseWheel
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.ReactionInputDialog
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToString
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.copy
import schneaggchatv3mp.composeapp.generated.resources.custom_reaction
import schneaggchatv3mp.composeapp.generated.resources.delete
import schneaggchatv3mp.composeapp.generated.resources.edit
import schneaggchatv3mp.composeapp.generated.resources.message_delete_info
import schneaggchatv3mp.composeapp.generated.resources.message_details
import schneaggchatv3mp.composeapp.generated.resources.no_reactions
import schneaggchatv3mp.composeapp.generated.resources.no_readers
import schneaggchatv3mp.composeapp.generated.resources.reacted_at
import schneaggchatv3mp.composeapp.generated.resources.reactions
import schneaggchatv3mp.composeapp.generated.resources.readers
import schneaggchatv3mp.composeapp.generated.resources.reply
import schneaggchatv3mp.composeapp.generated.resources.save
import schneaggchatv3mp.composeapp.generated.resources.sent_at
import schneaggchatv3mp.composeapp.generated.resources.share
import schneaggchatv3mp.composeapp.generated.resources.yes

/**
 * The long press menu of a message. Which entries show depends on its type, and whether it is an own one.
 * Keywords: message, menu, options, long press, reply, copy, edit, delete, save, share
 */
@Composable
fun MessageOptionPopup(
    expanded: Boolean,
    message: Message,
    /** The user's own quick reactions, synced across devices. The first one is the double tap
     *  reaction and isn't shown. Empty is a valid choice - the custom-reaction button stays
     *  available either way. */
    quickReactions: List<String> = DEFAULT_QUICK_REACTIONS,
    onDismissRequest: () -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    onDetails: () -> Unit,
    onReact: (String) -> Unit,
    onSaveFile: () -> Unit,
    onShareFile: () -> Unit,
    /** A group the own user left: only copy, save, share and details, nothing that changes the chat. */
    readOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        // contentAlignment = if (myMessage) Alignment.TopEnd else Alignment.TopStart
    ) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier
        ) {

            // A group the own user left is read-only: no reply or reaction
            if (!readOnly) {
                //reply
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.reply)) },
                    onClick = {
                        onReply()
                        onDismissRequest()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Reply,
                            contentDescription = null
                        )
                    }
                )

                //Add reaction
                DropdownMenuItem(
                    text = {

                        //Quick reactions
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScrollWithMouseWheel()
                        ) {
                            // The first quick reaction is given by double tapping the message, so it
                            // doesn't take up room here
                            quickReactions.drop(1).forEach { reaction ->
                                NormalButton(
                                    text = reaction,
                                    onClick = { onReact(reaction); onDismissRequest() },
                                    primary = false
                                )
                            }

                            var showCustomReactionDialog by remember { mutableStateOf(false) }

                            // Always offered, so an emptied quick reaction list still leaves a way to react
                            NormalButton(
                                text = "✏️",
                                onClick = { showCustomReactionDialog = true },
                                primary = false
                            )

                            if (showCustomReactionDialog) {
                                ReactionInputDialog(
                                    title = stringResource(Res.string.custom_reaction),
                                    onDismiss = { showCustomReactionDialog = false },
                                    onConfirm = { reaction ->
                                        onReact(reaction)
                                        onDismissRequest()
                                        showCustomReactionDialog = false
                                    }
                                )
                            }

                        }
                    },
                    onClick = {
                        onDismissRequest()
                    }
                )
            }

            val hasText = message.msgType == MessageType.TEXT || message.msgType == MessageType.IMAGE || message.msgType == MessageType.FILE

            // Only once the file is on this device, and never before a view-once file of somebody else was opened
            val closedViewOnce = message.viewOnce && !message.myMessage && !message.isViewOnceGone
            if (message.msgType == MessageType.FILE && !message.mediaPath.isNullOrBlank() && !closedViewOnce) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.save)) },
                    onClick = {
                        onSaveFile()
                        onDismissRequest()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null
                        )
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.share)) },
                    onClick = {
                        onShareFile()
                        onDismissRequest()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null
                        )
                    }
                )
            }

            // A file mostly has no caption, then there is nothing to copy. A view-once text of somebody else
            // only while it is open (it has its content then, although it counts as gone)
            val canCopy = hasText && when {
                message.viewOnce -> message.content.isNotEmpty() && (message.myMessage || message.isViewOnceGone)
                message.msgType == MessageType.FILE -> message.content.isNotEmpty()
                else -> true
            }
            if (canCopy) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.copy)) },
                    onClick = {
                        onCopy()
                        onDismissRequest()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null
                        )
                    }
                )
            }

            if (message.myMessage && !readOnly) {

                //Only a sent poll can be edited: the server does the edit, there is no offline queue for it
                val isSentPoll = message.msgType == MessageType.POLL && message.id != null && message.poll != null

                // The server refuses to edit a view-once message that somebody opened or that is gone
                val isEditable = !message.viewOnce ||
                    (!message.isViewOnceGone && message.readers.none { it.openedAt != null })

                if ((hasText && isEditable) || isSentPoll) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.edit)) },
                        onClick = {
                            onEdit()
                            onDismissRequest()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null
                            )
                        }
                    )
                }

                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.delete)) },
                    onClick = {
                        onDelete()
                        onDismissRequest()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null
                        )
                    }
                )
            }

            DropdownMenuItem(
                text = { Text(stringResource(Res.string.message_details)) },
                onClick = {
                    onDetails()
                    onDismissRequest()
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null
                    )
                }
            )
        }
    }
}

@Composable
fun DeleteMessageAlert(
    ownId: String,
    onDismiss:() -> Unit,
    onConfirm:() -> Unit,
    message: Message,
    selectedChatId: String,
    sender: SenderInfo? = null,
){
    AlertDialog(
        onDismissRequest = {onDismiss()},
        confirmButton = {
            TextButton(
                onClick = onConfirm
            ) {
                Text(stringResource(Res.string.yes))
            }
        },
        dismissButton =
            {
                TextButton(
                    onClick = onDismiss
                ) {
                    Text(stringResource(Res.string.cancel))
                }
            },
        //icon = { Icon(Icons.Default.Palette, contentDescription = null) },
        title = { Text(text = stringResource(Res.string.message_delete_info)) },
        text = {
            val alphaValue = 0.8f
            MessageContent(
                modifier = Modifier
                    //.wrapContentSize()
                    .background(
                        color = if (message.myMessage) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = alphaValue)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = alphaValue)
                        },
                        shape = RoundedCornerShape(15.dp)
                    )
                    .padding(6.dp),
                message = message,
                useMD = false, // fertig mit markdown
                selectedChatId = selectedChatId,
                sender = sender,
                ownId = ownId,
            )
        },
        shape = MaterialTheme.shapes.large,
    )
}

@Composable
fun MessageDetailsDialog(
    ownId: String,
    onDismiss: () -> Unit,
    message: Message,
    selectedChatId: String,
    sender: SenderInfo? = null,
    resolvedReactions: Map<String, String> = emptyMap(),
    resolvedReaders: List<ReaderUi> = emptyList(),
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.message_details),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(Res.string.cancel))
                    }
                }

                LazyColumn(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Message preview
                    item {
                        val alphaValue = 0.9f
                        MessageContent(
                            modifier = Modifier
                                .background(
                                    color = if (message.myMessage) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = alphaValue)
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = alphaValue)
                                    },
                                    shape = RoundedCornerShape(15.dp)
                                )
                                .padding(12.dp),
                            message = message,
                            useMD = false,
                            selectedChatId = selectedChatId,
                            sender = sender,
                            ownId = ownId,
                        )
                    }

                    // Send time
                    item {
                        val sendMillis = message.getSendDateAsLong()
                        if (sendMillis > 0L) {
                            Text(
                                text = stringResource(Res.string.sent_at, millisToString(sendMillis)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Reactions section
                    item {
                        HorizontalDivider()
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = stringResource(Res.string.reactions),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (message.reactions.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(Res.string.no_reactions),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    } else {
                        val ownUserId = SessionCache.requireLoggedIn()?.userId
                        val grouped = message.reactions
                            .groupBy { it.content }
                            .entries.sortedBy { it.key }

                        items(grouped) { (emoji, reactors) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            ) {
                                ReactionBadgeItem(
                                    reactionBadge = ReactionBadge(
                                        reaction = emoji,
                                        count = reactors.size,
                                        hasReacted = reactors.any { it.userId == ownUserId }
                                    )
                                )
                                Spacer(Modifier.size(10.dp))
                                Column {
                                    reactors.forEach { reaction ->
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text(
                                                text = resolvedReactions[reaction.userId] ?: reaction.userId,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (reaction.reactedAt > 0L) {
                                                Text(
                                                    text = stringResource(Res.string.reacted_at, millisToString(reaction.reactedAt)),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Readers section
                    item {
                        HorizontalDivider()
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = stringResource(Res.string.readers),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (resolvedReaders.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(Res.string.no_readers),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    } else {
                        items(resolvedReaders) { reader ->
                            ReaderRow(reader)
                        }
                    }

                    item { Spacer(Modifier.size(8.dp)) }
                }
            }
        }
    }
}