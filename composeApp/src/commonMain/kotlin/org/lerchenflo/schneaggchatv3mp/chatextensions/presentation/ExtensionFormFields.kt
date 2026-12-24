package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.ProfilePictureView
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText

/** Error text with an icon, so the error is not shown by color alone. */
@Composable
fun FieldError(error: UiText) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.Error,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.size(4.dp))
        Text(
            text = error.asString(),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/** Read-only field that reacts to a tap on its whole area (date, member pickers). */
@Composable
fun ClickableField(
    label: String,
    value: String,
    trailingIcon: @Composable () -> Unit,
    onClick: () -> Unit,
    error: UiText? = null,
) {
    Box {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = trailingIcon,
            isError = error != null,
            supportingText = if (error != null) {
                { FieldError(error) }
            } else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        // Covers the text field, which would otherwise take the tap for focusing
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
        )
    }
}

/** Picks one of [members]; [extraItems] come below them in the menu. */
@Composable
fun MemberPickerField(
    label: String,
    selectedName: String,
    members: List<ExtensionMemberUi>,
    expanded: Boolean,
    onClick: () -> Unit,
    onDismiss: () -> Unit,
    onPick: (userId: String) -> Unit,
    error: UiText? = null,
    extraItems: @Composable ColumnScope.() -> Unit = {},
) {
    Box {
        ClickableField(
            label = label,
            value = selectedName,
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
            onClick = onClick,
            error = error
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss
        ) {
            members.forEach { member ->
                DropdownMenuItem(
                    text = { Text(member.name) },
                    leadingIcon = { MemberAvatar(member) },
                    onClick = { onPick(member.userId) }
                )
            }
            extraItems()
        }
    }
}

@Composable
fun MemberAvatar(member: ExtensionMemberUi) {
    ProfilePictureView(
        filepath = member.profilePictureUrl,
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape),
        contentDescription = null
    )
}
