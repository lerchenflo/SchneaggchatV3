package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionType
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionSettings
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.route.RouteTransportMode
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.route.RouteTransportModePicker
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.split.DEFAULT_SPLIT_CURRENCY
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.TitleMenuItem
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.delete
import schneaggchatv3mp.composeapp.generated.resources.gifts_birthday_person
import schneaggchatv3mp.composeapp.generated.resources.group_extension_create
import schneaggchatv3mp.composeapp.generated.resources.group_extension_create_title
import schneaggchatv3mp.composeapp.generated.resources.group_extension_currency
import schneaggchatv3mp.composeapp.generated.resources.group_extension_currency_hint
import schneaggchatv3mp.composeapp.generated.resources.group_extension_delete
import schneaggchatv3mp.composeapp.generated.resources.group_extension_delete_confirm
import schneaggchatv3mp.composeapp.generated.resources.group_extension_rename
import schneaggchatv3mp.composeapp.generated.resources.group_extension_title_label
import schneaggchatv3mp.composeapp.generated.resources.route_transport_default

private const val CURRENCY_CODE_LENGTH = 3

/**
 * Asks for the title of a new extension of [type] and for the settings of that type. [members]: the chat's,
 * one of them gets the presents of a GIFT_LIST.
 * Create stays disabled until the input is valid, so there is no error text to show.
 */
@Composable
fun AddExtensionDialog(
    type: ChatExtensionType,
    members: List<ExtensionMemberUi>,
    onDismiss: () -> Unit,
    onCreate: (title: String, settings: ExtensionSettings) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var currency by rememberSaveable { mutableStateOf(DEFAULT_SPLIT_CURRENCY) }
    var birthdayUserId by rememberSaveable { mutableStateOf<String?>(null) }
    var transportMode by rememberSaveable { mutableStateOf(RouteTransportMode.DEFAULT) }

    val hasCurrency = type == ChatExtensionType.SPLIT || type == ChatExtensionType.GIFT_LIST
    val isValid = validateExtensionTitle(title.trim()) == null &&
        (!hasCurrency || currency.length == CURRENCY_CODE_LENGTH) &&
        (type != ChatExtensionType.GIFT_LIST || birthdayUserId != null)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.group_extension_create_title, type.toUiText().asString())) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(MAX_EXTENSION_TITLE_LENGTH) },
                    label = { Text(stringResource(Res.string.group_extension_title_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                if (type == ChatExtensionType.GIFT_LIST) {
                    BirthdayPersonPicker(members = members, selectedUserId = birthdayUserId, onPick = { birthdayUserId = it })
                }

                if (hasCurrency) {
                    OutlinedTextField(
                        value = currency,
                        onValueChange = { input ->
                            currency = input.filter { it.isLetter() }.uppercase().take(CURRENCY_CODE_LENGTH)
                        },
                        label = { Text(stringResource(Res.string.group_extension_currency)) },
                        supportingText = { Text(stringResource(Res.string.group_extension_currency_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (type == ChatExtensionType.ROUTE_PLANNER) {
                    RouteTransportModePicker(
                        label = stringResource(Res.string.route_transport_default),
                        selected = transportMode,
                        onSelect = { transportMode = it },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = isValid,
                onClick = {
                    val settings = when (type) {
                        ChatExtensionType.SPLIT -> ExtensionSettings.Split(currency = currency)
                        ChatExtensionType.ROUTE_PLANNER -> ExtensionSettings.Route(transportMode = transportMode.name)
                        ChatExtensionType.GIFT_LIST -> ExtensionSettings.GiftList(birthdayUserId = birthdayUserId.orEmpty(), currency = currency)
                        ChatExtensionType.SHARED_TEXT,
                        ChatExtensionType.QUOTES -> ExtensionSettings.None
                    }
                    onCreate(title.trim(), settings)
                }
            ) {
                Text(stringResource(Res.string.group_extension_create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        }
    )
}

@Composable
private fun BirthdayPersonPicker(members: List<ExtensionMemberUi>, selectedUserId: String?, onPick: (String) -> Unit) {
    var isMenuOpen by remember { mutableStateOf(false) }
    MemberPickerField(
        label = stringResource(Res.string.gifts_birthday_person),
        selectedName = members.find { it.userId == selectedUserId }?.name.orEmpty(),
        members = members,
        expanded = isMenuOpen,
        onClick = { isMenuOpen = true },
        onDismiss = { isMenuOpen = false },
        onPick = { userId ->
            isMenuOpen = false
            onPick(userId)
        }
    )
}

/** Asks before one entry of an extension is deleted, for every member of the chat. */
@Composable
fun DeleteEntryDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        }
    )
}

/** Asks before an extension is deleted with all its entries, for every member of the group. */
@Composable
fun DeleteExtensionDialog(
    title: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.group_extension_delete)) },
        text = { Text(stringResource(Res.string.group_extension_delete_confirm, title)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(Res.string.delete),
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        }
    )
}

/** Items of the ⋮ of an extension screen: rename for every member, delete only when [canDelete]. */
@Composable
fun extensionMenuItems(
    canDelete: Boolean,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
): List<TitleMenuItem> {
    val rename = TitleMenuItem(
        text = stringResource(Res.string.group_extension_rename),
        icon = Icons.Default.Edit,
        onClick = onRenameClick
    )
    if (!canDelete) return listOf(rename)

    return listOf(
        rename,
        TitleMenuItem(
            text = stringResource(Res.string.group_extension_delete),
            icon = Icons.Default.Delete,
            onClick = onDeleteClick,
            isDestructive = true
        )
    )
}
