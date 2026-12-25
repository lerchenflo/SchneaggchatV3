package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.gifts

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
import org.jetbrains.compose.resources.getString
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
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionItemData
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionItemData.Gift
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionItemData.GiftVote
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionSettings
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.canDeleteItem
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.gifts.MAX_GIFT_LINK_LENGTH
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.gifts.MAX_GIFT_TITLE_LENGTH
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.gifts.SavedGift
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.gifts.parseGiftLink
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.gifts.toGifts
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.resolveExtensionMembers
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.split.DEFAULT_SPLIT_CURRENCY
import org.lerchenflo.schneaggchatv3mp.utilities.format.currencySymbol
import org.lerchenflo.schneaggchatv3mp.utilities.format.formatAmountNumber
import org.lerchenflo.schneaggchatv3mp.utilities.format.formatMoney
import org.lerchenflo.schneaggchatv3mp.utilities.format.isValidAmountInput
import org.lerchenflo.schneaggchatv3mp.utilities.format.parseAmountToCents
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.decimal_separator
import kotlin.time.Clock

/** Backs the birthday presents screen: ideas, who is in on which one, and who bought it. */
class GiftListViewModel(
    private val errorChannel: ErrorChannel,
    private val chatExtensionRepository: ChatExtensionRepository,
    private val chatRepository: ChatRepository,
    private val userIdentityRepository: UserIdentityRepository,
    private val navigator: Navigator,

    private val extensionId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(GiftListState())
    val state = _state.asStateFlow()

    private val ownId = SessionCache.requireLoggedIn()?.userId

    private data class GiftListSource(
        val extension: ChatExtension,
        val chatMembers: List<ChatMember>,
    ) {
        val gifts: List<SavedGift> = extension.items.toGifts(memberIds = chatMembers.map { it.userId }.toSet())
        private val settings = extension.settings as? ExtensionSettings.GiftList
        val birthdayUserId: String? = settings?.birthdayUserId
        val currency: String = settings?.currency ?: DEFAULT_SPLIT_CURRENCY
    }

    private var source: GiftListSource? = null
    private var decimalSeparator = "."

    init {
        viewModelScope.launch {
            decimalSeparator = getString(Res.string.decimal_separator)
            observeGifts()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun observeGifts() {
        chatExtensionRepository.getExtensionFlow(extensionId)
            .flatMapLatest { extension ->
                if (extension == null) return@flatMapLatest flowOf(null)
                chatRepository.getChatByIdFlow(extension.chatId).map { chat ->
                    GiftListSource(extension, chat?.members.orEmpty())
                }
            }
            .collect { newSource ->
                source = newSource
                if (newSource == null) {
                    _state.value = GiftListState(isLoading = false, extensionMissing = true)
                } else {
                    showGifts(newSource)
                }
            }
    }

    private suspend fun showGifts(source: GiftListSource) {
        // Former members keep their name on what they added or bought
        val nameOf = resolveExtensionMembers(
            userIds = listOfNotNull(source.birthdayUserId) + source.gifts.flatMap { gift -> gift.votes.map { it.userId } + gift.addedBy },
            userIdentityRepository = userIdentityRepository,
            ownId = ownId,
        ).associate { it.userId to it.name }
        val isBirthdayPerson = ownId != null && source.birthdayUserId == ownId

        _state.update { previous ->
            previous.copy(
                title = source.extension.title,
                birthdayPersonName = nameOf[source.birthdayUserId].orEmpty(),
                isBirthdayPerson = isBirthdayPerson,
                gifts = source.gifts.map { it.toUi(source, nameOf, isBirthdayPerson) },
                currencySymbol = currencySymbol(source.currency),
                isLoading = false,
                extensionMissing = false,
            )
        }
    }

    private fun SavedGift.toUi(source: GiftListSource, nameOf: Map<String, String>, isBirthdayPerson: Boolean): GiftUi {
        val money = { cents: Long -> formatMoney(cents, source.currency, decimalSeparator) }
        return GiftUi(
            itemId = itemId,
            title = gift.title,
            addedByName = nameOf[addedBy].orEmpty(),
            // The real price would tell that it was bought
            priceText = (if (isBirthdayPerson) gift.priceCents else priceCents)?.let(money),
            link = gift.link,
            isImportant = gift.isImportant,
            participantCount = participantIds.size,
            canEdit = addedBy == ownId,
            canDelete = source.extension.canDeleteItem(addedBy, ownId, source.chatMembers),
            givers = if (isBirthdayPerson) null else GiftGiversUi(
                names = participantIds.mapNotNull { nameOf[it] },
                shareText = shareCents?.let(money),
                isIn = ownId in participantIds,
                boughtByName = purchase?.let { nameOf[it.userId] },
                isBoughtByMe = purchase != null && purchase.userId == ownId,
            ),
        )
    }

    fun onAction(action: GiftListAction) {
        when (action) {
            GiftListAction.OnBackClick -> viewModelScope.launch { navigator.navigateBack() }

            GiftListAction.OnAddClick -> _state.update { it.copy(draft = GiftDraft()) }
            is GiftListAction.OnEditClick -> openEditor(action.giftId)
            is GiftListAction.OnTitleChange -> updateDraft { copy(title = action.title.take(MAX_GIFT_TITLE_LENGTH)) }
            is GiftListAction.OnPriceChange -> if (isValidAmountInput(action.price)) updateDraft { copy(price = action.price) }
            is GiftListAction.OnLinkChange -> updateDraft { copy(link = action.link.take(MAX_GIFT_LINK_LENGTH)) }
            is GiftListAction.OnImportantChange -> updateDraft { copy(isImportant = action.isImportant) }
            GiftListAction.OnSaveClick -> saveDraft()
            GiftListAction.OnEditorDismiss -> _state.update { it.copy(draft = null) }

            is GiftListAction.OnDeleteClick -> _state.update { it.copy(giftIdToDelete = action.giftId) }
            GiftListAction.OnDeleteDismiss -> _state.update { it.copy(giftIdToDelete = null) }
            GiftListAction.OnDeleteConfirm -> deleteGift()

            is GiftListAction.OnParticipateClick -> toggleParticipation(action.giftId)

            is GiftListAction.OnBoughtClick -> findGift(action.giftId)?.let { saved ->
                _state.update { it.copy(purchase = PurchaseDraft(giftId = saved.itemId, giftTitle = saved.gift.title)) }
            }
            is GiftListAction.OnPaidChange -> if (isValidAmountInput(action.paid)) updatePurchase { copy(paid = action.paid) }
            GiftListAction.OnBoughtConfirm -> savePurchase()
            GiftListAction.OnBoughtDismiss -> _state.update { it.copy(purchase = null) }
            is GiftListAction.OnBoughtUndoClick -> undoPurchase(action.giftId)
        }
    }

    private fun updateDraft(change: GiftDraft.() -> GiftDraft) = _state.update { it.copy(draft = it.draft?.change()) }

    private fun updatePurchase(change: PurchaseDraft.() -> PurchaseDraft) = _state.update { it.copy(purchase = it.purchase?.change()) }

    private fun findGift(giftId: String): SavedGift? = source?.gifts?.find { it.itemId == giftId }

    private fun openEditor(giftId: String) {
        val saved = findGift(giftId)?.takeIf { it.addedBy == ownId } ?: return
        val draft = GiftDraft(
            itemId = giftId,
            title = saved.gift.title,
            price = saved.gift.priceCents?.let { formatAmountNumber(it, decimalSeparator) }.orEmpty(),
            link = saved.gift.link.orEmpty(),
            isImportant = saved.gift.isImportant,
        )
        _state.update { it.copy(draft = draft) }
    }

    /** The dialog stays open when saving fails, so nothing typed gets lost. */
    private fun saveDraft() {
        val draft = _state.value.draft ?: return
        if (!draft.canSave || draft.isSaving) return
        updateDraft { copy(isSaving = true) }

        viewModelScope.launch {
            val isSaved = upsert(draft.itemId, draft.toGift())
            if (isSaved) _state.update { it.copy(draft = null) } else updateDraft { copy(isSaving = false) }
        }
    }

    private fun deleteGift() {
        val giftId = _state.value.giftIdToDelete ?: return
        _state.update { it.copy(giftIdToDelete = null) }
        changeGift(giftId) { delete(giftId) }
    }

    private fun toggleParticipation(giftId: String) {
        val userId = ownId ?: return
        val ownVotes = findGift(giftId)?.votesOf(userId) ?: return
        changeGift(giftId) {
            if (ownVotes.isEmpty()) upsert(itemId = null, GiftVote(giftId)) else ownVotes.forEach { delete(it.itemId) }
        }
    }

    /** Whoever buys it is in as well. */
    private fun savePurchase() {
        val userId = ownId ?: return
        val draft = _state.value.purchase ?: return
        if (!draft.canSave || draft.isSaving) return
        updatePurchase { copy(isSaving = true) }

        val ownVoteId = findGift(draft.giftId)?.votesOf(userId)?.firstOrNull()?.itemId
        val vote = GiftVote(
            giftId = draft.giftId,
            boughtAt = Clock.System.now().toEpochMilliseconds(),
            paidCents = parseAmountToCents(draft.paid),
        )
        viewModelScope.launch {
            val isSaved = upsert(ownVoteId, vote)
            if (isSaved) _state.update { it.copy(purchase = null) } else updatePurchase { copy(isSaving = false) }
        }
    }

    private fun undoPurchase(giftId: String) {
        val userId = ownId ?: return
        val purchases = findGift(giftId)?.votesOf(userId).orEmpty().filter { it.vote.boughtAt != null }
        changeGift(giftId) { purchases.forEach { upsert(it.itemId, GiftVote(giftId)) } }
    }

    /** One change per present at a time, so a second tap can't add a second vote. */
    private fun changeGift(giftId: String, change: suspend () -> Unit) {
        if (giftId in _state.value.busyGiftIds) return
        _state.update { it.copy(busyGiftIds = it.busyGiftIds + giftId) }
        viewModelScope.launch {
            change()
            _state.update { it.copy(busyGiftIds = it.busyGiftIds - giftId) }
        }
    }

    private suspend fun upsert(itemId: String?, data: ExtensionItemData): Boolean =
        chatExtensionRepository.upsertItem(extensionId, itemId, data).reportErrorTo(errorChannel).isSuccess

    private suspend fun delete(itemId: String): Boolean =
        chatExtensionRepository.deleteItem(extensionId, itemId).reportErrorTo(errorChannel).isSuccess
}

private fun GiftDraft.toGift() = Gift(
    title = title.trim(),
    priceCents = parseAmountToCents(price),
    link = link.takeIf { it.isNotBlank() }?.let(::parseGiftLink),
    isImportant = isImportant,
)
