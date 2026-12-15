@file:OptIn(ExperimentalLayoutApi::class)

package org.lerchenflo.schneaggchatv3mp.tags.presentation.aboutme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.toUiText
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.label
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.UserButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.GermanTagHint
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.ChangeStringDialog
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.FormDialog
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.KeyboardSafeDialog
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.KeyboardSafeDialogTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.VisibilityDialog
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.SearchPillTextField
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.tags.domain.OwnTags
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLimits
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.about_me_add_hint
import schneaggchatv3mp.composeapp.generated.resources.about_me_add_hint_level
import schneaggchatv3mp.composeapp.generated.resources.about_me_create_daily_limit
import schneaggchatv3mp.composeapp.generated.resources.about_me_create_english_missing
import schneaggchatv3mp.composeapp.generated.resources.about_me_create_german_missing
import schneaggchatv3mp.composeapp.generated.resources.about_me_create_hint
import schneaggchatv3mp.composeapp.generated.resources.about_me_create_parent_hint
import schneaggchatv3mp.composeapp.generated.resources.about_me_create_title
import schneaggchatv3mp.composeapp.generated.resources.about_me_edit_hint
import schneaggchatv3mp.composeapp.generated.resources.about_me_favourite
import schneaggchatv3mp.composeapp.generated.resources.about_me_level_title
import schneaggchatv3mp.composeapp.generated.resources.about_me_name_english
import schneaggchatv3mp.composeapp.generated.resources.about_me_name_german
import schneaggchatv3mp.composeapp.generated.resources.about_me_name_italian
import schneaggchatv3mp.composeapp.generated.resources.about_me_name_vori
import schneaggchatv3mp.composeapp.generated.resources.about_me_note_hint
import schneaggchatv3mp.composeapp.generated.resources.about_me_note_title
import schneaggchatv3mp.composeapp.generated.resources.about_me_note_too_long
import schneaggchatv3mp.composeapp.generated.resources.about_me_remove
import schneaggchatv3mp.composeapp.generated.resources.add
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.save
import schneaggchatv3mp.composeapp.generated.resources.search_friend
import schneaggchatv3mp.composeapp.generated.resources.tag_group_visibility_title
import schneaggchatv3mp.composeapp.generated.resources.tag_partner_link
import schneaggchatv3mp.composeapp.generated.resources.tag_partner_link_info
import schneaggchatv3mp.composeapp.generated.resources.tag_partner_no_friends
import schneaggchatv3mp.composeapp.generated.resources.tag_visibility_info

/** The one dialog of [AboutMeScreen] that [AboutMeState.dialog] names. */
@Composable
internal fun AboutMeDialogs(
    state: AboutMeState,
    onAction: (AboutMeAction) -> Unit,
) {
    val dismiss = { onAction(AboutMeAction.OnDialogDismiss) }
    when (val dialog = state.dialog) {
        null -> Unit
        is AboutMeDialog.TagDetails -> TagDetailsDialog(dialog = dialog, canStarMore = state.canStarMore, onAction = onAction, onDismiss = dismiss)
        is AboutMeDialog.EditLevel -> LevelDialog(
            selected = dialog.level,
            onSelect = { onAction(AboutMeAction.OnLevelSelect(it)) },
            onDismiss = dismiss
        )
        is AboutMeDialog.EditNote -> ChangeStringDialog(
            title = stringResource(Res.string.about_me_note_title),
            oldString = dialog.storedNote.orEmpty(),
            placeholder = stringResource(Res.string.about_me_note_hint),
            // A merged note over the limit can still be opened; it is only refused once changed
            maxLength = TagLimits.NOTE_MAX_LENGTH.takeIf { dialog.storedNote.orEmpty().length <= it },
            errorMessage = if (OwnTags.isNoteAllowed(old = dialog.storedNote, new = dialog.draft)) null
            else UiText.StringResourceText(Res.string.about_me_note_too_long, arrayOf(TagLimits.NOTE_MAX_LENGTH)),
            confirmText = stringResource(Res.string.save),
            onValueChange = { onAction(AboutMeAction.OnNoteDraftChange(it)) },
            onDismiss = dismiss,
            updateString = {
                onAction(AboutMeAction.OnNoteDraftChange(it))
                onAction(AboutMeAction.OnNoteConfirm)
            }
        )
        is AboutMeDialog.PickTagParent -> TagParentDialog(parents = dialog.parents, onAction = onAction, onDismiss = dismiss)
        is AboutMeDialog.CreateTag -> CreateTagDialog(dialog = dialog, onAction = onAction, onDismiss = dismiss)
        is AboutMeDialog.PartnerPicker -> PartnerPickerDialog(dialog = dialog, onAction = onAction, onDismiss = dismiss)
        is AboutMeDialog.GroupVisibility -> VisibilityDialog(
            current = dialog.current,
            onConfirm = { onAction(AboutMeAction.OnGroupVisibilitySelect(it)) },
            onDismiss = dismiss,
            title = stringResource(Res.string.tag_group_visibility_title, dialog.group.names.nameFor(currentAppLanguage())),
            info = stringResource(Res.string.tag_visibility_info),
        )
    }
}

