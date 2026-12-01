@file:OptIn(ExperimentalLayoutApi::class)

package org.lerchenflo.schneaggchatv3mp.hobbies.presentation.myhobbies

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyLevel
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyLimits
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbySuggestion
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.OwnHobbies
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.label
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.ChangeStringDialog
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.add
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_add
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_category
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_create
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_create_title
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_favourite
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_friend_count
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_level_title
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_name_english
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_name_german
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_name_italian
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_name_vori
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_note_hint
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_note_title
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_note_too_long
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_search_hint
import schneaggchatv3mp.composeapp.generated.resources.save

/** The one dialog of [MyHobbiesScreen] that [MyHobbiesState.dialog] names. */
@Composable
internal fun MyHobbiesDialogs(
    state: MyHobbiesState,
    onAction: (MyHobbiesAction) -> Unit,
) {
    val dismiss = { onAction(MyHobbiesAction.OnDialogDismiss) }
    when (val dialog = state.dialog) {
        null -> Unit
        is MyHobbiesDialog.Picker -> HobbyPickerDialog(dialog = dialog, onAction = onAction, onDismiss = dismiss)
        is MyHobbiesDialog.AddHobby -> AddHobbyDialog(dialog = dialog, canStarMore = state.canStarMore, onAction = onAction, onDismiss = dismiss)
        is MyHobbiesDialog.EditLevel -> LevelDialog(
            selected = dialog.level,
            onSelect = { onAction(MyHobbiesAction.OnLevelSelect(it)) },
            onDismiss = dismiss
        )
        is MyHobbiesDialog.EditNote -> ChangeStringDialog(
            title = stringResource(Res.string.my_hobbies_note_title),
            oldString = dialog.storedNote.orEmpty(),
            placeholder = stringResource(Res.string.my_hobbies_note_hint),
            // A merged note over the limit can still be opened; it is only refused once changed
            maxLength = HobbyLimits.NOTE_MAX_LENGTH.takeIf { dialog.storedNote.orEmpty().length <= it },
            errorMessage = if (OwnHobbies.isNoteAllowed(old = dialog.storedNote, new = dialog.draft)) null
            else UiText.StringResourceText(Res.string.my_hobbies_note_too_long, arrayOf(HobbyLimits.NOTE_MAX_LENGTH)),
            confirmText = stringResource(Res.string.save),
            onValueChange = { onAction(MyHobbiesAction.OnNoteDraftChange(it)) },
            onDismiss = dismiss,
            updateString = {
                onAction(MyHobbiesAction.OnNoteDraftChange(it))
                onAction(MyHobbiesAction.OnNoteConfirm)
            }
        )
        is MyHobbiesDialog.CreateHobby -> CreateHobbyDialog(dialog = dialog, onAction = onAction, onDismiss = dismiss)
    }
}

