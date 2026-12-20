package org.lerchenflo.schneaggchatv3mp.chat.presentation.newchat

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContactMail
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lerchenflo.taptarget.tapTarget
import org.jetbrains.compose.resources.InternalResourceApi
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.AvailableUser
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendRequestState
import org.lerchenflo.schneaggchatv3mp.chat.domain.friendRequestState
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ListSectionHeader
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.MoreTagsBadge
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.TagBadge
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.UserButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.TagFilterPicker
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.TagFilterSummary
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.BigPictureHost
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.ProfilePictureView
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberBigPictureState
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.tags.domain.ProfileTag
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.add
import schneaggchatv3mp.composeapp.generated.resources.chat_tag_filter_title
import schneaggchatv3mp.composeapp.generated.resources.close
import schneaggchatv3mp.composeapp.generated.resources.common_friends
import schneaggchatv3mp.composeapp.generated.resources.enter_username
import schneaggchatv3mp.composeapp.generated.resources.friend_request_accept
import schneaggchatv3mp.composeapp.generated.resources.friend_request_cancel
import schneaggchatv3mp.composeapp.generated.resources.friend_request_cancel_title
import schneaggchatv3mp.composeapp.generated.resources.friend_request_deny
import schneaggchatv3mp.composeapp.generated.resources.friend_request_title
import schneaggchatv3mp.composeapp.generated.resources.invite_friend
import schneaggchatv3mp.composeapp.generated.resources.new_chat
import schneaggchatv3mp.composeapp.generated.resources.new_chat_common_groups
import schneaggchatv3mp.composeapp.generated.resources.new_chat_from_groups
import schneaggchatv3mp.composeapp.generated.resources.new_chat_tag_filter_show_people
import schneaggchatv3mp.composeapp.generated.resources.new_group
import schneaggchatv3mp.composeapp.generated.resources.pending_friend_requests
import schneaggchatv3mp.composeapp.generated.resources.search_results
import schneaggchatv3mp.composeapp.generated.resources.search_user
import schneaggchatv3mp.composeapp.generated.resources.tag_filter_done
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_own_tags_title

