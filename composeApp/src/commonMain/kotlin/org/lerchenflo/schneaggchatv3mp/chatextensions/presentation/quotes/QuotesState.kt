package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.quotes

import androidx.compose.runtime.Stable
import kotlinx.datetime.LocalDateTime
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.quotes.QuotePerson
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.ExtensionMemberUi

@Stable
data class QuotesState(
    val title: String = "",
    /** Newest first */
    val quotes: List<QuoteUi> = emptyList(),
    /** Everybody who was quoted, most quotes first */
    val people: List<QuotedPersonUi> = emptyList(),
    /** Null = quotes of everybody */
    val selectedPerson: QuotePerson? = null,
    /** Chat members who can be picked as the one who said it */
    val members: List<ExtensionMemberUi> = emptyList(),
    /** Null = the add / edit dialog is closed */
    val draft: QuoteDraft? = null,
    val isDeleteDialogVisible: Boolean = false,
    /** Null = the random quote popup is closed */
    val randomQuoteId: String? = null,
    val isLoading: Boolean = true,
    /** Loaded, but the extension is gone (deleted or never synced) */
    val extensionMissing: Boolean = false,
) {
    val shownQuotes: List<QuoteUi>
        get() = if (selectedPerson == null) quotes else quotes.filter { it.person == selectedPerson }

    /** Also of someone who is no longer in the chat, so not in [members]. */
    val nameOfEditedMember: String
        get() = draft?.saidByUserId?.let { userId ->
            members.find { it.userId == userId }?.name ?: people.find { it.person == QuotePerson.Member(userId) }?.name
        }.orEmpty()

    val randomQuote: QuoteUi? get() = shownQuotes.find { it.itemId == randomQuoteId }
}

data class QuoteUi(
    val itemId: String,
    val text: String,
    val person: QuotePerson,
    val personName: String,
    val context: String?,
    val dateText: String,
)

data class QuotedPersonUi(
    val person: QuotePerson,
    val name: String,
    val quoteCount: Int,
)

/** What the user typed in the add / edit dialog. */
data class QuoteDraft(
    /** Null = a new quote */
    val itemId: String? = null,
    val text: String = "",
    val saidByUserId: String? = null,
    /** Someone outside the chat said it: [otherName] counts instead of [saidByUserId]. */
    val isSaidByOther: Boolean = false,
    val otherName: String = "",
    val saidAt: LocalDateTime,
    val context: String = "",
    val canDelete: Boolean = false,
    val isSaving: Boolean = false,
) {
    val canSave: Boolean
        get() = text.isNotBlank() && if (isSaidByOther) otherName.isNotBlank() else saidByUserId != null
}

sealed interface QuotesAction {
    data object OnBackClick : QuotesAction
    data class OnPersonSelect(val person: QuotePerson?) : QuotesAction

    data object OnAddClick : QuotesAction
    data class OnQuoteClick(val itemId: String) : QuotesAction

    data class OnTextChange(val text: String) : QuotesAction
    data class OnMemberPick(val userId: String) : QuotesAction
    data object OnOtherPersonPick : QuotesAction
    data class OnOtherNameChange(val name: String) : QuotesAction
    data class OnSaidAtChange(val saidAt: LocalDateTime) : QuotesAction
    data class OnContextChange(val context: String) : QuotesAction
    data object OnSaveClick : QuotesAction
    data object OnEditorDismiss : QuotesAction

    data object OnDeleteClick : QuotesAction
    data object OnDeleteConfirm : QuotesAction
    data object OnDeleteDismiss : QuotesAction

    /** Opens the popup, and shows another quote while it is open. */
    data object OnRandomClick : QuotesAction
    data object OnRandomDismiss : QuotesAction
}