/**
 * Level (required where the group has levels), optional note and star (normal groups) of a tag
 * tapped in the picker; one that is already on the profile can be removed here too.
 */
@Composable
private fun TagDetailsDialog(
    dialog: AboutMeDialog.TagDetails,
    canStarMore: Boolean,
    onAction: (AboutMeAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val isOnProfile = dialog.stored != null
    val hint = when {
        isOnProfile -> Res.string.about_me_edit_hint
        dialog.needsLevel -> Res.string.about_me_add_hint_level
        else -> Res.string.about_me_add_hint
    }
    FormDialog(
        title = dialog.tag.names.nameFor(currentAppLanguage()),
        confirmText = stringResource(if (isOnProfile) Res.string.save else Res.string.add),
        onConfirm = { onAction(AboutMeAction.OnDetailsConfirm) },
        onDismiss = onDismiss,
        confirmEnabled = dialog.canConfirm,
        problem = if (dialog.isNoteAllowed) null else stringResource(Res.string.about_me_note_too_long, TagLimits.NOTE_MAX_LENGTH),
    ) {
        HintText(text = stringResource(hint))
        if (dialog.needsLevel) {
            Text(text = stringResource(Res.string.about_me_level_title), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TagLevel.entries.forEach { level ->
                    FilterChip(
                        selected = dialog.level == level,
                        onClick = { onAction(AboutMeAction.OnDetailsLevelSelect(level)) },
                        label = { Text(text = level.label()) },
                    )
                }
            }
        }
        OutlinedTextField(
            value = dialog.note,
            onValueChange = { onAction(AboutMeAction.OnDetailsNoteChange(it)) },
            label = { Text(text = stringResource(Res.string.about_me_note_title)) },
            placeholder = { Text(text = stringResource(Res.string.about_me_note_hint)) },
            supportingText = { Text(text = "${dialog.note.length} / ${TagLimits.NOTE_MAX_LENGTH}") },
            isError = !dialog.isNoteAllowed,
            modifier = Modifier.fillMaxWidth()
        )
        if (dialog.hasStar) Row(verticalAlignment = Alignment.CenterVertically) {
            StarButton(
                favourite = dialog.favourite,
                enabled = dialog.canToggleStar(canStarMore),
                onClick = { onAction(AboutMeAction.OnDetailsFavouriteToggle) }
            )
            Text(text = stringResource(Res.string.about_me_favourite))
        }
        if (isOnProfile) RemoveTagButton(onClick = { onAction(AboutMeAction.OnDetailsRemoveClick) })
    }
}

@Composable
private fun RemoveTagButton(onClick: () -> Unit) {
    TextButton(onClick = onClick, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
        Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
        Text(text = stringResource(Res.string.about_me_remove))
    }
}

@Composable
private fun LevelDialog(
    selected: TagLevel,
    onSelect: (TagLevel) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.about_me_level_title)) },
        text = {
            Column {
                TagLevel.entries.forEach { level ->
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

/** Where the new tag goes: every group users may add to, its branches indented below it. */
@Composable
private fun TagParentDialog(
    parents: List<Tag>,
    onAction: (AboutMeAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val language = currentAppLanguage()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.about_me_create_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                HintText(text = stringResource(Res.string.about_me_create_parent_hint), modifier = Modifier.padding(bottom = 8.dp))
                parents.forEach { parent ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAction(AboutMeAction.OnCreateParentSelect(parent.id)) }
                            .padding(start = if (parent.isCategory) 0.dp else 24.dp, top = 12.dp, bottom = 12.dp)
                    ) {
                        Text(
                            text = parent.names.nameFor(language),
                            style = if (parent.isCategory) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                        )
                        GermanTagHint(names = parent.names, language = language)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = stringResource(Res.string.cancel)) } },
    )
}

