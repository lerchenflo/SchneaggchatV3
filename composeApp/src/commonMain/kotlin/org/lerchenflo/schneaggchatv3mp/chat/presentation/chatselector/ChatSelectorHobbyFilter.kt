package org.lerchenflo.schneaggchatv3mp.chat.presentation.chatselector

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbySuggestion
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.chat_hobby_filter_active
import schneaggchatv3mp.composeapp.generated.resources.chat_hobby_filter_clear
import schneaggchatv3mp.composeapp.generated.resources.chat_hobby_filter_empty
import schneaggchatv3mp.composeapp.generated.resources.chat_hobby_filter_title
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_friend_count

/** The active hobby filter under the search bar; the ✕ removes it. */
@Composable
fun HobbyFilterChip(
    hobby: Hobby,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InputChip(
        selected = true,
        onClick = onClear,
        label = { Text(text = stringResource(Res.string.chat_hobby_filter_active, hobby.names.nameFor(currentAppLanguage()))) },
        leadingIcon = { Icon(imageVector = Icons.Default.Interests, contentDescription = null, modifier = Modifier.size(18.dp)) },
        trailingIcon = {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(Res.string.chat_hobby_filter_clear),
                modifier = Modifier.size(18.dp)
            )
        },
        modifier = modifier,
    )
}

/**
 * Picks one hobby or category from [options] (categories are bold). [showFriendCount] shows how
 * many friends match each one (the chat selector; the friend search offers the own hobbies).
 */
@Composable
fun HobbyFilterPickerDialog(
    options: List<HobbySuggestion>,
    onSelect: (hobbyId: String) -> Unit,
    onDismiss: () -> Unit,
    showFriendCount: Boolean = true,
) {
    val language = currentAppLanguage()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.chat_hobby_filter_title)) },
        text = {
            if (options.isEmpty()) {
                Text(text = stringResource(Res.string.chat_hobby_filter_empty))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(options, key = { it.hobby.id }) { option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(option.hobby.id) }
                                .padding(vertical = 12.dp)
                        ) {
                            Text(
                                text = option.hobby.names.nameFor(language),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (option.hobby.isCategory) FontWeight.SemiBold else null,
                                modifier = Modifier.weight(1f)
                            )
                            if (showFriendCount) {
                                Text(
                                    text = stringResource(Res.string.my_hobbies_friend_count, option.friendCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = stringResource(Res.string.cancel)) } },
    )
}
