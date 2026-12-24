package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.quotes

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.quotes.MAX_QUOTE_LENGTH
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.ClickableField
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.ExtensionMemberUi
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.MemberPickerField
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.DateTimePickerPopup
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.FormDialog
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToString
import org.lerchenflo.schneaggchatv3mp.utilities.format.nowToTheMinute
import org.lerchenflo.schneaggchatv3mp.utilities.format.toEpochMillis
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.delete
import schneaggchatv3mp.composeapp.generated.resources.quotes_add
import schneaggchatv3mp.composeapp.generated.resources.quotes_context_label
import schneaggchatv3mp.composeapp.generated.resources.quotes_edit
import schneaggchatv3mp.composeapp.generated.resources.quotes_name_label
import schneaggchatv3mp.composeapp.generated.resources.quotes_said_at_label
import schneaggchatv3mp.composeapp.generated.resources.quotes_said_by_label
import schneaggchatv3mp.composeapp.generated.resources.quotes_someone_else
import schneaggchatv3mp.composeapp.generated.resources.quotes_text_label
import schneaggchatv3mp.composeapp.generated.resources.save
import schneaggchatv3mp.composeapp.generated.resources.split_required_field

/** From here on the text field shows how much room is left. */
private const val COUNTER_FROM_LENGTH = MAX_QUOTE_LENGTH - 100

/** Adds or edits a quote. [savedName] is the name of the picked member. */
@Composable
fun QuoteEditorDialog(
    draft: QuoteDraft,
    members: List<ExtensionMemberUi>,
    savedName: String,
    onAction: (QuotesAction) -> Unit,
) {
    val isNew = draft.itemId == null
    FormDialog(
        title = stringResource(if (isNew) Res.string.quotes_add else Res.string.quotes_edit),
        confirmText = stringResource(Res.string.save),
        onConfirm = { onAction(QuotesAction.OnSaveClick) },
        onDismiss = { onAction(QuotesAction.OnEditorDismiss) },
        confirmEnabled = draft.canSave,
        isSaving = draft.isSaving,
    ) {
        QuoteTextField(text = draft.text, onTextChange = { onAction(QuotesAction.OnTextChange(it)) })
        SaidByFields(draft = draft, members = members, memberName = savedName, onAction = onAction)
        SaidAtField(saidAt = draft.saidAt, onPick = { onAction(QuotesAction.OnSaidAtChange(it)) })
        OutlinedTextField(
            value = draft.context,
            onValueChange = { onAction(QuotesAction.OnContextChange(it)) },
            label = { Text(stringResource(Res.string.quotes_context_label)) },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )
        if (draft.canDelete) {
            DeleteQuoteButton(enabled = !draft.isSaving, onClick = { onAction(QuotesAction.OnDeleteClick) })
        }
    }
}

@Composable
private fun QuoteTextField(text: String, onTextChange: (String) -> Unit) {
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        label = { Text(stringResource(Res.string.split_required_field, stringResource(Res.string.quotes_text_label))) },
        supportingText = if (text.length >= COUNTER_FROM_LENGTH) {
            { Text("${text.length} / $MAX_QUOTE_LENGTH") }
        } else null,
        minLines = 2,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun SaidByFields(
    draft: QuoteDraft,
    members: List<ExtensionMemberUi>,
    memberName: String,
    onAction: (QuotesAction) -> Unit,
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val someoneElse = stringResource(Res.string.quotes_someone_else)

    MemberPickerField(
        label = stringResource(Res.string.split_required_field, stringResource(Res.string.quotes_said_by_label)),
        selectedName = if (draft.isSaidByOther) someoneElse else memberName,
        members = members,
        expanded = isMenuOpen,
        onClick = { isMenuOpen = true },
        onDismiss = { isMenuOpen = false },
        onPick = { userId ->
            isMenuOpen = false
            onAction(QuotesAction.OnMemberPick(userId))
        },
        extraItems = {
            DropdownMenuItem(
                text = { Text(someoneElse) },
                leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                onClick = {
                    isMenuOpen = false
                    onAction(QuotesAction.OnOtherPersonPick)
                }
            )
        }
    )
    if (draft.isSaidByOther) {
        OutlinedTextField(
            value = draft.otherName,
            onValueChange = { onAction(QuotesAction.OnOtherNameChange(it)) },
            label = { Text(stringResource(Res.string.split_required_field, stringResource(Res.string.quotes_name_label))) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SaidAtField(saidAt: LocalDateTime, onPick: (LocalDateTime) -> Unit) {
    var isPickerOpen by remember { mutableStateOf(false) }
    val label = stringResource(Res.string.quotes_said_at_label)

    ClickableField(
        label = label,
        value = millisToString(saidAt.toEpochMillis(), QUOTE_DATE_FORMAT),
        trailingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null) },
        onClick = { isPickerOpen = true }
    )
    if (isPickerOpen) {
        DateTimePickerPopup(
            initialDateTime = saidAt,
            maxDateTime = nowToTheMinute(),
            title = label,
            onConfirm = {
                isPickerOpen = false
                onPick(it)
            },
            onDismiss = { isPickerOpen = false }
        )
    }
}

@Composable
private fun DeleteQuoteButton(enabled: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
    ) {
        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(Res.string.delete))
    }
}

@Preview
@Composable
private fun QuoteEditorDialogPreview() {
    SchneaggchatTheme {
        QuoteEditorDialog(
            draft = QuoteDraft(
                itemId = "1",
                text = "Des goht scho.",
                isSaidByOther = true,
                otherName = "Oma",
                saidAt = LocalDateTime(2026, 12, 20, 9, 41),
                canDelete = true,
            ),
            members = emptyList(),
            savedName = "",
            onAction = {}
        )
    }
}
