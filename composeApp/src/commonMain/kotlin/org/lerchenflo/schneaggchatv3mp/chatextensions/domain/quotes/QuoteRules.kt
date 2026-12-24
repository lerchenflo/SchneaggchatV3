package org.lerchenflo.schneaggchatv3mp.chatextensions.domain.quotes

import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionItem
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionItemData.Quote

// The server refuses longer ones
const val MAX_QUOTE_LENGTH = 1_000
const val MAX_QUOTE_NAME_LENGTH = 50
const val MAX_QUOTE_CONTEXT_LENGTH = 500

/** Who said a quote. */
sealed interface QuotePerson {
    data class Member(val userId: String) : QuotePerson

    /** Someone outside the chat; "Oma" and "oma " are the same person. */
    data class Named(val normalizedName: String) : QuotePerson
}

data class SavedQuote(
    val itemId: String,
    val quote: Quote,
    val addedBy: String,
    val saidAt: Long,
) {
    val person: QuotePerson = quote.saidByUserId?.let(QuotePerson::Member)
        ?: QuotePerson.Named(quote.saidByName.orEmpty().trim().lowercase())
}

fun List<ChatExtensionItem>.toQuotesNewestFirst(): List<SavedQuote> = mapNotNull { item ->
    (item.data as? Quote)?.let { quote ->
        SavedQuote(itemId = item.id, quote = quote, addedBy = item.createdBy, saidAt = quote.saidAt ?: item.createdAt)
    }
}.sortedByDescending { it.saidAt }

/** A random entry, another one than [last] unless it is the only one. */
fun <T> List<T>.randomOtherThan(last: T?): T? = filter { it != last }.randomOrNull() ?: firstOrNull()
