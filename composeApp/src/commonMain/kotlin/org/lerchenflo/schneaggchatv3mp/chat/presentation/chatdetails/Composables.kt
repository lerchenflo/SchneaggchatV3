package org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddModerator
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.RemoveModerator
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMember
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendRequestState
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendshipStatus
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.BigPictureHost
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.ProfilePictureView
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberBigPictureState
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.MemberSelector
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToTimeDateOrYesterday
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.add_description_placeholder
import schneaggchatv3mp.composeapp.generated.resources.admin
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.change
import schneaggchatv3mp.composeapp.generated.resources.confirm_remove_member
import schneaggchatv3mp.composeapp.generated.resources.group_add_member_short
import schneaggchatv3mp.composeapp.generated.resources.group_description
import schneaggchatv3mp.composeapp.generated.resources.make_admin
import schneaggchatv3mp.composeapp.generated.resources.member_since
import schneaggchatv3mp.composeapp.generated.resources.ok
import schneaggchatv3mp.composeapp.generated.resources.remove_admin_status
import schneaggchatv3mp.composeapp.generated.resources.remove_from_group
import schneaggchatv3mp.composeapp.generated.resources.user_description
import schneaggchatv3mp.composeapp.generated.resources.view_profile
import schneaggchatv3mp.composeapp.generated.resources.yes
import schneaggchatv3mp.composeapp.generated.resources.you_with_brackets

/**
 * Reusable confirmation dialog for destructive actions.
 */
@Composable
fun ConfirmationDialog(
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismiss()
            }) {
                Text(stringResource(Res.string.yes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        },
        text = {
            Text(message)
        }
    )
}

/**
 * Member rows of a group. The section header (title, count and the add button) lives in
 * ChatDetailsScreen, so this is only the list itself.
 */
@Composable
fun GroupMembersView(
    ownId: String,
    iAmAdmin: Boolean,
    members: List<GroupMemberWithUser>,
    changeAdminStatus:(groupMember: ChatMember)-> Unit,
    removeMember: (memberId: String)-> Unit,
    /** Opens the user popup for a member who is not a friend. */
    openUserPopup: (userId: String, name: String) -> Unit,
) {
    val bigPicture = rememberBigPictureState()

    Column(
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        members.forEach { (groupMember, user, identity) ->
            var userOptionPopupExpanded by remember { mutableStateOf(false) }
            var showRemoveMemberConfirmation by remember { mutableStateOf(false) }
            val me = groupMember.userId == ownId
            val userName = identity.name.text()
            // Null for friends and blocked users: no friend request entry for them
            val friendRequestState = if (me) null else FriendRequestState.of(user, ownId)
            val isFriend = user?.friendshipStatus == FriendshipStatus.ACCEPTED

            // Box so the options menu opens at this row instead of below the list
            Box {
                ChatButtonView(
                    profilePictureFilePath = identity.profilePictureUrl,
                    name = if(me){ // if own user is displays add a hint
                        userName + stringResource(Res.string.you_with_brackets)
                    }else{
                        userName
                    },
                    isAdmin = groupMember.admin,
                    onClickText = {
                        val canViewProfile = me || isFriend || friendRequestState != null
                        when {
                            // Admins pick from the menu (View profile, admin status, remove)
                            !me && iAmAdmin -> userOptionPopupExpanded = true
                            // "View profile" would be the menu's only entry: open the popup right away
                            canViewProfile -> openUserPopup(groupMember.userId, userName)
                        }
                    },
                    // Same source as the row: friends and looked-up users who are no friends
                    onClickImage = { bigPicture.show(identity.profilePictureUrl) },
                    joindate = groupMember.joinDate.toString()
                )

                UserOptionPopup(
                    expanded = userOptionPopupExpanded,
                    iAmAdmin = iAmAdmin,
                    groupMember = groupMember,
                    isFriend = isFriend,
                    friendRequestState = friendRequestState,
                    onDismissRequest = { userOptionPopupExpanded = false },
                    onAdminStatusChange = {
                        changeAdminStatus(groupMember)
                    },
                    onRemoveUser = {
                        showRemoveMemberConfirmation = true  // Show confirmation instead of directly removing
                    },
                    onViewProfile = {
                        openUserPopup(groupMember.userId, userName)
                    }
                )
            }

            // Confirmation dialog for removing member
            if (showRemoveMemberConfirmation) {
                ConfirmationDialog(
                    message = stringResource(Res.string.confirm_remove_member, userName),
                    onConfirm = {
                        removeMember(groupMember.userId)
                    },
                    onDismiss = {
                        showRemoveMemberConfirmation = false
                    }
                )
            }
        }
    }
    BigPictureHost(state = bigPicture)
}

@Composable
fun CommonGroupsView(
    groups: List<Chat>,
    onOpenGroup: (groupId: String) -> Unit,
){
    val bigPicture = rememberBigPictureState()

    Column(
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        groups.forEach { group ->
            ChatButtonView(
                profilePictureFilePath = group.profilePictureUrl,
                name = group.name,
                onClickText = {
                    onOpenGroup(group.id)
                },
                onClickImage = { bigPicture.show(group.profilePictureUrl) }
            )
        }
    }
    BigPictureHost(state = bigPicture)
}


/**
 * One member / group row: the whole row is the tap target ([onClickText]), the picture opens it
 * big ([onClickImage]).
 */
