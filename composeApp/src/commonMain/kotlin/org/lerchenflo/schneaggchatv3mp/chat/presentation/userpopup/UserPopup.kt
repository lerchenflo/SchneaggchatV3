package org.lerchenflo.schneaggchatv3mp.chat.presentation.userpopup

import androidx.compose.foundation.BorderStroke
import org.lerchenflo.schneaggchatv3mp.app.navigation.BottomSheetSceneStrategy
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendRequestState
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.ZoomableProfilePicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberInsetProfilePicturePlaceholder
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.call
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.close
import schneaggchatv3mp.composeapp.generated.resources.common_friends
import schneaggchatv3mp.composeapp.generated.resources.friend_request_accept
import schneaggchatv3mp.composeapp.generated.resources.send_friend_request
import schneaggchatv3mp.composeapp.generated.resources.unknown_user_request_received
import schneaggchatv3mp.composeapp.generated.resources.unknown_user_request_sent
import schneaggchatv3mp.composeapp.generated.resources.user_popup_info
import schneaggchatv3mp.composeapp.generated.resources.user_popup_message
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.HobbyBadge
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.MoreHobbiesBadge

/** Share of the avatar the placeholder figure stays away from each edge. */
private const val PLACEHOLDER_INSET = 0.15f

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
 * Content of the bottom sheet ([BottomSheetSceneStrategy] hosts it): picture, name, then one row
 * of round buttons (friend: Message, Call; anyone else: the friend request) and for a friend a
 * full-width Info row. The own user only gets picture and name.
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

        if (state.visibleHobbies.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            UserPopupHobbies(state = state, onAction = onAction)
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

        if (state.isFriend) {
            Spacer(modifier = Modifier.height(16.dp))
            InfoRow(onClick = { onAction(UserPopupAction.OnInfoClick) })
        }
    }
}

/** The user's hobby badges: the short list with "+N", or all of them (scrolling) once that was tapped. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserPopupHobbies(
    state: UserPopupState,
    onAction: (UserPopupAction) -> Unit,
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 240.dp)
            .verticalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        state.visibleHobbies.forEach { HobbyBadge(profileHobby = it) }
        if (state.hiddenHobbyCount > 0) {
            MoreHobbiesBadge(
                moreCount = state.hiddenHobbyCount,
                totalCount = state.hobbies.all.size,
                onClick = { onAction(UserPopupAction.OnShowAllHobbiesClick) }
            )
        }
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

/** Friend: Message and Call (only with a shared phone number); anyone else: the friend request. */
@Composable
private fun ActionRow(
    state: UserPopupState,
    onAction: (UserPopupAction) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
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

@Composable
private fun ActionButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(56.dp)) {
            Icon(imageVector = icon, contentDescription = null)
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

/** Full-width row: the info icon, then "Info"; opens the friend's chat details. */
@Composable
private fun InfoRow(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = stringResource(Res.string.user_popup_info),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Preview
@Composable
private fun UserPopupPreview() {
    SchneaggchatTheme {
        UserPopup(
            state = UserPopupState(
                name = UserIdentityName.Known("Max Muster"),
                commonFriendCount = 3,
                requestState = FriendRequestState.NONE,
            ),
            onAction = {},
        )
    }
}
