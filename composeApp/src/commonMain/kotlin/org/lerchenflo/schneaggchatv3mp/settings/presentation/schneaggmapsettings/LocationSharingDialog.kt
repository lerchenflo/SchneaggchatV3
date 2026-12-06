package org.lerchenflo.schneaggchatv3mp.settings.presentation.schneaggmapsettings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.settings.domain.FriendShareDraft
import org.lerchenflo.schneaggchatv3mp.settings.domain.LocationSharingDraft
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsSwitch
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.advanced_location_sharing
import schneaggchatv3mp.composeapp.generated.resources.advanced_location_sharing_info
import schneaggchatv3mp.composeapp.generated.resources.close
import schneaggchatv3mp.composeapp.generated.resources.no_friends
import schneaggchatv3mp.composeapp.generated.resources.save
import schneaggchatv3mp.composeapp.generated.resources.share_location_friends_title
import schneaggchatv3mp.composeapp.generated.resources.share_location_global
import schneaggchatv3mp.composeapp.generated.resources.share_location_global_info
import schneaggchatv3mp.composeapp.generated.resources.share_snail_trail
import schneaggchatv3mp.composeapp.generated.resources.share_speed_heading

/** The location sharing settings in a dialog; nothing is sent until Save. */
@Composable
fun LocationSharingDialog(
    shareLocationGlobal: Boolean,
    friends: List<User>,
    onSave: (globalShare: Boolean, friendDrafts: List<FriendShareDraft>) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf(LocationSharingDraft.from(shareLocationGlobal, friends)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.share_location_global)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                LocationSharingContent(draft = draft, friends = friends, onDraftChange = { draft = it })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(draft.globalShare, draft.friends)
                onDismiss()
            }) {
                Text(text = stringResource(Res.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.close))
            }
        }
    )
}

/**
 * The location sharing switches (settings dialog and setup card): the global switch, the advanced
 * switch and one switch per friend, with speed and trail per friend while advanced is on. Every
 * change goes out as a new [LocationSharingDraft]; the caller decides when it is saved.
 */
@Composable
fun LocationSharingContent(
    draft: LocationSharingDraft,
    friends: List<User>,
    onDraftChange: (LocationSharingDraft) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SettingsSwitch(
            titletext = stringResource(Res.string.share_location_global),
            infotext = stringResource(Res.string.share_location_global_info),
            switchchecked = draft.globalShare,
            onSwitchChange = { onDraftChange(draft.withGlobalShare(it)) },
            icon = null
        )

        SettingsSwitch(
            titletext = stringResource(Res.string.advanced_location_sharing),
            infotext = stringResource(Res.string.advanced_location_sharing_info),
            switchchecked = draft.advanced,
            onSwitchChange = { onDraftChange(draft.withAdvanced(it)) },
            icon = null,
            enabled = draft.globalShare
        )

        if (friends.isNotEmpty()) {
            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            Text(
                text = stringResource(Res.string.share_location_friends_title),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
            )

            friends.forEach { friend ->
                val friendDraft = draft.friendDraft(friend.id) ?: return@forEach
                FriendShareRow(
                    name = friend.displayName,
                    friendDraft = friendDraft,
                    enabled = draft.globalShare,
                    showAdvanced = draft.advanced,
                    onChange = { onDraftChange(draft.withFriend(it)) },
                )
            }
        } else {
            Text(
                text = stringResource(Res.string.no_friends)
            )
        }
    }
}

@Composable
private fun FriendShareRow(
    name: String,
    friendDraft: FriendShareDraft,
    enabled: Boolean,
    showAdvanced: Boolean,
    onChange: (FriendShareDraft) -> Unit,
) {
    val contentAlpha = if (enabled) 1f else 0.38f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            maxLines = 1,
            style = MaterialTheme.typography.bodyLarge,
            color = LocalContentColor.current.copy(alpha = contentAlpha),
            modifier = Modifier.weight(1f)
        )

        Switch(
            checked = friendDraft.share,
            enabled = enabled,
            onCheckedChange = { onChange(friendDraft.copy(share = it)) }
        )
    }

    if (showAdvanced && friendDraft.share) {
        FriendShareCheckbox(
            text = stringResource(Res.string.share_speed_heading),
            checked = friendDraft.shareSpeedHeading,
            enabled = enabled,
            onCheckedChange = { onChange(friendDraft.copy(shareSpeedHeading = it)) },
        )
        FriendShareCheckbox(
            text = stringResource(Res.string.share_snail_trail),
            checked = friendDraft.snailTrail,
            enabled = enabled,
            onCheckedChange = { onChange(friendDraft.copy(snailTrail = it)) },
        )
    }
}

@Composable
private fun FriendShareCheckbox(text: String, checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            maxLines = 1,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f)
        )

        Checkbox(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}
