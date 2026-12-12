package org.lerchenflo.schneaggchatv3mp.events.presentation.invites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.events.domain.Event
import org.lerchenflo.schneaggchatv3mp.events.domain.EventParticipationStatus
import org.lerchenflo.schneaggchatv3mp.events.domain.EventRepository
import org.lerchenflo.schneaggchatv3mp.events.domain.canAnswerMaybe
import org.lerchenflo.schneaggchatv3mp.events.domain.goingUserIds
import org.lerchenflo.schneaggchatv3mp.events.domain.isJoinedBy
import org.lerchenflo.schneaggchatv3mp.events.domain.isUnseenBy
import org.lerchenflo.schneaggchatv3mp.events.domain.maybeEndsAt
import org.lerchenflo.schneaggchatv3mp.events.domain.needsAnswerFrom
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

/**
 * The event part of the answer wall (plans/answer-wall-plan.md): the own open event invites, shown above the bottom
 * bar on every tab screen until they are answered. A card leaves by itself once the server's answer
 * updated the local event row; nothing is removed by hand, so a failed answer keeps its card.
 */
class EventInvitesViewModel(
    private val eventRepository: EventRepository,
    chatRepository: ChatRepository,
    userIdentityRepository: UserIdentityRepository,
    private val dataSyncCoordinator: DataSyncCoordinator,
    private val navigator: Navigator,
    private val errorChannel: ErrorChannel,
) : ViewModel() {

    private val answeringEventIds = MutableStateFlow<Set<String>>(emptySet())

    private val ownUserIdFlow = SessionCache.authState
        .map { (it as? SessionCache.AuthState.LoggedIn)?.userId }
        .distinctUntilChanged()

    /**
     * The open invites, evaluated again at the next "Maybe ends" moment (a Maybe card comes back, the
     * Maybe button goes) like the events flow does at event ends: exact timer, no ticking. A member of
     * the event's group chat has answered by joining, even without an entry (legacy members).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val openInvitesFlow = combine(
        ownUserIdFlow,
        eventRepository.getNotEndedEventsFlow(),
        chatRepository.getAllChatsFlow(),
    ) { ownId, events, chats -> Triple(ownId, events, chats) }
        .transformLatest { (ownId, events, chats) ->
            if (ownId == null) {
                emit(emptyList())
                return@transformLatest
            }
            val invited = events.filter { ownId in it.invitedUsers }
            while (true) {
                val nowMillis = Clock.System.now().toEpochMilliseconds()
                emit(
                    invited
                        .filter { it.needsAnswerFrom(ownId, nowMillis) && !it.isJoinedBy(ownId, chats) }
                        .sortedBy { it.startDate }
                        .map { OpenInvite(event = it, canAnswerMaybe = it.canAnswerMaybe(nowMillis)) }
                )
                val nextMaybeEnd = invited.map { it.maybeEndsAt() }.filter { it > nowMillis }.minOrNull() ?: break
                delay((nextMaybeEnd - nowMillis).milliseconds)
            }
        }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val creatorsFlow = openInvitesFlow
        .map { invites -> invites.mapTo(HashSet()) { it.event.creatorId } }
        .distinctUntilChanged()
        .flatMapLatest { creatorIds ->
            if (creatorIds.isEmpty()) flowOf(emptyMap()) else userIdentityRepository.observeUsers(creatorIds)
        }

    val state: StateFlow<EventInvitesState> = combine(
        openInvitesFlow,
        creatorsFlow,
        answeringEventIds,
        ownUserIdFlow,
    ) { invites, creators, answering, ownId ->
        EventInvitesState(
            invites = invites.map { (event, canAnswerMaybe) ->
                EventInviteCard(
                    event = event,
                    creatorProfilePictureUrl = creators[event.creatorId]?.profilePictureUrl,
                    isUnseen = ownId != null && event.isUnseenBy(ownId),
                    goingCount = event.goingUserIds().size,
                    canAnswerMaybe = canAnswerMaybe,
                )
            },
            answeringEventIds = answering,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EventInvitesState(),
    )

    fun onAction(action: EventInvitesAction) {
        when (action) {
            is EventInvitesAction.OnInviteClick -> viewModelScope.launch {
                navigator.navigate(Route.EventDetail(eventId = action.eventId))
            }
            is EventInvitesAction.OnJoinClick -> answer(action.eventId) { event -> join(event) }
            // Only records the answer, also for a group event: Maybe never joins its chat
            is EventInvitesAction.OnMaybeClick -> answer(action.eventId) { event ->
                eventRepository.setEventParticipation(event.id, EventParticipationStatus.MAYBE)
                    .reportErrorTo(errorChannel)
            }
            is EventInvitesAction.OnNotInterestedClick -> answer(action.eventId) { event ->
                eventRepository.setEventParticipation(event.id, EventParticipationStatus.DISMISSED)
                    .reportErrorTo(errorChannel)
            }
        }
    }

    /** One answer per invite at a time: a second tap while [send] runs does nothing. */
    private fun answer(eventId: String, send: suspend (Event) -> Unit) {
        val event = state.value.invites.firstOrNull { it.event.id == eventId }?.event ?: return
        if (eventId in answeringEventIds.value) return
        answeringEventIds.update { it + eventId }
        viewModelScope.launch {
            try {
                send(event)
            } finally {
                answeringEventIds.update { it - eventId }
            }
        }
    }

    /** Group event: join its chat, which is the accept; the user stays where they are. Else accept. */
    private suspend fun join(event: Event) {
        if (event.chatId == null) {
            eventRepository.setEventParticipation(event.id, EventParticipationStatus.ACCEPTED).reportErrorTo(errorChannel)
            return
        }
        eventRepository.joinEvent(event.id)
            .reportErrorTo(errorChannel)
            .onSuccess {
                // Own coroutine, so the buttons don't wait for the sync
                viewModelScope.launch { dataSyncCoordinator.dataSync("Started after joining an event from the answer wall to get messages") }
            }
    }
}

/** An open invite at the moment it was evaluated; [canAnswerMaybe] changes with time, not with the event. */
private data class OpenInvite(val event: Event, val canAnswerMaybe: Boolean)
