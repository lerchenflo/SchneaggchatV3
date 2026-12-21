package org.lerchenflo.schneaggchatv3mp.schneaggmap.presentation.uielements

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.sharedUi.horizontalScrollWithMouseWheel
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToTimeDateOrYesterday
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.icon_nutzer
import schneaggchatv3mp.composeapp.generated.resources.schneaggmap_user_online

@Composable
fun FriendLocationsPreview(
    friends: List<User>,
    onlineFriendIds: Set<String>,
    pinnedFriendIds: Set<String>,
    onUserClick: (User) -> Unit,
) {
    val sortedFriends = remember(friends, onlineFriendIds, pinnedFriendIds) {
        friends.sortedWith(
            compareByDescending<User> { it.id in pinnedFriendIds }
                .thenByDescending { it.id in onlineFriendIds }
                .thenByDescending { it.lastSeen ?: Long.MIN_VALUE }
        )
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScrollWithMouseWheel()
    ) {
        sortedFriends.forEach { user ->
            FriendChip(user, isOnline = user.id in onlineFriendIds, onUserClick)
        }
    }
}

@Composable
private fun FriendChip(user: User, isOnline: Boolean, onUserClick: (User) -> Unit) {
    val displayName = user.displayName
    val lastSeen = user.lastSeen
    val statusText = when {
        isOnline -> stringResource(Res.string.schneaggmap_user_online)
        lastSeen != null -> millisToTimeDateOrYesterday(lastSeen)
        else -> "-"
    }

    val pictureManager = koinInject<PictureManager>()
    var profileBitmap by remember(user.profilePictureUrl) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(user.profilePictureUrl) {
        if (user.profilePictureUrl.isNotBlank()) {
            profileBitmap = runCatching {
                SystemFileSystem.source(Path(pictureManager.path(user.profilePictureUrl))).buffered().readByteArray()
                    .decodeToImageBitmap()
            }.getOrNull()
        }
    }

    val onlineColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.background

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clickable { onUserClick(user) }
            .background(surfaceColor, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = if (isOnline) onlineColor else MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                )
        ) {
            val bitmap = profileBitmap
            if (bitmap != null) {
                Image(
                    painter = BitmapPainter(bitmap),
                    contentDescription = displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                Image(
                    painter = painterResource(Res.drawable.icon_nutzer),
                    contentDescription = displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
        }

        Column {
            Text(
                text = displayName,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = if (isOnline) onlineColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