/** A new tag's names; English is required, Vorarlberg only with a German name. */
@Composable
private fun CreateTagDialog(
    dialog: AboutMeDialog.CreateTag,
    onAction: (AboutMeAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val language = currentAppLanguage()
    val markedMissing = dialog.missing.takeIf { dialog.showMissing }
    FormDialog(
        title = stringResource(Res.string.about_me_create_title),
        confirmText = stringResource(Res.string.save),
        onConfirm = { onAction(AboutMeAction.OnCreateConfirm) },
        onDismiss = onDismiss,
        isSaving = dialog.isSaving,
        problem = dialog.problemText()?.asString(),
    ) {
        Text(
            text = listOfNotNull(dialog.parentGroup, dialog.parent).joinToString(" › ") { it.names.nameFor(language) },
            style = MaterialTheme.typography.titleSmall,
        )
        HintText(text = stringResource(Res.string.about_me_create_hint))
        NameField(stringResource(Res.string.about_me_name_english), dialog.nameEnglish, isError = markedMissing == CreateTagMissing.ENGLISH_NAME) {
            onAction(AboutMeAction.OnCreateNameChange(CreateNameField.ENGLISH, it))
        }
        NameField(stringResource(Res.string.about_me_name_german), dialog.nameGerman, isError = markedMissing == CreateTagMissing.GERMAN_NAME) {
            onAction(AboutMeAction.OnCreateNameChange(CreateNameField.GERMAN, it))
        }
        NameField(stringResource(Res.string.about_me_name_italian), dialog.nameItalian) {
            onAction(AboutMeAction.OnCreateNameChange(CreateNameField.ITALIAN, it))
        }
        NameField(stringResource(Res.string.about_me_name_vori), dialog.nameVori, enabled = dialog.nameGerman.isNotBlank() || dialog.nameVori.isNotBlank()) {
            onAction(AboutMeAction.OnCreateNameChange(CreateNameField.VORI, it))
        }
    }
}

/** What stops the save: the first missing entry once Save was tapped, else why the last save failed. */
private fun AboutMeDialog.CreateTag.problemText(): UiText? {
    val missingText = when (missing.takeIf { showMissing }) {
        CreateTagMissing.ENGLISH_NAME -> Res.string.about_me_create_english_missing
        CreateTagMissing.GERMAN_NAME -> Res.string.about_me_create_german_missing
        null -> null
    }
    return when {
        missingText != null -> UiText.StringResourceText(missingText)
        error.isDailyTagLimit() -> UiText.StringResourceText(Res.string.about_me_create_daily_limit)
        else -> error?.toUiText()
    }
}

/** The server's limit of new tags per day; its general rate limit also answers 429, but with a wait time. */
private fun DataError?.isDailyTagLimit(): Boolean = this is DataError.TooManyRequests && retryAfter == null

/** Explains what a dialog does and how to go on. */
@Composable
private fun HintText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun NameField(
    label: String,
    value: String,
    enabled: Boolean = true,
    isError: Boolean = false,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        singleLine = true,
        enabled = enabled,
        isError = isError,
        modifier = Modifier.fillMaxWidth()
    )
}

/** Friends to link as partner, as in the chat list; the name only shows to others once both link each other. */
@Composable
private fun PartnerPickerDialog(
    dialog: AboutMeDialog.PartnerPicker,
    onAction: (AboutMeAction) -> Unit,
    onDismiss: () -> Unit,
) {
    KeyboardSafeDialog(onDismiss = onDismiss) {
        LazyColumn(
            // Keeps the height of the whole list, so the dialog doesn't shrink with every typed letter
            modifier = Modifier.weight(1f, fill = false).heightIn(min = FRIEND_ROW_HEIGHT * dialog.friends.size)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeyboardSafeDialogTitle(text = stringResource(Res.string.tag_partner_link))
                    HintText(text = stringResource(if (dialog.friends.isEmpty()) Res.string.tag_partner_no_friends else Res.string.tag_partner_link_info))
                    if (dialog.friends.isNotEmpty()) SearchPillTextField(
                        value = dialog.query,
                        onValueChange = { onAction(AboutMeAction.OnPartnerQueryChange(it)) },
                        placeholder = stringResource(Res.string.search_friend),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            items(dialog.matches, key = { it.id }) { friend ->
                UserButton(
                    ownId = dialog.ownId,
                    chat = friend,
                    showNotiIcons = false,
                    onClickGes = { friend.partnerUserId?.let { onAction(AboutMeAction.OnPartnerSelect(it)) } },
                )
            }
        }
    }
}

/** The height of a [UserButton] with its padding. */
private val FRIEND_ROW_HEIGHT = 72.dp