@OptIn(InternalResourceApi::class, ExperimentalFoundationApi::class)
@Composable
fun NewChat(
    initialSearchText: String,
    modifier: Modifier = Modifier
        .fillMaxWidth()
){
    val viewModel = koinViewModel<NewChatViewModel> { parametersOf(initialSearchText) }
    val searchterm by viewModel.searchterm.collectAsStateWithLifecycle()
    val tagFilterGroups by viewModel.tagFilterGroups.collectAsStateWithLifecycle()
    val tagPicker by viewModel.tagPicker.collectAsStateWithLifecycle()
    val appLanguage = currentAppLanguage()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val commonGroupNamesByUser by viewModel.commonGroupNamesByUser.collectAsStateWithLifecycle()
    val searchResultPictures by viewModel.searchResultPictures.collectAsStateWithLifecycle()
    val sharedTagsByUser by viewModel.sharedTagsByUser.collectAsStateWithLifecycle()

    val pendingFriends by viewModel.pendingFriends.collectAsStateWithLifecycle()
    val pendingFriendPopup by viewModel.pendingFriendPopup.collectAsStateWithLifecycle()

    SessionCache.authStateValue // reactive read: recompose once autologin finishes instead of staying blank
    val ownId = SessionCache.requireLoggedIn()?.userId ?: return

    val bigPicture = rememberBigPictureState()

    Scaffold {
        Column(
            modifier = modifier
        ){
            // Header with back button
            ActivityTitle(
                title = stringResource(Res.string.new_chat),
                onBackClick = {
                    viewModel.onBackClick()
                },
                backButtonModifier = Modifier.tapTarget("new_chat_back_button")
            )


            //Create group buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                ActionCard(
                    text = stringResource(Res.string.new_group),
                    icon = Icons.Default.GroupAdd,
                    onClick = { viewModel.onGroupCreatorClick() },
                    modifier = Modifier.weight(1f)
                        .tapTarget("new_chat_create_group")
                )

                Spacer(modifier = Modifier.width(12.dp))

                ActionCard(
                    text = stringResource(Res.string.invite_friend),
                    icon = Icons.Default.ContactMail,
                    onClick = {
                        viewModel.onInviteFriendClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Search Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(Res.string.search_user),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                OutlinedTextField(
                    value = searchterm,
                    maxLines = 1,
                    onValueChange = { viewModel.updateSearchterm(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .tapTarget("new_chat_search_friends")
                    ,
                    placeholder = { Text(stringResource(Res.string.enter_username)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(Res.string.search_user)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                // Any tags or whole groups, applied by the server
                TagFilterSummary(groups = tagFilterGroups, onRemove = viewModel::toggleTagFilter)
                AssistChip(
                    onClick = { viewModel.openTagFilterPicker(appLanguage) },
                    label = { Text(text = stringResource(Res.string.chat_tag_filter_title)) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Interests, contentDescription = null) },
                )
            }

            tagPicker?.let { picker ->
                TagFilterPicker(
                    content = picker,
                    filterGroups = tagFilterGroups,
                    quickPicksTitle = stringResource(Res.string.tag_picker_own_tags_title),
                    applyText = if (tagFilterGroups.isEmpty()) stringResource(Res.string.tag_filter_done)
                    else pluralStringResource(Res.plurals.new_chat_tag_filter_show_people, searchResults.others.size, searchResults.others.size),
                    onQueryChange = viewModel::onTagPickerQueryChange,
                    onGroupSelect = viewModel::onTagPickerGroupSelect,
                    onToggle = viewModel::toggleTagFilter,
                    onClearAll = viewModel::clearTagFilters,
                    onDismiss = viewModel::dismissTagFilterPicker,
                    showCounts = false,
                )
            }

            val userResultCard: @Composable (AvailableUser) -> Unit = { user ->
                LaunchedEffect(user.id) { viewModel.onSearchResultShown(user) }

                UserResultCard(
                    username = user.username,
                    commonFriendCount = user.commonFriendCount,
                    commonGroupNames = commonGroupNamesByUser[user.id].orEmpty(),
                    sharedTags = sharedTagsByUser[user.id].orEmpty(),
                    picture = searchResultPictures[user.id],
                    onClick = { viewModel.onSearchResultClick(user) },
                    onPictureClick = { searchResultPictures[user.id]?.let(bigPicture::show) }
                )
            }

            val listState = rememberLazyListState()
            StayAtTop(listState, pendingFriends, searchResults)

            // Pending friend requests, people from the own groups and everyone else in one list
            // with sticky section headers
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 16.dp
                ),
            ) {
                if (pendingFriends.isNotEmpty()) {
                    stickyHeader(key = "pending_header") {
                        ListSectionHeader(
                            text = stringResource(Res.string.pending_friend_requests, pendingFriends.size),
                            sticky = true,
                        )
                    }
                }

                items(
                    items = pendingFriends,
                    key = { "pending_${it.id}" }
                ) { friend ->
                    UserButton(
                        chat = friend,
                        useOnClickGes = false,
                        onClickText = {
                            viewModel.onPendingFriendRequestClick(friend)
                        },
                        onClickImage = { bigPicture.show(friend.profilePictureUrl) },
                        ownId = ownId
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp
                    )
                }

                userResultSection(
                    headerKey = "from_groups_header",
                    title = { stringResource(Res.string.new_chat_from_groups, searchResults.fromGroups.size) },
                    users = searchResults.fromGroups,
                    card = userResultCard,
                )
                userResultSection(
                    headerKey = "search_results_header",
                    title = { stringResource(Res.string.search_results, searchResults.others.size) },
                    users = searchResults.others,
                    card = userResultCard,
                )
            }

        }

        BigPictureHost(state = bigPicture)

        pendingFriendPopup?.let { selectedChat->

            //Popup to accept friend request / cancel outgoing friend request

            //You are no friends with this person, but he sent you a friend request, you can accept it
            //selectedChat.requesterId!! != SessionCache.getOwnIdValue()
            val incomingRequest = selectedChat.friendRequestState(ownId) == FriendRequestState.RECEIVED


            //You sent the friend request to this user, and it is still pending, you can cancel it
            //selectedChat.requesterId!! == SessionCache.getOwnIdValue())

            if (incomingRequest){
                AlertDialog(
                    onDismissRequest = {
                        viewModel.dismissPendingFriendDialog()
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.acceptFriend(selectedChat.id)
                            },
                        ) {
                            Text(
                                text = stringResource(Res.string.friend_request_accept)
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                viewModel.denyFriend(selectedChat.id)
                            },
                        ) {
                            Text(
                                text = stringResource(Res.string.friend_request_deny)
                            )
                        }
                    },
                    title = {
                        Text(
                            text = stringResource(Res.string.friend_request_title),
                        )
                    },
                )
            } else {
                //Outgoing request, cancelable
                AlertDialog(
                    onDismissRequest = {
                        viewModel.dismissPendingFriendDialog()
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.denyFriend(selectedChat.id)
                            },
                        ) {
                            Text(
                                text = stringResource(Res.string.friend_request_cancel)
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                viewModel.dismissPendingFriendDialog()
                            },
                        ) {
                            Text(
                                text = stringResource(Res.string.close)
                            )
                        }
                    },
                    title = {
                        Text(
                            text = stringResource(Res.string.friend_request_cancel_title)
                        )
                    },
                )
            }

        }

    }
}



