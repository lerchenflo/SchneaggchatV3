package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.gifts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.FieldError
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.FormDialog
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.gifts_add
import schneaggchatv3mp.composeapp.generated.resources.gifts_bought
import schneaggchatv3mp.composeapp.generated.resources.gifts_edit
import schneaggchatv3mp.composeapp.generated.resources.gifts_important
import schneaggchatv3mp.composeapp.generated.resources.gifts_link_error
import schneaggchatv3mp.composeapp.generated.resources.gifts_link_label
import schneaggchatv3mp.composeapp.generated.resources.gifts_paid_label
import schneaggchatv3mp.composeapp.generated.resources.gifts_price_label
import schneaggchatv3mp.composeapp.generated.resources.gifts_title_label
import schneaggchatv3mp.composeapp.generated.resources.save
import schneaggchatv3mp.composeapp.generated.resources.split_required_field

/** Adds or edits a present. [canMarkImportant]: only the birthday person knows what matters to them. */
@Composable
internal fun GiftEditorDialog(
    draft: GiftDraft,
    currencySymbol: String,
    canMarkImportant: Boolean,
    onAction: (GiftListAction) -> Unit,
) {
    FormDialog(
        title = stringResource(if (draft.itemId == null) Res.string.gifts_add else Res.string.gifts_edit),
        confirmText = stringResource(Res.string.save),
        onConfirm = { onAction(GiftListAction.OnSaveClick) },
        onDismiss = { onAction(GiftListAction.OnEditorDismiss) },
        confirmEnabled = draft.canSave,
        isSaving = draft.isSaving,
    ) {
        OutlinedTextField(
            value = draft.title,
            onValueChange = { onAction(GiftListAction.OnTitleChange(it)) },
            label = { Text(stringResource(Res.string.split_required_field, stringResource(Res.string.gifts_title_label))) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )
        PriceField(
            label = stringResource(Res.string.gifts_price_label),
            price = draft.price,
            currencySymbol = currencySymbol,
            onPriceChange = { onAction(GiftListAction.OnPriceChange(it)) }
        )
        OutlinedTextField(
            value = draft.link,
            onValueChange = { onAction(GiftListAction.OnLinkChange(it)) },
            label = { Text(stringResource(Res.string.gifts_link_label)) },
            isError = draft.isLinkWrong,
            supportingText = if (draft.isLinkWrong) {
                { FieldError(UiText.StringResourceText(Res.string.gifts_link_error)) }
            } else null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth()
        )
        if (canMarkImportant) {
            ImportantCheckbox(isImportant = draft.isImportant, onChange = { onAction(GiftListAction.OnImportantChange(it)) })
        }
    }
}

/** "I bought it", with the real price for the shares. */
@Composable
internal fun GiftPurchaseDialog(purchase: PurchaseDraft, currencySymbol: String, onAction: (GiftListAction) -> Unit) {
    FormDialog(
        title = stringResource(Res.string.gifts_bought),
        confirmText = stringResource(Res.string.save),
        onConfirm = { onAction(GiftListAction.OnBoughtConfirm) },
        onDismiss = { onAction(GiftListAction.OnBoughtDismiss) },
        confirmEnabled = purchase.canSave,
        isSaving = purchase.isSaving,
    ) {
        Text(text = purchase.giftTitle, style = MaterialTheme.typography.titleMedium)
        PriceField(
            label = stringResource(Res.string.gifts_paid_label),
            price = purchase.paid,
            currencySymbol = currencySymbol,
            onPriceChange = { onAction(GiftListAction.OnPaidChange(it)) }
        )
    }
}

@Composable
private fun PriceField(label: String, price: String, currencySymbol: String, onPriceChange: (String) -> Unit) {
    OutlinedTextField(
        value = price,
        onValueChange = onPriceChange,
        label = { Text(label) },
        suffix = { Text(currencySymbol) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ImportantCheckbox(isImportant: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = isImportant, role = Role.Checkbox, onValueChange = onChange)
    ) {
        Checkbox(checked = isImportant, onCheckedChange = null)
        Text(text = stringResource(Res.string.gifts_important), style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview
@Composable
private fun GiftEditorDialogPreview() {
    SchneaggchatTheme {
        GiftEditorDialog(
            draft = GiftDraft(title = "Kletterseil", price = "50", link = "kein link", isImportant = true),
            currencySymbol = "€",
            canMarkImportant = true,
            onAction = {}
        )
    }
}

@Preview
@Composable
private fun GiftPurchaseDialogPreview() {
    SchneaggchatTheme {
        GiftPurchaseDialog(purchase = PurchaseDraft(giftId = "1", giftTitle = "Kletterseil", paid = "48,50"), currencySymbol = "€", onAction = {})
    }
}
