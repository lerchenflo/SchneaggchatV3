package org.lerchenflo.schneaggchatv3mp.chatextensions.domain.gifts

import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionItem
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionItemData.Gift
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionItemData.GiftVote

// The server refuses more
const val MAX_GIFT_TITLE_LENGTH = 100
const val MAX_GIFT_LINK_LENGTH = 2_000
const val MAX_GIFT_PRICE_CENTS = 100_000_000L

/** With a dot in the host, else every single word would be a link. */
private val WEB_LINK = Regex("^https?://[^\\s/?#.]+(\\.[^\\s/?#.]+)+([/?#]\\S*)?$", RegexOption.IGNORE_CASE)

/** Somebody helps to pay for a present, and may be the one who bought it. */
data class SavedGiftVote(
    val itemId: String,
    val userId: String,
    val vote: GiftVote,
)

data class SavedGift(
    val itemId: String,
    val gift: Gift,
    val addedBy: String,
    val addedAt: Long,
    /** Also those of former members, and two of a person who tapped on two phones. */
    val votes: List<SavedGiftVote>,
    val participantIds: Set<String>,
) {
    /** The first one counts if two people bought it. */
    val purchase: SavedGiftVote? = votes.filter { it.vote.boughtAt != null }.minByOrNull { it.vote.boughtAt ?: 0 }

    /** What was paid, the estimate until that is known. */
    val priceCents: Long? = purchase?.vote?.paidCents ?: gift.priceCents

    /** Null without a price, or while nobody is in. */
    val shareCents: Long? = priceCents?.takeIf { participantIds.isNotEmpty() }?.sharedBy(participantIds.size)

    fun votesOf(userId: String): List<SavedGiftVote> = votes.filter { it.userId == userId }
}

/**
 * Important ones first, then the newest. Whether something was bought must not move it: the birthday
 * person sees the same order.
 */
fun List<ChatExtensionItem>.toGifts(memberIds: Set<String>): List<SavedGift> {
    val votesByGift = mapNotNull { item -> (item.data as? GiftVote)?.let { SavedGiftVote(item.id, item.createdBy, it) } }.groupBy { it.vote.giftId }
    return mapNotNull { item ->
        val gift = item.data as? Gift ?: return@mapNotNull null
        val votes = votesByGift[item.id].orEmpty()
        SavedGift(
            itemId = item.id,
            gift = gift,
            addedBy = item.createdBy,
            addedAt = item.createdAt,
            votes = votes,
            participantIds = votes.map { it.userId }.filter { it in memberIds }.toSet(),
        )
    }.sortedWith(compareByDescending<SavedGift> { it.gift.isImportant }.thenByDescending { it.addedAt })
}

/** Rounded up to the cent, so the shares always cover the price. */
private fun Long.sharedBy(people: Int): Long = (this + people - 1) / people

/** "shop.com/bike" becomes "https://shop.com/bike". Null when the server would refuse it. */
fun parseGiftLink(input: String): String? {
    val typed = input.trim()
    val link = if (typed.contains("://")) typed else "https://$typed"
    return link.takeIf { it.length <= MAX_GIFT_LINK_LENGTH && WEB_LINK.matches(it) }
}
