@file:OptIn(ExperimentalCoroutinesApi::class)

package org.lerchenflo.schneaggchatv3mp.events.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.isSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.app.navigation.directChatRoute
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatType
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.MembershipState
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.events.domain.Event
import org.lerchenflo.schneaggchatv3mp.events.domain.EventCategories
import org.lerchenflo.schneaggchatv3mp.events.domain.EventParticipationStatus
import org.lerchenflo.schneaggchatv3mp.events.domain.EventReminders
import org.lerchenflo.schneaggchatv3mp.events.domain.EventRepository
import org.lerchenflo.schneaggchatv3mp.events.domain.chatIds
import org.lerchenflo.schneaggchatv3mp.events.domain.eventTagInfos
import org.lerchenflo.schneaggchatv3mp.events.domain.hasEnded
import org.lerchenflo.schneaggchatv3mp.events.domain.isUnseenBy
import org.lerchenflo.schneaggchatv3mp.events.domain.matchingFirst
import org.lerchenflo.schneaggchatv3mp.events.domain.matchingTagFilters
import org.lerchenflo.schneaggchatv3mp.events.domain.newEvent
import org.lerchenflo.schneaggchatv3mp.events.domain.shownUserIds
import org.lerchenflo.schneaggchatv3mp.settings.domain.EventsViewMode
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLimits
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagPickerInput
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.tagFilterGroups
import org.lerchenflo.schneaggchatv3mp.tags.domain.tagFilterOptionsForIds
import org.lerchenflo.schneaggchatv3mp.tags.domain.tagPickerContent
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToLocalDate
import org.lerchenflo.schneaggchatv3mp.utilities.format.monthDayKey
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.event_and_group_created
import schneaggchatv3mp.composeapp.generated.resources.event_created
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

