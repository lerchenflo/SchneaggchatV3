package org.lerchenflo.schneaggchatv3mp.sharedUi.buttons

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.outlined.CallMade
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendRequestState
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.Message
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageType
import org.lerchenflo.schneaggchatv3mp.chat.domain.previewText
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.chat.domain.friendRequestState
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.messagecomposables.systemEventText
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.rememberCountdownMillis
import org.lerchenflo.schneaggchatv3mp.sharedUi.onRightClick
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.ProfilePictureView
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberProfilePicturePlaceholder
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.rememberComboAnnotationSources
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.rememberComboPlainText
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.shortTimeLeftText
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import org.lerchenflo.schneaggchatv3mp.utilities.format.isBirthdayToday
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToTimeDateOrYesterday
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.birthday_today
import schneaggchatv3mp.composeapp.generated.resources.chat_pinned
import schneaggchatv3mp.composeapp.generated.resources.event_group_marker
import schneaggchatv3mp.composeapp.generated.resources.group_expires_in
import schneaggchatv3mp.composeapp.generated.resources.group_fork_marker
import schneaggchatv3mp.composeapp.generated.resources.leave_group
import schneaggchatv3mp.composeapp.generated.resources.member_friend_request_sent
import schneaggchatv3mp.composeapp.generated.resources.no_status
import schneaggchatv3mp.composeapp.generated.resources.not_selected
import schneaggchatv3mp.composeapp.generated.resources.selected
import schneaggchatv3mp.composeapp.generated.resources.unknown_user
import schneaggchatv3mp.composeapp.generated.resources.unknown_user_request_received
import schneaggchatv3mp.composeapp.generated.resources.you_sender
import kotlin.time.Clock

private const val MINUTE_MILLIS = 60_000L
private const val DAY_MILLIS = 24 * 60 * MINUTE_MILLIS

/**
 * Can be used everywhere where the Username as well as additional information needs to be shown
 * @param showProfilePicture if true shows the profile picture of the user on the left
 * @param lastMessage pass lastMessage (Message) Object (not done yet) to show the message as well as the time
 * @param bottomTextOverride if null -> bottom Text displays status, if empty -> Text disappeares, if not empty -> overrides text. Default: Empty String
 * @param showGroupTimer if true a group with a delete timer shows the time left on its picture
 * @param useOnClickGes select one OnClickListener for everything or separate listeners for text and Image
 * @param onClickGes OnClickListener for everything
 * @param onClickText OnClickListener only for the Text
 * @param onLongClickText OnLongClickListener only for the Text, also the right click on desktop
 * @param onClickImage OnClickListener only for the Image (profile picture)
 */