/** One titled part of the people list; nothing when there is nobody in it. */
@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.userResultSection(
    headerKey: String,
    title: @Composable () -> String,
    users: List<AvailableUser>,
    card: @Composable (AvailableUser) -> Unit,
) {
    if (users.isEmpty()) return
    stickyHeader(key = headerKey) {
        ListSectionHeader(text = title(), sticky = true)
    }
    items(
        items = users,
        key = { "search_${it.id}" }
    ) { user ->
        card(user)
        Spacer(modifier = Modifier.height(8.dp))
    }
}

/**
 * Rows added above the first one (e.g. a request that just came in) stay in view: on its own the list
 * holds on to its first visible row, so they would land above the screen. A list that is scrolled
 * down stays where it is.
 */
@Composable
private fun StayAtTop(
    listState: LazyListState,
    pendingFriends: List<ChatListItem>,
    searchResults: NewChatResults,
) {
    // Not a LaunchedEffect: this runs before the new rows are laid out, while the position still is
    // the one from before the change
    DisposableEffect(listState, pendingFriends, searchResults) {
        if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
            listState.requestScrollToItem(0)
        }
        onDispose {}
    }
}

@Composable
fun ActionCard(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 2,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun UserResultCard(
    username: String,
    commonFriendCount: Int,
    picture: ByteArray?,
    onClick: () -> Unit,
    /** A tap on the picture opens it big; the rest of the card opens the user popup. */
    onPictureClick: () -> Unit = {},
    /** Groups the own user is in together with them. */
    commonGroupNames: List<String> = emptyList(),
    /** Tags in common with the own user (user, 2026-12-05), shown in one short row. */
    sharedTags: List<ProfileTag> = emptyList(),
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick) // the whole entry opens the user popup
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // The picture where its owner allows it, the first letter otherwise
            if (picture != null) {
                ProfilePictureView(
                    picture = picture,
                    contentDescription = null,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPictureClick),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {

                    Text(
                        text = username.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // User Info
            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = username,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (commonFriendCount > 0) {
                    Text(
                        text = stringResource(Res.string.common_friends, commonFriendCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (commonGroupNames.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.new_chat_common_groups, commonGroupNames.joinToString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (sharedTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    SharedTagsRow(tags = sharedTags, onMoreClick = onClick)
                }
            }

            // Add Icon
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable {
                        onClick()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(Res.string.add),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** At most this many tags in common show on a search result, "+N" for the rest. */
private const val RESULT_TAG_LIMIT = 3

/** The first tags in common as small badges, "+N" for the rest (opens the user popup like the card). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SharedTagsRow(tags: List<ProfileTag>, onMoreClick: () -> Unit) {
    val shown = tags.take(RESULT_TAG_LIMIT)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        shown.forEach { TagBadge(profileTag = it, compact = true) }
        if (tags.size > shown.size) {
            MoreTagsBadge(moreCount = tags.size - shown.size, totalCount = tags.size, onClick = onMoreClick)
        }
    }
}

@Preview
@Composable
private fun UserResultCardPreview() {
    SchneaggchatTheme {
        UserResultCard(
            username = "Max Muster",
            commonFriendCount = 3,
            picture = null,
            onClick = {},
            commonGroupNames = listOf("Skiurlaub", "Fußball am Mittwoch"),
        )
    }
}