class EventsViewModel(
    private val errorChannel: ErrorChannel,
    private val navigator: Navigator,
    private val eventRepository: EventRepository,
    private val dataSyncCoordinator: DataSyncCoordinator,
    private val userRepository: UserRepository,
    private val userIdentityRepository: UserIdentityRepository,
    private val chatRepository: ChatRepository,
    private val settingsRepository: SettingsRepository,
    private val pictureManager: PictureManager,
    private val tagRepository: TagRepository,

    private val initialEntryId: String? = null,
    private val initialEntry: Event? = null
) : ViewModel() {

    // Own user isn't in friendsById (that map only keeps ACCEPTED friendships) - it feeds
    // usersById and the birthday list instead. Driven off authState (not a one-shot read) so it
    // picks up the id once autologin finishes.
    private val ownUserFlow = SessionCache.authState.flatMapLatest { auth ->
        (auth as? SessionCache.AuthState.LoggedIn)
            ?.let { userRepository.getUserByIdFlow(it.userId) }
            ?: flowOf(null)
    }

    /** The catalog, the own id and the own tags' ids, for event tags, the match and the filter. */
    private val tagDataFlow = combine(
        tagRepository.getAllTagsFlow(),
        ownUserFlow.map { user -> user?.id to user?.tags.orEmpty().mapTo(HashSet()) { it.tagId } }.distinctUntilChanged(),
    ) { catalog, own -> TagData(catalog, ownUserId = own.first, ownTagIds = own.second) }

    private val ownUserIdFlow = SessionCache.authState.map {
        (it as? SessionCache.AuthState.LoggedIn)?.userId
    }

    private val _state = MutableStateFlow(EventsState(selectedEvent = initialEntry))

    /** Everyone in the own groups while the edit popup is open: a whole group can be invited there. */
    private val groupMemberIdsFlow = _state
        .map { it.selectedEvent != null }
        .distinctUntilChanged()
        .flatMapLatest { isPopupOpen -> if (isPopupOpen) chatRepository.getAllChatsFlow() else flowOf(emptyList()) }
        .map { chats -> chats.activeGroups().flatMapTo(mutableSetOf()) { group -> group.members.map { it.userId } } }
        .distinctUntilChanged()

    /**
     * Names and pictures of everyone the events name, plus the friends and group members (invitable
     * in the edit popup) and the own user. Subscribes again only when that set of ids changes.
     */
    private val shownUsersFlow = combine(
        eventRepository.getAllEventsFlow(),
        userRepository.getAllUsersFlow(),
        groupMemberIdsFlow,
        ownUserIdFlow,
    ) { events, users, groupMemberIds, ownId ->
        val friendIds = users.filter { it.friendshipStatus == FriendshipStatus.ACCEPTED }.map { it.id }
        events.flatMapTo(mutableSetOf()) { it.shownUserIds() } + friendIds + groupMemberIds + listOfNotNull(ownId)
    }
        .distinctUntilChanged()
        .flatMapLatest { userIds -> userIdentityRepository.observeUsers(userIds) }

    val state = combine(
        _state,
        eventRepository.getAllEventsFlow(),
        userRepository.getAllUsersFlow(),
        chatRepository.getAllChatsFlow(),
        settingsRepository.getMapStyleSettingFlow(),
    ) { currentState, events, users, chats, mapStyle ->
        val friendsMap = users
            .filter { it.friendshipStatus == FriendshipStatus.ACCEPTED }
            .associateBy { it.id }

        currentState.copy(
            events = events,
            friendsById = friendsMap,
            blockedUserIds = users.filter { it.friendshipStatus == FriendshipStatus.BLOCKED }.mapTo(mutableSetOf()) { it.id },
            groups = chats.activeGroups(),
            eventGroupIds = events.chatIds(),
            mapStyle = mapStyle
        )
    }.combine(tagDataFlow) { currentState, tagData ->
        currentState.withEventTags(tagData)
    }.combine(ownUserFlow) { currentState, ownUser ->
        currentState.copy(
            birthdaysByMonthDay = buildBirthdaysByMonthDay(currentState.friendsById.values, ownUser)
        )
    }.combine(shownUsersFlow) { currentState, users ->
        currentState.copy(usersById = users)
    }.combine(settingsRepository.getEventsViewModeFlow()) { currentState, viewMode ->
        // Persisted view mode is the single source of truth - OnViewModeChange only writes the
        // preference, so the switch survives app restarts and never flickers back to a default.
        currentState.copy(viewMode = viewMode)
    }.combine(ownUserIdFlow) { currentState, ownUserId ->
        currentState.copy(
            ownUserId = ownUserId,
            // The open sheet has to follow the live row, or its participation list and the own
            // status inside it go stale the moment anyone responds. The creator's copy is only
            // topped up with the live participations - the rest of it carries the edit popup's
            // unsaved edits and the map-pick draft, which a live row would throw away.
            selectedEvent = currentState.selectedEvent?.let { selected ->
                val live = currentState.events.firstOrNull { it.id == selected.id }
                when {
                    live == null -> selected
                    selected.creatorId == ownUserId -> selected.copy(participations = live.participations)
                    else -> live
                }
            },
            unseenEventCount = if (ownUserId == null) 0 else currentState.events.count {
                it.isUnseenBy(ownUserId) && !it.hasEnded(Clock.System.now().toEpochMilliseconds())
            }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EventsState(selectedEvent = initialEntry),
    )

    fun onAction(action: EventsAction) {
        when (action) {
            // Guests and the creator both get the event's sheet; it marks the event seen
            is EventsAction.OnEventClick -> {
                viewModelScope.launch { navigator.navigate(Route.EventDetail(eventId = action.eventId)) }
            }

            EventsAction.OnCreateNewEventButtonClick -> {
                val userId = SessionCache.requireLoggedIn()?.userId ?: ""
                viewModelScope.launch {
                    _state.update {
                        it.copy(
                            selectedEvent = newEvent(creatorId = userId)
                        )
                    }
                }
            }

            EventsAction.OnEventPopupDismiss -> {
                viewModelScope.launch {
                    _state.update {
                        it.copy(
                            selectedEvent = null
                        )
                    }
                }
            }

            is EventsAction.OnSaveEvent -> {
                val event = action.event
                viewModelScope.launch {
                    // Guard set before the first suspend call: a second tap on
                    // Save while the upload is in flight would create the event twice.
                    if (_state.value.isSavingEvent) return@launch
                    _state.update { it.copy(isSavingEvent = true) }

                    try {
                        val profilePic = action.typeIcon?.let { pictureManager.encodeImageBitmap(it) }
                        val eventid = if (event.id == "") null else event.id

                        val saved = eventRepository.upsertEvent(
                            eventId = eventid,
                            categoryId = event.categoryId,
                            tagIds = event.tagIds,
                            targetLevels = event.targetLevels,
                            title = event.title,
                            description = event.description,
                            createGroup = action.createGroup,
                            location = event.location,
                            startDate = event.startDate,
                            closeDate = event.closeDate,
                            signupDeadline = event.signupDeadline,
                            invitedUsers = event.invitedUsers,
                            visibility = event.visibility,
                            maxUsers = event.maxUsers,
                            entryFeeCents = event.entryFeeCents,
                            membersCanAdd = action.membersCanAdd,
                            groupDeleteDelay = event.groupDeleteDelay,
                            reminderMinutes = EventReminders.upcoming(event.reminderMinutes, event.startDate, Clock.System.now().toEpochMilliseconds()),
                            profilePic = profilePic,
                        ).reportErrorTo(errorChannel).isSuccess

                        // The popup stays open with the draft so the user can retry instead of
                        // losing everything they typed.
                        if (!saved) return@launch

                        //Newly created event
                        if (eventid == null) {
                            SnackbarManager.showMessage(
                                getString(
                                    if (action.createGroup) Res.string.event_and_group_created
                                    else Res.string.event_created
                                )
                            )
                        }

                        _state.update {
                            it.copy(
                                selectedEvent = null
                            )
                        }
                    } finally {
                        _state.update { it.copy(isSavingEvent = false) }
                    }
                }
            }
            is EventsAction.OnPickLocationClick -> {
                viewModelScope.launch {
                    val passedEvent = action.currentEventState
                    _state.update {
                        it.copy(
                            selectedEvent = null
                        )
                    }
                    navigator.navigate(
                        Route.Schneaggmap(
                            currentlyEditedEvent = passedEvent,
                            openRequestId = Clock.System.now().toEpochMilliseconds()
                        ),
                        navigationOptions = Navigator.NavigationOptions(exitPreviousScreen = true)
                    )
                }
            }

            is EventsAction.OnDeleteEvent -> {
                viewModelScope.launch {
                    eventRepository.detachEvent(
                        eventId = action.event.id,
                        chatId = action.event.chatId,
                        deleteGroup = action.deleteGroup,
                        deleteEvent = action.deleteEvent,
                    ).reportErrorTo(errorChannel)
                    _state.update { it.copy(selectedEvent = null) }
                }
            }

            is EventsAction.OnViewModeChange -> {
                viewModelScope.launch {
                    settingsRepository.saveEventsViewMode(action.mode)
                }
            }

            is EventsAction.OnCalendarNavigate -> {
                // viewMode lives in the combined state (from preferences), not in _state.
                val viewMode = state.value.viewMode
                _state.update { current ->
                    val step = if (action.forward) 1 else -1
                    val newAnchor = when (viewMode) {
                        EventsViewMode.DAY -> current.calendarAnchorDate.plus(DatePeriod(days = step))
                        EventsViewMode.MONTH -> current.calendarAnchorDate.plus(DatePeriod(months = step))
                        EventsViewMode.LIST, EventsViewMode.UPCOMING -> current.calendarAnchorDate
                    }
                    current.copy(calendarAnchorDate = newAnchor)
                }
            }

            EventsAction.OnCalendarJumpToToday -> {
                val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
                _state.update { it.copy(calendarAnchorDate = today) }
            }

            is EventsAction.OnCalendarDayClick -> {
                _state.update { it.copy(selectedCalendarDay = action.date) }
            }

            EventsAction.OnCalendarDayDetailDismiss -> {
                _state.update { it.copy(selectedCalendarDay = null) }
            }

            is EventsAction.OnTagFilterClick -> _state.update { it.copy(tagPickerInput = TagPickerInput(language = action.language)) }
            is EventsAction.OnTagFilterQueryChange -> _state.update { it.copy(tagPickerInput = it.tagPickerInput?.copy(query = action.query)) }
            is EventsAction.OnTagFilterGroupSelect -> _state.update { it.copy(tagPickerInput = it.tagPickerInput?.copy(groupId = action.groupId)) }
            is EventsAction.OnTagFilterToggle -> _state.update { state ->
                val ids = state.tagFilterIds
                state.copy(
                    tagFilterIds = when {
                        action.tagId in ids -> ids - action.tagId
                        ids.size >= TagLimits.MAX_SEARCH_FILTERS -> ids
                        else -> ids + action.tagId
                    }
                )
            }
            EventsAction.OnTagFilterClear -> _state.update { it.copy(tagFilterIds = emptyList()) }
            EventsAction.OnTagFilterDismiss -> _state.update { it.copy(tagPickerInput = null) }

            is EventsAction.OnBirthdayClick -> {
                if (action.userId == SessionCache.requireLoggedIn()?.userId) return
                _state.update { it.copy(selectedCalendarDay = null) }
                viewModelScope.launch {
                    navigator.navigate(chatRepository.directChatRoute(action.userId))
                }
            }
        }
    }


    private suspend fun setParticipation(eventId: String, status: EventParticipationStatus): Boolean =
        eventRepository.setEventParticipation(eventId, status).reportErrorTo(errorChannel).isSuccess

    init {
        viewModelScope.launch {
            if (initialEntryId != null) {
                var tryCount = 0
                while (!state.value.events.any { it.id == initialEntryId } && 25 > tryCount ) {
                    delay(50.milliseconds)
                    tryCount++
                }

                onAction(EventsAction.OnEventClick(initialEntryId))
            }
        }

    }
}

/** The groups the own user is still in. */
private fun List<Chat>.activeGroups(): List<Chat> =
    filter { it.type == ChatType.GROUP && it.membershipState == MembershipState.ACTIVE }

/**
 * The event tags of this state's events against the catalog and the own tags: what each event
 * carries and fits, the events left by the tag filters, grouped by day with the fitting ones
 * first in each day (user, 2026-11-29), and the filter picker while it is open.
 */
private fun EventsState.withEventTags(tagData: TagData): EventsState {
    val (catalog, ownUserId, ownTagIds) = tagData
    val infos = eventTagInfos(events, catalog, ownUserId, ownTagIds)
    val shown = events.matchingTagFilters(catalog, tagFilterIds)
    // Events arrive sorted by startDate ASC; groupBy/append keep that encounter order, so each
    // day's list stays chronological before the fitting ones move up.
    val dayGroups = groupEventsByStartDate(shown).map { (date, dayEvents) ->
        EventDayGroup(
            dayId = "day_$date",
            dateMillis = dayEvents.first().startDate,
            events = dayEvents.matchingFirst(infos)
        )
    }
    return copy(
        eventCategories = EventCategories.sorted(catalog),
        tagCatalog = catalog,
        ownTagIds = ownTagIds,
        eventTags = infos,
        eventDayGroups = dayGroups,
        eventsByDate = groupEventsBySpannedDates(shown).mapValues { (_, dayEvents) -> dayEvents.matchingFirst(infos) },
        tagFilterGroups = catalog.tagFilterGroups(tagFilterIds),
        tagFilterPicker = tagPickerInput?.let { input ->
            val options = tagFilterOptionsForIds(catalog, events.map { it.tagIds }, input.language)
                .map { it.copy(selected = it.tag.id in tagFilterIds) }
            tagPickerContent(options, catalog, input.language, input.query, input.groupId)
        },
        tagFilteredEventCount = shown.size,
    )
}

/**
 * Buckets [events] by their start day only (device time zone), keyed by [LocalDate]. Feeds the
 * List view's day groups. Assumes [events] already arrive sorted by startDate ascending, same as
 * the upstream flow - groupBy keeps that encounter order, so each day's list stays chronological.
 */
private fun groupEventsByStartDate(events: List<Event>): Map<LocalDate, List<Event>> {
    return events.groupBy { millisToLocalDate(it.startDate) }
}

/** Multi-day events past this many days are treated as start-day-only - guards against bad data. */
private const val MAX_EVENT_SPAN_DAYS = 365

/**
 * Buckets [events] across every day they span, from startDate to closeDate inclusive (device time
 * zone). Feeds the week/month calendar views. A null or before-start closeDate falls back to the
 * start day only; a span longer than [MAX_EVENT_SPAN_DAYS] is capped there too, so one bad
 * closeDate can't blow up the map. Assumes [events] already arrive sorted by startDate ascending,
 * so within a day, events spilling in from earlier days sort before events starting that day.
 */
private fun groupEventsBySpannedDates(events: List<Event>): Map<LocalDate, List<Event>> {
    val result = LinkedHashMap<LocalDate, MutableList<Event>>()
    for (event in events) {
        val startDay = millisToLocalDate(event.startDate)
        val endDay = event.closeDate
            ?.let { millisToLocalDate(it) }
            ?.takeIf { it >= startDay }
            ?.coerceAtMost(startDay.plus(DatePeriod(days = MAX_EVENT_SPAN_DAYS)))
            ?: startDay

        var day = startDay
        while (day <= endDay) {
            result.getOrPut(day) { mutableListOf() }.add(event)
            day = day.plus(DatePeriod(days = 1))
        }
    }
    return result
}

/** Builds the calendar's month/day -> birthdays lookup from [friends] plus the optional [ownUser]. */
private fun buildBirthdaysByMonthDay(friends: Collection<User>, ownUser: User?): Map<Int, List<CalendarBirthday>> {
    val users = buildList {
        ownUser?.let { add(it to true) }
        friends.forEach { add(it to false) }
    }
    return users
        .mapNotNull { (user, isOwn) -> user.toCalendarBirthday(isOwn) }
        .groupBy { it.monthDayKey }
}

private fun User.toCalendarBirthday(isOwn: Boolean): CalendarBirthday? {
    val parsed = birthDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
    return CalendarBirthday(
        userId = id,
        displayName = displayName,
        profilePictureUrl = profilePictureUrl.ifBlank { null },
        monthDayKey = parsed.monthDayKey(),
        birthYear = parsed.year,
        isOwn = isOwn,
    )
}

/** What the event tags need: the catalog, the own user id and the own tags' ids. */
private data class TagData(val catalog: List<Tag>, val ownUserId: String?, val ownTagIds: Set<String>)
