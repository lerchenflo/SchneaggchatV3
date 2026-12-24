package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.quotes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.isSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMember
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtension
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionRepository
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionItemData.Quote
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.canDeleteItem
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.quotes.MAX_QUOTE_CONTEXT_LENGTH
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.quotes.MAX_QUOTE_LENGTH
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.quotes.MAX_QUOTE_NAME_LENGTH
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.quotes.SavedQuote
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.quotes.randomOtherThan
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.quotes.toQuotesNewestFirst
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.ExtensionMemberUi
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.resolveExtensionMembers
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToLocalDateTime
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToString
import org.lerchenflo.schneaggchatv3mp.utilities.format.nowToTheMinute
import org.lerchenflo.schneaggchatv3mp.utilities.format.toEpochMillis

internal const val QUOTE_DATE_FORMAT = "dd.MM.yyyy HH:mm"

/** Backs the quotes screen: the list with its person filter, the add / edit dialog and the random quote. */
class QuotesViewModel(
    private val errorChannel: ErrorChannel,
    private val chatExtensionRepository: ChatExtensionRepository,
    private val chatRepository: ChatRepository,
    private val userIdentityRepository: UserIdentityRepository,
    private val navigator: Navigator,

    private val extensionId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(QuotesState())
    val state = _state.asStateFlow()

    private val ownId = SessionCache.requireLoggedIn()?.userId

    private data class QuotesSource(
        val extension: ChatExtension,
        val chatMembers: List<ChatMember>,
    ) {
        val quotes: List<SavedQuote> = extension.items.toQuotesNewestFirst()
    }

    private var source: QuotesSource? = null

    init {
        observeQuotes()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeQuotes() {
        viewModelScope.launch {
            chatExtensionRepository.getExtensionFlow(extensionId)
                .flatMapLatest { extension ->
                    if (extension == null) return@flatMapLatest flowOf(null)
                    chatRepository.getChatByIdFlow(extension.chatId).map { chat ->
                        QuotesSource(extension, chat?.members.orEmpty())
                    }
                }
                .collect { newSource ->
                    source = newSource
                    if (newSource == null) {
                        _state.value = QuotesState(isLoading = false, extensionMissing = true)
                    } else {
                        showQuotes(newSource)
                    }
                }
        }
    }

    private suspend fun showQuotes(source: QuotesSource) {
        val memberIds = source.chatMembers.map { it.userId }
        // Former members keep their name on what they said
        val everybody = resolveExtensionMembers(
            userIds = memberIds + source.quotes.mapNotNull { it.quote.saidByUserId },
            userIdentityRepository = userIdentityRepository,
            ownId = ownId,
        )
        val quotes = source.quotes.toUi(everybody)
        val people = quotes.countByPerson()

        _state.update { previous ->
            previous.copy(
                title = source.extension.title,
                quotes = quotes,
                people = people,
                selectedPerson = previous.selectedPerson.takeIf { selected -> people.any { it.person == selected } },
                members = everybody.filter { it.userId in memberIds },
                isLoading = false,
                extensionMissing = false,
            )
        }
    }

    private fun List<SavedQuote>.toUi(everybody: List<ExtensionMemberUi>): List<QuoteUi> {
        val nameOf = everybody.associate { it.userId to it.name }
        return map { saved ->
            QuoteUi(
                itemId = saved.itemId,
                text = saved.quote.text,
                person = saved.person,
                personName = saved.quote.saidByUserId?.let { nameOf[it] } ?: saved.quote.saidByName.orEmpty(),
                context = saved.quote.context?.takeIf { it.isNotBlank() },
                dateText = millisToString(saved.saidAt, QUOTE_DATE_FORMAT),
            )
        }
    }

    private fun List<QuoteUi>.countByPerson(): List<QuotedPersonUi> = groupBy { it.person }
        .map { (person, quotes) -> QuotedPersonUi(person, name = quotes.first().personName, quoteCount = quotes.size) }
        .sortedWith(compareByDescending<QuotedPersonUi> { it.quoteCount }.thenBy { it.name.lowercase() })

    fun onAction(action: QuotesAction) {
        when (action) {
            QuotesAction.OnBackClick -> viewModelScope.launch { navigator.navigateBack() }
            is QuotesAction.OnPersonSelect -> _state.update { it.copy(selectedPerson = action.person) }

            QuotesAction.OnAddClick -> _state.update { it.copy(draft = QuoteDraft(saidAt = nowToTheMinute())) }
            is QuotesAction.OnQuoteClick -> openEditor(action.itemId)

            is QuotesAction.OnTextChange -> updateDraft { copy(text = action.text.take(MAX_QUOTE_LENGTH)) }
            is QuotesAction.OnMemberPick -> updateDraft { copy(saidByUserId = action.userId, isSaidByOther = false) }
            QuotesAction.OnOtherPersonPick -> updateDraft { copy(saidByUserId = null, isSaidByOther = true) }
            is QuotesAction.OnOtherNameChange -> updateDraft { copy(otherName = action.name.take(MAX_QUOTE_NAME_LENGTH)) }
            is QuotesAction.OnSaidAtChange -> updateDraft { copy(saidAt = action.saidAt) }
            is QuotesAction.OnContextChange -> updateDraft { copy(context = action.context.take(MAX_QUOTE_CONTEXT_LENGTH)) }
            QuotesAction.OnSaveClick -> saveDraft()
            QuotesAction.OnEditorDismiss -> closeEditor()

            QuotesAction.OnDeleteClick -> _state.update { it.copy(isDeleteDialogVisible = true) }
            QuotesAction.OnDeleteDismiss -> _state.update { it.copy(isDeleteDialogVisible = false) }
            QuotesAction.OnDeleteConfirm -> deleteEditedQuote()

            QuotesAction.OnRandomClick -> _state.update {
                it.copy(randomQuoteId = it.shownQuotes.randomOtherThan(it.randomQuote)?.itemId)
            }
            QuotesAction.OnRandomDismiss -> _state.update { it.copy(randomQuoteId = null) }
        }
    }

    private fun updateDraft(change: QuoteDraft.() -> QuoteDraft) = _state.update { it.copy(draft = it.draft?.change()) }

    private fun closeEditor() = _state.update { it.copy(draft = null, isDeleteDialogVisible = false) }

    private fun openEditor(itemId: String) {
        val source = source ?: return
        val saved = source.quotes.find { it.itemId == itemId } ?: return
        val draft = QuoteDraft(
            itemId = itemId,
            text = saved.quote.text,
            saidByUserId = saved.quote.saidByUserId,
            isSaidByOther = saved.quote.saidByUserId == null,
            otherName = saved.quote.saidByName.orEmpty(),
            saidAt = millisToLocalDateTime(saved.saidAt),
            context = saved.quote.context.orEmpty(),
            canDelete = source.extension.canDeleteItem(saved.addedBy, ownId, source.chatMembers),
        )
        _state.update { it.copy(draft = draft) }
    }

    /** The dialog stays open when saving fails, so nothing typed gets lost. */
    private fun saveDraft() {
        val draft = _state.value.draft ?: return
        if (!draft.canSave || draft.isSaving) return
        updateDraft { copy(isSaving = true) }

        viewModelScope.launch {
            val isSaved = chatExtensionRepository.upsertItem(extensionId, draft.itemId, draft.toQuote())
                .reportErrorTo(errorChannel)
                .isSuccess
            if (isSaved) closeEditor() else updateDraft { copy(isSaving = false) }
        }
    }

    private fun deleteEditedQuote() {
        val draft = _state.value.draft ?: return
        val itemId = draft.itemId ?: return
        if (draft.isSaving) return
        _state.update { it.copy(isDeleteDialogVisible = false, draft = draft.copy(isSaving = true)) }

        viewModelScope.launch {
            val isDeleted = chatExtensionRepository.deleteItem(extensionId, itemId)
                .reportErrorTo(errorChannel)
                .isSuccess
            if (isDeleted) closeEditor() else updateDraft { copy(isSaving = false) }
        }
    }
}

private fun QuoteDraft.toQuote() = Quote(
    text = text.trim(),
    saidByUserId = saidByUserId.takeUnless { isSaidByOther },
    saidByName = otherName.trim().takeIf { isSaidByOther },
    saidAt = saidAt.toEpochMillis(),
    context = context.trim().ifEmpty { null },
)
