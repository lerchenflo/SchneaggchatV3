package org.lerchenflo.schneaggchatv3mp.chat.presentation.userpopup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.app.navigation.BottomSheetSceneStrategy
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendRequestState
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.CommonTagBadges
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.OtherTagBadges
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.ProfileTagSections
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.ZoomableProfilePicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberInsetProfilePicturePlaceholder
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import org.lerchenflo.schneaggchatv3mp.tags.domain.LinkedPartner
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.about_quote
import schneaggchatv3mp.composeapp.generated.resources.call
import schneaggchatv3mp.composeapp.generated.resources.common_friends
import schneaggchatv3mp.composeapp.generated.resources.friend_request_accept
import schneaggchatv3mp.composeapp.generated.resources.send_friend_request
import schneaggchatv3mp.composeapp.generated.resources.unknown_user_request_received
import schneaggchatv3mp.composeapp.generated.resources.unknown_user_request_sent
import schneaggchatv3mp.composeapp.generated.resources.user_popup_info
import schneaggchatv3mp.composeapp.generated.resources.user_popup_message

/** Share of the avatar the placeholder figure stays away from each edge. */
private const val PLACEHOLDER_INSET = 0.15f

/** Room around an action's icon and label that reacts to taps too. */
private val ACTION_BUTTON_PADDING = 8.dp

@Composable
fun UserPopupRoot(route: Route.UserPopup) {
    val viewModel = koinViewModel<UserPopupViewModel> { parametersOf(route) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    UserPopup(
        state = state,
        onAction = viewModel::onAction,
    )
}

/**
 * Content of the bottom sheet ([BottomSheetSceneStrategy] hosts it): picture, name, a friend's
 * own short text, the tags in common, then one row of round buttons (friend: Message, Call, Info;
 * anyone else: the friend request), then below a line the other tags (user, 2026-12-03). The own
 * user only gets picture and name.
 */
@Composable
fun UserPopup(
    state: UserPopupState,
    onAction: (UserPopupAction) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
    ) {
        UserPopupPicture(filePath = state.profilePictureFilePath)

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = state.name.text(),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        state.commonFriendCount?.let { count ->
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.common_friends, count),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        state.status?.let { status ->
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.about_quote, status),
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (state.tags.shownShared.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            CommonTagBadges(tags = state.tags)
        }

        requestStateText(state.requestState)?.let { text ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
        }

        if (!state.isOwnUser) {
            Spacer(modifier = Modifier.height(24.dp))
            ActionRow(state = state, onAction = onAction)
        }

        if (state.tags.hasOthers) {
            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))
            UserPopupOtherTags(state = state, onAction = onAction)
        }
    }
}

/**
 * The user's tags below the buttons (the ones in common are above them): the short row with
 * "+N", or every other tag by group (scrolling) once that was tapped.
 */
@Composable
private fun UserPopupOtherTags(
    state: UserPopupState,
    onAction: (UserPopupAction) -> Unit,
) {
    val scrolling = Modifier
        .fillMaxWidth()
        .heightIn(max = 240.dp)
        .verticalScroll(rememberScrollState())
    val onPartnerClick = { partner: LinkedPartner -> onAction(UserPopupAction.OnPartnerClick(partner)) }
    if (state.showAllTags) {
        ProfileTagSections(tags = state.tags, onPartnerClick = onPartnerClick, modifier = scrolling, includeCommon = false)
    } else {
        OtherTagBadges(
            tags = state.tags,
            onShowAllClick = { onAction(UserPopupAction.OnShowAllTagsClick) },
            onPartnerClick = onPartnerClick,
            modifier = scrolling,
        )
    }
}

/** The ringed avatar; a tap opens the picture big. Most users here have no picture, only the placeholder. */
@Composable
private fun UserPopupPicture(filePath: String) {
    Surface(
        shape = CircleShape,
        border = BorderStroke(3.dp, MaterialTheme.colorScheme.primary),
    ) {
        // Keep the whole placeholder figure inside the ring
        ZoomableProfilePicture(
            filepath = filePath,
            contentDescription = null,
            placeholder = rememberInsetProfilePicturePlaceholder(insetFraction = PLACEHOLDER_INSET),
            modifier = Modifier.size(104.dp),
        )
    }
}

@Composable
private fun requestStateText(requestState: FriendRequestState?): String? = when (requestState) {
    FriendRequestState.SENT -> stringResource(Res.string.unknown_user_request_sent)
    FriendRequestState.RECEIVED -> stringResource(Res.string.unknown_user_request_received)
    FriendRequestState.NONE, null -> null
}

/** Friend: Message, Call (only with a shared phone number) and Info; anyone else: the friend request. */
@Composable
private fun ActionRow(
    state: UserPopupState,
    onAction: (UserPopupAction) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(24.dp - ACTION_BUTTON_PADDING * 2, Alignment.CenterHorizontally),
        modifier = Modifier.fillMaxWidth()
    ) {
        when {
            state.isFriend -> {
                ActionButton(
                    icon = Icons.AutoMirrored.Outlined.Chat,
                    label = stringResource(Res.string.user_popup_message),
                    onClick = { onAction(UserPopupAction.OnMessageClick) }
                )
                if (state.phoneNumber != null) {
                    ActionButton(
                        icon = Icons.Outlined.Call,
                        label = stringResource(Res.string.call),
                        onClick = { onAction(UserPopupAction.OnCallClick) }
                    )
                }
                ActionButton(
                    icon = Icons.Outlined.Info,
                    label = stringResource(Res.string.user_popup_info),
                    onClick = { onAction(UserPopupAction.OnInfoClick) }
                )
            }
            // Still loading
            state.requestState == null -> CircularProgressIndicator(modifier = Modifier.size(32.dp))
            state.requestState == FriendRequestState.NONE -> ActionButton(
                icon = Icons.Outlined.PersonAdd,
                label = stringResource(Res.string.send_friend_request),
                onClick = { onAction(UserPopupAction.OnSendRequestClick) }
            )
            state.requestState == FriendRequestState.RECEIVED -> ActionButton(
                icon = Icons.Outlined.PersonAdd,
                label = stringResource(Res.string.friend_request_accept),
                onClick = { onAction(UserPopupAction.OnSendRequestClick) }
            )
            // Sent: nothing to do but wait, the text above says so
            else -> Unit
        }
    }
}

/** Icon and label are one button. */
@Composable
private fun ActionButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(ACTION_BUTTON_PADDING)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun UserPopupPreview() {
    SchneaggchatTheme {
        UserPopup(
            state = UserPopupState(
                name = UserIdentityName.Known("Max Muster"),
                status = "Immer auf der Suche nach dem besten Kaffee",
                commonFriendCount = 3,
                requestState = FriendRequestState.NONE,
            ),
            onAction = {},
        )
    }
}
