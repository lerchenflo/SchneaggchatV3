package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.gifts

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.gifts.MAX_GIFT_PRICE_CENTS
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.gifts.parseGiftLink
import org.lerchenflo.schneaggchatv3mp.utilities.format.parseAmountToCents

@Stable
data class GiftListState(
    val title: String = "",
    val birthdayPersonName: String = "",
    /** The own user gets the presents, so everything about who gives what stays hidden. */
    val isBirthdayPerson: Boolean = false,
    val gifts: List<GiftUi> = emptyList(),
    val currencySymbol: String = "",
    /** Null = the add / edit dialog is closed */
    val draft: GiftDraft? = null,
    /** Null = the "I bought it" dialog is closed */
    val purchase: PurchaseDraft? = null,
    /** Null = nothing is about to be deleted */
    val giftIdToDelete: String? = null,
    /** Waiting for the server's answer to a tap */
    val busyGiftIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    /** Loaded, but the extension is gone (deleted or never synced) */
    val extensionMissing: Boolean = false,
)

data class GiftUi(
    val itemId: String,
    val title: String,
    val addedByName: String,
    /** The estimate for the birthday person, even when the real price is known. */
    val priceText: String?,
    val link: String?,
    val isImportant: Boolean,
    val participantCount: Int,
    val canEdit: Boolean,
    val canDelete: Boolean,
    /** Null for the birthday person. */
    val givers: GiftGiversUi?,
)

data class GiftGiversUi(
    val names: List<String>,
    /** Null without a price, or while nobody is in */
    val shareText: String?,
    val isIn: Boolean,
    /** Null = nobody has bought it yet */
    val boughtByName: String?,
    val isBoughtByMe: Boolean,
)

/** What the user typed in the add / edit dialog. */
data class GiftDraft(
    /** Null = a new present */
    val itemId: String? = null,
    val title: String = "",
    val price: String = "",
    val link: String = "",
    val isImportant: Boolean = false,
    val isSaving: Boolean = false,
) {
    val isLinkWrong: Boolean get() = link.isNotBlank() && parseGiftLink(link) == null

    val canSave: Boolean get() = title.isNotBlank() && !isLinkWrong && isPriceAllowed(price)
}

data class PurchaseDraft(
    val giftId: String,
    val giftTitle: String,
    val paid: String = "",
    val isSaving: Boolean = false,
) {
    val canSave: Boolean get() = isPriceAllowed(paid)
}

/** Blank: no price. */
private fun isPriceAllowed(text: String): Boolean =
    text.isBlank() || parseAmountToCents(text).let { it != null && it <= MAX_GIFT_PRICE_CENTS }

sealed interface GiftListAction {
    data object OnBackClick : GiftListAction

    data object OnAddClick : GiftListAction
    data class OnEditClick(val giftId: String) : GiftListAction
    data class OnTitleChange(val title: String) : GiftListAction
    data class OnPriceChange(val price: String) : GiftListAction
    data class OnLinkChange(val link: String) : GiftListAction
    data class OnImportantChange(val isImportant: Boolean) : GiftListAction
    data object OnSaveClick : GiftListAction
    data object OnEditorDismiss : GiftListAction

    data class OnDeleteClick(val giftId: String) : GiftListAction
    data object OnDeleteConfirm : GiftListAction
    data object OnDeleteDismiss : GiftListAction

    /** In or out again. */
    data class OnParticipateClick(val giftId: String) : GiftListAction

    data class OnBoughtClick(val giftId: String) : GiftListAction
    data class OnPaidChange(val paid: String) : GiftListAction
    data object OnBoughtConfirm : GiftListAction
    data object OnBoughtDismiss : GiftListAction
    data class OnBoughtUndoClick(val giftId: String) : GiftListAction
}