/** Search field, "Add X" when nothing has that name, and the suggestions (friends' hobbies first). */
@Composable
private fun HobbyPickerDialog(
    dialog: MyHobbiesDialog.Picker,
    onAction: (MyHobbiesAction) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.my_hobbies_add)) },
        text = {
            Column {
                OutlinedTextField(
                    value = dialog.query,
                    onValueChange = { onAction(MyHobbiesAction.OnQueryChange(it)) },
                    placeholder = { Text(text = stringResource(Res.string.my_hobbies_search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (dialog.canCreate) {
                    TextButton(onClick = { onAction(MyHobbiesAction.OnCreateClick) }) {
                        Text(text = stringResource(Res.string.my_hobbies_create, dialog.query.trim()))
                    }
                }
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(dialog.suggestions, key = { it.hobby.id }) { suggestion ->
                        SuggestionRow(suggestion = suggestion, onClick = { onAction(MyHobbiesAction.OnSuggestionClick(suggestion.hobby)) })
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun SuggestionRow(suggestion: HobbySuggestion, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp)
    ) {
        Text(
            text = suggestion.hobby.names.nameFor(currentAppLanguage()),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        if (suggestion.friendCount > 0) {
            Text(
                text = stringResource(Res.string.my_hobbies_friend_count, suggestion.friendCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Level (required), optional note and star for the picked hobby. */
@Composable
private fun AddHobbyDialog(
    dialog: MyHobbiesDialog.AddHobby,
    canStarMore: Boolean,
    onAction: (MyHobbiesAction) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = dialog.hobby.names.nameFor(currentAppLanguage())) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(text = stringResource(Res.string.my_hobbies_level_title), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HobbyLevel.entries.forEach { level ->
                        FilterChip(
                            selected = dialog.level == level,
                            onClick = { onAction(MyHobbiesAction.OnAddLevelSelect(level)) },
                            label = { Text(text = level.label()) },
                        )
                    }
                }
                OutlinedTextField(
                    value = dialog.note,
                    onValueChange = { onAction(MyHobbiesAction.OnAddNoteChange(it)) },
                    label = { Text(text = stringResource(Res.string.my_hobbies_note_title)) },
                    placeholder = { Text(text = stringResource(Res.string.my_hobbies_note_hint)) },
                    supportingText = { Text(text = "${dialog.note.length} / ${HobbyLimits.NOTE_MAX_LENGTH}") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StarButton(
                        favourite = dialog.favourite,
                        enabled = dialog.favourite || canStarMore,
                        onClick = { onAction(MyHobbiesAction.OnAddFavouriteToggle) }
                    )
                    Text(text = stringResource(Res.string.my_hobbies_favourite))
                }
            }
        },
        confirmButton = {
            Button(onClick = { onAction(MyHobbiesAction.OnAddConfirm) }, enabled = dialog.level != null) {
                Text(text = stringResource(Res.string.add))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun LevelDialog(
    selected: HobbyLevel,
    onSelect: (HobbyLevel) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.my_hobbies_level_title)) },
        text = {
            Column {
                HobbyLevel.entries.forEach { level ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(level) }
                    ) {
                        RadioButton(selected = level == selected, onClick = { onSelect(level) })
                        Text(text = level.label())
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = stringResource(Res.string.cancel)) } },
    )
}

/** "Add X": category and the names; English is required, Vorarlberg only with a German name. */
@Composable
private fun CreateHobbyDialog(
    dialog: MyHobbiesDialog.CreateHobby,
    onAction: (MyHobbiesAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val language = currentAppLanguage()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.my_hobbies_create_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(text = stringResource(Res.string.my_hobbies_category), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    dialog.categories.forEach { category ->
                        FilterChip(
                            selected = dialog.categoryId == category.id,
                            onClick = { onAction(MyHobbiesAction.OnCreateCategorySelect(category.id)) },
                            label = { Text(text = category.names.nameFor(language)) },
                        )
                    }
                }
                NameField(stringResource(Res.string.my_hobbies_name_english), dialog.nameEnglish) {
                    onAction(MyHobbiesAction.OnCreateNameChange(CreateNameField.ENGLISH, it))
                }
                NameField(stringResource(Res.string.my_hobbies_name_german), dialog.nameGerman) {
                    onAction(MyHobbiesAction.OnCreateNameChange(CreateNameField.GERMAN, it))
                }
                NameField(stringResource(Res.string.my_hobbies_name_italian), dialog.nameItalian) {
                    onAction(MyHobbiesAction.OnCreateNameChange(CreateNameField.ITALIAN, it))
                }
                NameField(stringResource(Res.string.my_hobbies_name_vori), dialog.nameVori, enabled = dialog.nameGerman.isNotBlank() || dialog.nameVori.isNotBlank()) {
                    onAction(MyHobbiesAction.OnCreateNameChange(CreateNameField.VORI, it))
                }
            }
        },
        confirmButton = {
            Button(onClick = { onAction(MyHobbiesAction.OnCreateConfirm) }, enabled = dialog.canSave) {
                Text(text = stringResource(Res.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun NameField(label: String, value: String, enabled: Boolean = true, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        singleLine = true,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth()
    )
}
