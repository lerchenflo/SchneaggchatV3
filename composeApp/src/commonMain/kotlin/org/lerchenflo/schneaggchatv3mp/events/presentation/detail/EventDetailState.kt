package org.lerchenflo.schneaggchatv3mp.events.presentation.detail

import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.events.domain.Event
import org.lerchenflo.schneaggchatv3mp.events.domain.EventParticipationStatus
import org.lerchenflo.schneaggchatv3mp.events.domain.EventTagInfo
import org.lerchenflo.schneaggchatv3mp.events.domain.statusOf
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag

data class EventDetailState(
    /** Null while loading, or when the event is not (or no longer) stored. */
    val event: Event? = null,
    /** The event's category from the catalog (its name), null until the catalog has it. */
    val category: Tag? = null,
    /** The event's tags and the own tag it fits, null without tags. */
    val tagInfo: EventTagInfo? = null,
    /** True until the local store answered once. */
    val isLoading: Boolean = true,
    val ownUserId: String? = null,
    /** Friends and the own user, for names and pictures. */
    val usersById: Map<String, UserIdentity> = emptyMap(),
    /** Member of the event's group chat. */
    val isJoined: Boolean = false,
    val mapStyle: MapStyleSetting? = null,
    val isJoining: Boolean = false,
    /** "Accept" or "not interested" is on its way; the buttons wait for it. */
    val isResponding: Boolean = false,
) {
    val isCreator: Boolean get() = event != null && event.creatorId == ownUserId
    val ownStatus: EventParticipationStatus? get() = ownUserId?.let { event?.statusOf(it) }
}

sealed interface EventDetailAction {
    data object OnBackClick : EventDetailAction
    /** Creator only: opens the edit popup on the events screen. */
    data object OnEditClick : EventDetailAction
    data object OnJoinClick : EventDetailAction
    data object OnOpenChatClick : EventDetailAction
    data object OnAcceptClick : EventDetailAction
    /** Only records the answer, never joins the group chat. */
    data object OnMaybeClick : EventDetailAction
    data object OnNotInterestedClick : EventDetailAction
    data object OnShowOnMapClick : EventDetailAction
    data object OnAddToCalendarClick : EventDetailAction
    /** Opens the event location in the device's map app. */
    data object OnOpenInMapsClick : EventDetailAction
}
