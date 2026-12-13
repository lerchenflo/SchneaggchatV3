package org.lerchenflo.schneaggchatv3mp.events.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.events.domain.EventParticipationStatus
import org.lerchenflo.schneaggchatv3mp.events.domain.EventRepository
import org.lerchenflo.schneaggchatv3mp.events.domain.eventTagInfos
import org.lerchenflo.schneaggchatv3mp.events.domain.isJoinedBy
import org.lerchenflo.schneaggchatv3mp.events.domain.isUnseenBy
import org.lerchenflo.schneaggchatv3mp.events.domain.shownUserIds
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.utilities.device.ShareUtils
import kotlin.time.Clock

/** One event, for guests and its creator. Everything comes from the local store and follows it live. */
class EventDetailViewModel(
    private val eventId: String,
    private val eventRepository: EventRepository,
    userIdentityRepository: UserIdentityRepository,
    chatRepository: ChatRepository,
    settingsRepository: SettingsRepository,
    private val dataSyncCoordinator: DataSyncCoordinator,
    private val shareUtils: ShareUtils,
    private val navigator: Navigator,
    private val errorChannel: ErrorChannel,
    private val tagRepository: TagRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(EventDetailState())

    private val ownUserIdFlow = SessionCache.authState.map {
        (it as? SessionCache.AuthState.LoggedIn)?.userId
    }

    /** The own tags' ids, for "fits you". */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val ownTagIdsFlow = ownUserIdFlow.flatMapLatest { ownId ->
        if (ownId == null) flowOf(emptySet()) else userRepository.getUserByIdFlow(ownId).map { user -> user?.tags.orEmpty().mapTo(HashSet()) { it.tagId } }
    }

    private val eventFlow = eventRepository.getAllEventsFlow().map { events -> events.firstOrNull { it.id == eventId } }

    // Everyone the event names; opening the event looks up the ones this device does not know yet
    @OptIn(ExperimentalCoroutinesApi::class)
    private val shownUsersFlow = eventFlow
        .map { event -> event?.shownUserIds().orEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { userIds -> userIdentityRepository.observeUsers(userIds) }

    val state = combine(
        _state,
        eventFlow,
        shownUsersFlow,
        chatRepository.getAllChatsFlow(),
        settingsRepository.getMapStyleSettingFlow(),
    ) { current, event, users, chats, mapStyle ->
        current.copy(
            event = event,
            isLoading = false,
            mapStyle = mapStyle,
            usersById = users,
            isJoined = event?.isJoinedBy(current.ownUserId, chats) == true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EventDetailState(),
    )

    /** One answer at a time: a second tap while [send] runs (or a join) does nothing. */
    private fun respond(send: suspend () -> Unit) {
        viewModelScope.launch {
            if (_state.value.isResponding || _state.value.isJoining) return@launch
            _state.update { it.copy(isResponding = true) }
            try {
                send()
            } finally {
                _state.update { it.copy(isResponding = false) }
            }
        }
    }

    init {
        viewModelScope.launch {
            ownUserIdFlow.collect { ownId -> _state.update { it.copy(ownUserId = ownId) } }
        }
        viewModelScope.launch {
            combine(eventFlow, tagRepository.getAllTagsFlow(), ownUserIdFlow, ownTagIdsFlow) { event, catalog, ownId, ownTagIds ->
                val category = event?.let { catalog.firstOrNull { entry -> entry.id == it.categoryId } }
                category to event?.let { eventTagInfos(listOf(it), catalog, ownId, ownTagIds)[it.id] }
            }.collect { (category, tagInfo) -> _state.update { it.copy(category = category, tagInfo = tagInfo) } }
        }
        // Opening the event is what marks it seen, once. A failed call is silent: the server
        // ignores a repeated SEEN, so the next opening just tries again.
        viewModelScope.launch {
            val (event, ownId) = combine(eventFlow, ownUserIdFlow) { event, ownId -> event to ownId }
                .filter { (event, ownId) -> event != null && ownId != null }
                .first()
            if (event != null && ownId != null && event.isUnseenBy(ownId)) {
                eventRepository.setEventParticipation(event.id, EventParticipationStatus.SEEN)
            }
        }
    }

    fun onAction(action: EventDetailAction) {
        val event = state.value.event
        when (action) {
            EventDetailAction.OnBackClick -> viewModelScope.launch { navigator.navigateBack() }

            EventDetailAction.OnEditClick -> {
                if (event == null) return
                viewModelScope.launch {
                    navigator.navigate(
                        Route.Events(selectedEvent = event),
                        navigationOptions = Navigator.NavigationOptions(exitPreviousScreen = true)
                    )
                }
            }

            EventDetailAction.OnJoinClick -> {
                if (event == null) return
                viewModelScope.launch {
                    // Guard set before the first suspend call, so a second fast tap can't join twice
                    if (_state.value.isJoining || _state.value.isResponding) return@launch
                    _state.update { it.copy(isJoining = true) }
                    try {
                        eventRepository.joinEvent(event.id)
                            .reportErrorTo(errorChannel)
                            .onSuccess { chatId ->
                                // Null: the join waits for the connection, the screen stays and shows it
                                if (chatId == null) return@onSuccess
                                // UNDISPATCHED: started before the navigation can clear this ViewModel
                                viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    dataSyncCoordinator.dataSync("Started after joining event to get messages")
                                }
                                navigator.navigate(Route.Chat(chatId = chatId))
                            }
                    } finally {
                        _state.update { it.copy(isJoining = false) }
                    }
                }
            }

            EventDetailAction.OnOpenChatClick -> {
                val chatId = event?.chatId ?: return
                viewModelScope.launch { navigator.navigate(Route.Chat(chatId = chatId)) }
            }

            // The screen stays open, so the user sees themselves appear in the going list
            EventDetailAction.OnAcceptClick -> {
                if (event == null) return
                respond { eventRepository.setEventParticipation(event.id, EventParticipationStatus.ACCEPTED).reportErrorTo(errorChannel) }
            }

            // Like accept: the screen stays, so the user sees themselves in the Maybe group
            EventDetailAction.OnMaybeClick -> {
                if (event == null) return
                respond { eventRepository.setEventParticipation(event.id, EventParticipationStatus.MAYBE).reportErrorTo(errorChannel) }
            }

            EventDetailAction.OnNotInterestedClick -> {
                if (event == null) return
                respond {
                    eventRepository.setEventParticipation(event.id, EventParticipationStatus.DISMISSED)
                        .reportErrorTo(errorChannel)
                        .onSuccess { navigator.navigateBack() }
                }
            }

            EventDetailAction.OnShowOnMapClick -> {
                val location = event?.location ?: return
                viewModelScope.launch {
                    navigator.navigate(
                        Route.Schneaggmap(
                            focusArea = listOf(location),
                            openRequestId = Clock.System.now().toEpochMilliseconds()
                        )
                    )
                }
            }

            EventDetailAction.OnAddToCalendarClick -> {
                if (event == null) return
                shareUtils.addEventToCalendar(
                    title = event.title,
                    description = event.description,
                    location = event.location?.let { "${it.lat},${it.long}" } ?: "",
                    startDateMillis = event.startDate,
                    endDateMillis = event.closeDate
                )
            }

            EventDetailAction.OnOpenInMapsClick -> {
                val location = event?.location ?: return
                shareUtils.openLocationInMaps(location.lat, location.long, event.title)
            }
        }
    }
}