@Composable
fun UserButton(
    ownId : String,
    chat: ChatListItem,
    showProfilePicture: Boolean = true,
    lastMessage: Message? = null,
    bottomTextOverride: String? = "",
    useOnClickGes: Boolean = true,
    selected: Boolean? = null,
    showNotiIcons: Boolean = true,
    showPin: Boolean = false,
    showGroupTimer: Boolean = false,
    highlightTodaysTimestamp: Boolean = true,
    onClickGes: () -> Unit = {},  // Add click for everything
    onClickText: () -> Unit = {},  // Add click for name ...
    onLongClickText: () -> Unit = {}, // Add long click for name ...
    onClickImage: () -> Unit = {},  // Add click for image (profilepicture)
    profilePicturePlaceholder: Painter = rememberProfilePicturePlaceholder(),
    modifier: Modifier = Modifier
) {
    var modifierGes = modifier
        .fillMaxWidth()
        .padding(6.dp)
        .height(60.dp)
        //.height(IntrinsicSize.Min) // Use minimal intrinsic height
    if(useOnClickGes){
        modifierGes = modifierGes.clickable{onClickGes()}
    }
    Row(
        modifier = modifierGes,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if(showProfilePicture){
            // Profile picture
            var modifierImage = Modifier
                .size(50.dp) // Use square aspect ratio
                .padding(end = 8.dp) // Right padding only
                .clip(CircleShape) // Circular image
            if(!useOnClickGes){
                modifierImage = modifierImage.clickable{onClickImage()}
            }

            Box {
                ProfilePictureView(
                    filepath = chat.profilePictureUrl,
                    modifier = modifierImage,
                    placeholder = profilePicturePlaceholder
                )

                // Live "online right now" presence dot - only shown when the friend is
                // actually online, never as a false "offline" indicator.
                if (chat.isOnline) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 8.dp)
                            .size(14.dp)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                            .padding(2.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                }

                if (chat.isFork) {
                    GroupMarker(
                        icon = Icons.AutoMirrored.Filled.AltRoute,
                        contentDescription = stringResource(Res.string.group_fork_marker),
                        modifier = Modifier.align(Alignment.BottomStart)
                    )
                }

                if (chat.hasEvent) {
                    GroupMarker(
                        icon = Icons.Default.Event,
                        contentDescription = stringResource(Res.string.event_group_marker),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 8.dp)
                    )
                }

                if (showGroupTimer && chat.expiresAt != null) {
                    GroupTimerMarker(
                        expiresAt = chat.expiresAt,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(end = 8.dp)
                    )
                }
            }

        }

        // User info column
        var modifierInfo = Modifier
            .fillMaxHeight()
            .weight(1f)
        if(!useOnClickGes){
            modifierInfo = modifierInfo
                .combinedClickable(
                    onClick = onClickText,
                    onLongClick = onLongClickText
                ) // onclick to open chat
                .onRightClick(onLongClickText)
        }
        Column(
            modifier = modifierInfo,
            verticalArrangement = Arrangement.Center
        ) {
            // Username + unread Message symbol
            Row(

            ){

                //Second row for user with pin (For the weight modifier to work and use the full size)
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (chat.pinned > 0L && showPin) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = stringResource(Res.string.chat_pinned),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(45f) // Rotates the pin to look like it's sticking in
                        )
                    }

                    if (chat.left) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = stringResource(Res.string.leave_group),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (isBirthdayToday(chat.birthDate)) {
                        Icon(
                            imageVector = Icons.Default.Cake,
                            contentDescription = stringResource(Res.string.birthday_today),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))


                    Text(
                        text = chat.displayName.takeIf { it.isNotBlank() } ?: stringResource(Res.string.unknown_user),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )



                }


                if (showNotiIcons) {
                    if (chat.unsentMessageCount != 0){
                        Badge(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ){
                            Text(
                                text = "${chat.unsentMessageCount}",
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // An unread message of this group mentions me or answers me
                    if (chat.hasUnreadMention) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Text(text = "@")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    if (chat.unreadMessageCount != 0 && chat.unreadMessageCount - chat.unsentMessageCount != 0){
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ){
                            Text(
                                text = "${chat.unreadMessageCount - chat.unsentMessageCount}", // ungesendete messages sind no ned gleasa vo mir
                            )
                        }
                    }
                }

                // an hocka daneabad zum azoaga dass ma dean usgwählt hot
                if (selected == true){
                    Icon(imageVector = Icons.Default.CheckBox,
                        contentDescription = stringResource(Res.string.selected),
                        tint = MaterialTheme.colorScheme.primary)
                }else if (selected == false){
                    Icon(imageVector = Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = stringResource(Res.string.not_selected),
                        tint = MaterialTheme.colorScheme.primary)
                }

                /*
                //Noti wird zoagt wenn i s ned gleasa hob (Es isch a neue nachricht vo jemandem andra)
                //Oder wenn se no ned gsendet worra isch (Es git no kuan reader entry weils denn würgt mit da ids)
                if(lastMessage != null && !lastMessage.isReadbyMe() && lastMessage.message.sent){
                    Image(
                        painter = painterResource(Res.drawable.noti_bell),
                        contentDescription = stringResource(Res.string.notification_bell),
                        modifier = Modifier
                            .size(20.dp)
                    )
                }

                 */

            }

            Spacer(modifier = Modifier.height(2.dp))

            if (lastMessage != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Plain text: a tap anywhere on the row opens the chat (user decision 2026-12-08)
                    Text(
                        text = lastMessagePreview(lastMessage, chat.lastMessageNames),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), // 👈 lighter text
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    //println("milis to date ${lastMessage.sendDate} result ${millisToTimeDateOrYesterday(lastMessage.sendDate?.toLong() ?: 0L)}")
                    // Time indicator
                    Text(
                        text = millisToTimeDateOrYesterday(lastMessage.sendDate.toLong()),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 4.dp),
                        color = if (highlightTodaysTimestamp && lastMessage.wasSentToday()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Bottom Text (status ...)
            if (chat.friendshipStatus == FriendshipStatus.PENDING){
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        // ALSO get requesterid (Who made the request (If i made it the other can accept it)) chat.requesterId
                        text = chat.friendshipStatus.toUiText().asString(),
                        style = MaterialTheme.typography.bodySmall,
                    )

                    Box(
                        modifier = Modifier
                            .size(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (chat.friendRequestState(ownId) == FriendRequestState.SENT) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.CallMade,
                                contentDescription = stringResource(Res.string.member_friend_request_sent),
                                modifier = Modifier
                                    .fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CallReceived,
                                contentDescription = stringResource(Res.string.unknown_user_request_received),
                                modifier = Modifier
                                    .fillMaxSize()
                            )
                        }
                    }
                }
            }else {
                if(bottomTextOverride == null || !bottomTextOverride.isEmpty()){

                    Text(
                        text = bottomTextOverride
                            ?: chat.status
                                .takeIf { !it.isNullOrBlank() }
                            ?: stringResource(Res.string.no_status),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * Small round mark on a group picture: the group belongs to an event, or is a fork.
 * Keywords: group, mark, icon, picture, event, fork
 */
@Composable
private fun GroupMarker(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier
            .size(20.dp)
            .groupMarkEdge()
            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
            .padding(2.dp)
    )
}

/**
 * Time left until the group is deleted ([expiresAt], epoch ms) as a small label on its picture, red
 * on the last day. Shows nothing once the time is over.
 * Keywords: group, delete timer, time left, countdown, label, picture, expire
 */
@Composable
private fun GroupTimerMarker(
    expiresAt: Long,
    modifier: Modifier = Modifier,
) {
    // Full minutes, rounded up: the label is drawn again once a minute instead of every second
    val millisLeft = rememberCountdownMillis(key = expiresAt) {
        val left = expiresAt - Clock.System.now().toEpochMilliseconds()
        (left + MINUTE_MILLIS - 1).floorDiv(MINUTE_MILLIS) * MINUTE_MILLIS
    }
    if (millisLeft <= 0L) return

    val isLastDay = millisLeft < DAY_MILLIS
    val timeLeft = shortTimeLeftText(millisLeft)
    val description = stringResource(Res.string.group_expires_in, timeLeft)
    Text(
        text = timeLeft,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 9.sp,
        lineHeight = 10.sp,
        maxLines = 1,
        softWrap = false,
        color = if (isLastDay) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier
            .groupMarkEdge()
            .background(if (isLastDay) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primaryContainer, CircleShape)
            .padding(horizontal = 4.dp)
            .semantics { contentDescription = description }
    )
}

/**
 * Thin round edge in the color of the screen, separates the marks on a group picture from it.
 * Keywords: modifier, mark, badge, group, picture, border, edge
 */
@Composable
private fun Modifier.groupMarkEdge(): Modifier = this
    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
    .padding(2.dp)

/**
 * "Name: text" of the chat's last message, mentions as plain names. System messages (e.g. "Flo added
 * Max") are already a full sentence and get no name in front.
 * Keywords: last message, preview, chat list, sender, name, type
 */
@Composable
private fun lastMessagePreview(message: Message, names: Map<String, UserIdentityName>): String {
    if (message.msgType == MessageType.SYSTEM) {
        return message.systemEvent?.let { systemEventText(it, names) } ?: ""
    }
    val content = rememberComboPlainText(message.previewText().asString(), rememberComboAnnotationSources())
    val sender = if (message.myMessage) stringResource(Res.string.you_sender) else names[message.senderId].text()
    return "$sender: $content"
}

@Preview
@Composable
private fun GroupTimerMarkerPreview() {
    val now = Clock.System.now().toEpochMilliseconds()
    SchneaggchatTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5 * DAY_MILLIS, 7 * 60 * MINUTE_MILLIS, 20 * MINUTE_MILLIS).forEach { left ->
                GroupTimerMarker(expiresAt = now + left)
            }
        }
    }
}