@Composable
private fun ChatButtonView(
    profilePictureFilePath: String,
    name: String,
    isAdmin: Boolean = false,
    onClickText: () -> Unit = {},
    onClickImage: () -> Unit = {},
    joindate: String? = null,
    modifier: Modifier = Modifier
){
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClickText() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfilePictureView(
            filepath = profilePictureFilePath,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable { onClickImage() }
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            joindate?.toLongOrNull()?.let { joinMillis ->
                Text(
                    text = stringResource(Res.string.member_since, millisToTimeDateOrYesterday(joinMillis)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isAdmin) {
            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = stringResource(Res.string.admin),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}


@Composable
fun UserOptionPopup(
    expanded: Boolean,
    iAmAdmin: Boolean,
    groupMember: ChatMember,
    isFriend: Boolean,
    /** Non-null: a non-friend who can get a request (not blocked); the menu offers the user popup. */
    friendRequestState: FriendRequestState?,
    onDismissRequest: () -> Unit,
    onAdminStatusChange: () -> Unit,
    onRemoveUser: () -> Unit,
    onViewProfile: () -> Unit,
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

            // Friends and non-friends: the user popup (Message / Call / Info or the friend request)
            if (isFriend || friendRequestState != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.view_profile)) },
                    onClick = {
                        onViewProfile()
                        onDismissRequest()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null
                        )
                    }
                )
            }

            if(iAmAdmin) {
                DropdownMenuItem(
                    text = {
                        if(groupMember.admin){
                            Text(stringResource(Res.string.remove_admin_status))
                        }else{
                            Text(stringResource(Res.string.make_admin))
                        }
                    },
                    onClick = {
                        onAdminStatusChange()
                        onDismissRequest()
                    },
                    leadingIcon = {
                        if(groupMember.admin){
                            Icon(
                                imageVector = Icons.Default.RemoveModerator,
                                contentDescription = stringResource(Res.string.remove_admin_status)
                            )
                        }else{
                            Icon(
                                imageVector = Icons.Default.AddModerator,
                                contentDescription = stringResource(Res.string.make_admin)
                            )
                        }

                    }
                )

                DropdownMenuItem(
                    text = {
                        Text(stringResource(Res.string.remove_from_group))
                    },
                    onClick = {
                        onRemoveUser()
                        onDismissRequest()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.PersonRemove,
                            contentDescription = stringResource(Res.string.remove_from_group)
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun ChangeDescription(
    onDismiss: () -> Unit,
    descriptionText: TextFieldValue,
    updateDescription: () -> Unit,
    updateDescriptionText: (value: TextFieldValue) -> Unit,
    isGroupChat: Boolean
){
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current // Also helpful to hide keyboard

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    updateDescription()
                    onDismiss()
                },
            ) {
                Text(
                    text = stringResource(Res.string.change)
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
            ) {
                Text(
                    text = stringResource(Res.string.cancel)
                )
            }
        },
        title = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) { // sorry iphone user aber ihr dürfen ned zu viel Zeilen macha. I krigs ned zum richta
                        detectTapGestures(onTap = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        })
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    Text(
                        text = if (isGroupChat) stringResource(Res.string.group_description) else stringResource(Res.string.user_description),
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = descriptionText,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 14.sp // You can adjust this value as needed
                        ),
                        maxLines = 5,
                        onValueChange = { newValue ->
                            updateDescriptionText(newValue)
                        },
                        modifier = Modifier
                            .onPreviewKeyEvent { event ->
                                // Check if the key is 'Escape' and it's a 'KeyDown' event
                                if (event.key == Key.Escape && event.type == KeyEventType.KeyDown) {
                                    onDismiss()
                                }
                                false // Pass all other events (letters, backspace, etc.) to the TextField
                            }
                            .fillMaxWidth(),
                        placeholder = { Text(stringResource(Res.string.add_description_placeholder)) }
                    )

                }
            }

        },
    )
}

@Composable
fun AddUserToGroupPopup(
    onDismiss: () -> Unit,
    onSuccess: (List<ChatListItem>) -> Unit,
    availableUsers: List<ChatListItem>,
    selectedUsers: List<ChatListItem>,
    searchterm: String,
    onSearchTermChange: (String) -> Unit,
    onUserSelected: (ChatListItem) -> Unit,
    onUserDeselected: (ChatListItem) -> Unit,
    isSelected: (ChatListItem) -> Boolean = { selectedUsers.contains(it) },
    /** What adding does in this group, shown above the list. Null: nothing special. */
    info: String? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onSuccess(selectedUsers)
            }) {
                Text(stringResource(Res.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onDismiss()
            }) {
                Text(stringResource(Res.string.cancel))
            }
        },
        text = {
            Column {
                info?.let { AddUserInfo(text = it, modifier = Modifier.padding(bottom = 12.dp)) }
                MemberSelector(
                    availableUsers = availableUsers,
                    selectedUsers = selectedUsers,
                    searchTerm = searchterm,
                    onSearchTermChange = onSearchTermChange,
                    onUserSelected = onUserSelected,
                    onUserDeselected = onUserDeselected,
                    isSelected = isSelected,
                    minUsers = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    )
}

@Composable
private fun AddUserInfo(text: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
            Icon(imageVector = Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * Small tonal "+ Hinzufügen" button at the end of the group members header, for admins. Drawn
 * 28 dp high without reserving the 48 dp minimum size, so the header keeps its height; Compose
 * still widens its touch area to 48 dp.
 */
@Composable
fun AddMemberButton(onClick: () -> Unit) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        FilledTonalButton(
            onClick = onClick,
            contentPadding = PaddingValues(start = 6.dp, end = 10.dp),
            modifier = Modifier.height(28.dp)
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = stringResource(Res.string.group_add_member_short), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Preview
@Composable
private fun AddUserInfoPreview() {
    AddUserInfo(text = "They are added right away and count as going.")
}
