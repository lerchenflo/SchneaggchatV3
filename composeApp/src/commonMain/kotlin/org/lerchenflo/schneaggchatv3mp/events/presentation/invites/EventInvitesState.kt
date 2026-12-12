package org.lerchenflo.schneaggchatv3mp.events.presentation.invites

import org.lerchenflo.schneaggchatv3mp.events.domain.Event

data class EventInvitesState(
    /** Open invites, soonest start first. Empty: no wall. */
    val invites: List<EventInviteCard> = emptyList(),
    /** Invites whose answer is on its way; their buttons wait for it. */
    val answeringEventIds: Set<String> = emptySet(),
)

/** One open event invite on the answer wall. */
data class EventInviteCard(
    val event: Event,
    val creatorProfilePictureUrl: String?,
    /** Not opened yet: the card shows the New badge. */
    val isUnseen: Boolean,
    val goingCount: Int,
    /** False in the last 2 days before the start: then only the final answer is offered. */
    val canAnswerMaybe: Boolean,
)

sealed interface EventInvitesAction {
    /** Opens the event detail screen. */
    data class OnInviteClick(val eventId: String) : EventInvitesAction
    /** Joins the event's group chat, or accepts an event without a group. */
    data class OnJoinClick(val eventId: String) : EventInvitesAction
    /** The card leaves and comes back shortly before the start for the final answer. */
    data class OnMaybeClick(val eventId: String) : EventInvitesAction
    data class OnNotInterestedClick(val eventId: String) : EventInvitesAction
}
