package org.lerchenflo.schneaggchatv3mp.chatextensions.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong

/**
 * HOW TO ADD A NEW EXTENSION TYPE
 * ===============================
 *
 * SERVER SIDE (SchneaggchatV3server):
 * 1. Add the enum value to ChatExtensionType.
 * 2. Add the data class to ExtensionItemData with @TypeAlias("snake_name") and register it in
 *    @JsonSubTypes with the same name.
 * 3. If the type needs config, add an ExtensionSettings subclass the same way and allow it in the
 *    container validator.
 * 4. Add the exhaustive `when` branch in ExtensionItemValidator (compiler enforced).
 * 5. If the type is single-item (like shared text), add it to the single-item set checked in upsertItems.
 *
 * CLIENT SIDE (SchneaggchatV3):
 * 1. Add the enum value to ChatExtensionType (domain) and wire toUiText() + icon() in
 *    presentation/ChatExtensionTypeUi.kt (compiler enforced).
 * 2. Add the data class to ExtensionItemData with the same @SerialName and property names as the server.
 * 3. Add strings for the type name in values, values-de, values-it.
 * 4. Add the screen package (State, Action, ViewModel, Screen, Root, preview), register the ViewModel
 *    in Modules.kt, add the `when` branch in ChatExtensionScreen.
 * 5. If the type has settings, add its fields to AddExtensionDialog.
 * 6. Optionally add a pure domain calculator for derived values.
 *
 * Nothing else changes: no endpoint, no sync change, no Room table, no DB version bump. The payload
 * is stored as its wire JSON, so items of a type this app version does not know yet are kept in
 * Room and show up as soon as an app update adds the type.
 *
 * IMPORTANT: Keep the serial/type-alias names ("quote", ...) and the property names identical
 * between client and server - they are the wire JSON keys, the Mongo field names and the stored
 * Room JSON at the same time.
 */
@Serializable
sealed class ExtensionItemData {

    /** Fixed per subclass; the server rejects an item whose type does not match its container. */
    abstract val extensionType: ChatExtensionType

    /** SHARED_TEXT: exactly one item per container holds the whole document. */
    @Serializable
    @SerialName("shared_text")
    data class SharedText(
        val text: String,
        /** Who wrote which part, as consecutive runs adding up to text.length. Set by the server, ignored when sent. */
        val writers: List<TextWriterRun> = emptyList(),
    ) : ExtensionItemData() {
        override val extensionType: ChatExtensionType get() = ChatExtensionType.SHARED_TEXT
    }

    /** SPLIT: one item per expense or settlement transfer. Amounts in minor units of the container currency. */
    @Serializable
    @SerialName("split_expense")
    data class SplitExpense(
        val title: String,
        val amountCents: Long,
        /** userId of the payer */
        val paidBy: String,
        /**
         * The userIds sharing the cost and what each of them owes: fixedCents + the rest
         * (amountCents minus all fixedCents) split by weight. Equal split = all weights 1, fixedCents 0.
         */
        val shares: Map<String, SplitShare>,
        val date: Long,
        /** true = "A paid B back", [shares] holds only B */
        val isSettlement: Boolean = false,
        /** Icon chosen by the user, any emoji (at most 10 chars) */
        val emoji: String? = null,
    ) : ExtensionItemData() {
        override val extensionType: ChatExtensionType get() = ChatExtensionType.SPLIT

        /** The userIds sharing the cost (not serialized, derived from [shares]). */
        val participants: List<String> get() = shares.keys.toList()
    }

    /** QUOTES: one item per quote. Either [saidByUserId] (a member) or [saidByName] (free text) is set. */
    @Serializable
    @SerialName("quote")
    data class Quote(
        val text: String,
        val saidByUserId: String? = null,
        val saidByName: String? = null,
        val saidAt: Long? = null,
        val context: String? = null,
    ) : ExtensionItemData() {
        override val extensionType: ChatExtensionType get() = ChatExtensionType.QUOTES
    }

    /**
     * ROUTE_PLANNER: one item per point; the main route is the points without [pathId] ordered by
     * [sortIndex], each [RoutePath] orders its own points the same way.
     */
    @Serializable
    @SerialName("route_point")
    data class RoutePoint(
        val coordinates: LatLong,
        /** Null only for an unnamed WAYPOINT (server: blank is stored as null, other kinds 1..100). */
        val name: String? = null,
        val description: String = "",
        val sortIndex: Int,
        val kind: RoutePointKind = RoutePointKind.STOP,
        /** Optional planned day/time */
        val plannedAt: Long? = null,
        /** Set when the point was picked from schneaggmap. Soft link: coordinates and name are copied, not referenced */
        val mapEntryId: String? = null,
        /**
         * How the group travels TO this point (the leg from the point before), a `RouteTransportMode`
         * name. Null for the first point and for points saved before 2026-11-25: the route's default
         * (`ExtensionSettings.Route.transportMode`) applies.
         */
        val transportMode: String? = null,
        /** TRANSFER only ("continue by"): the mode of the leg after it; the server clears it on other kinds. */
        val continueTransportMode: String? = null,
        /** Item id of the [RoutePath] this point lies on; null = main route. */
        val pathId: String? = null,
    ) : ExtensionItemData() {
        override val extensionType: ChatExtensionType get() = ChatExtensionType.ROUTE_PLANNER
    }

    /**
     * ROUTE_PLANNER: an alternative way that leaves the main route at [fromItemId] and rejoins it at
     * [toItemId] (the same point for a side trip). Its points carry its id in [RoutePoint.pathId].
     * Deleting it deletes nothing else on the server; the client deletes its points first.
     */
    @Serializable
    @SerialName("route_path")
    data class RoutePath(
        val name: String,
        val description: String = "",
        /** Mode of its legs whose point has none, and of the leg back to the main route. */
        val transportMode: String? = null,
        val fromItemId: String,
        val toItemId: String,
        /** Group members taking this way (not picked in the app yet). */
        val memberIds: List<String> = emptyList(),
    ) : ExtensionItemData() {
        override val extensionType: ChatExtensionType get() = ChatExtensionType.ROUTE_PLANNER
    }

    /** GIFT_LIST: one item per present. Who added it is the item's `createdBy`. */
    @Serializable
    @SerialName("gift")
    data class Gift(
        val title: String,
        /** Estimated */
        val priceCents: Long? = null,
        /** http or https */
        val link: String? = null,
        /** Set by the birthday person */
        val isImportant: Boolean = false,
    ) : ExtensionItemData() {
        override val extensionType: ChatExtensionType get() = ChatExtensionType.GIFT_LIST
    }

    /**
     * GIFT_LIST: the item's `createdBy` helps to pay for [giftId]. One item per person, so nobody gets lost
     * when two join at once. Deleting the present leaves it behind.
     */
    @Serializable
    @SerialName("gift_vote")
    data class GiftVote(
        val giftId: String,
        /** Set when this person bought the present */
        val boughtAt: Long? = null,
        /** The real price */
        val paidCents: Long? = null,
    ) : ExtensionItemData() {
        override val extensionType: ChatExtensionType get() = ChatExtensionType.GIFT_LIST
    }
}

/** One run of [ExtensionItemData.SharedText.text]: [length] chars written by [writtenBy]. */
@Serializable
data class TextWriterRun(
    val length: Int,
    val writtenBy: String,
)

/** What one participant owes of a [ExtensionItemData.SplitExpense], see its `shares`. */
@Serializable
data class SplitShare(
    val weight: Int = 1,
    val fixedCents: Long = 0L,
)
