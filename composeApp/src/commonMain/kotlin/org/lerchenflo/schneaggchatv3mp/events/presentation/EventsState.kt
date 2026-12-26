package org.lerchenflo.schneaggchatv3mp.events.presentation

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.lerchenflo.schneaggchatv3mp.chat.domain.Chat
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.events.domain.Event
import org.lerchenflo.schneaggchatv3mp.events.domain.EventTagInfo
import org.lerchenflo.schneaggchatv3mp.settings.domain.EventsViewMode
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagPickerContent
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagPickerInput
import kotlin.time.Clock

@Stable
data class EventsState(
    val events: List<Event> = emptyList(),
    val eventDayGroups: List<EventDayGroup> = emptyList(),
    val eventsByDate: Map<LocalDate, List<Event>> = emptyMap(),
    val selectedEvent: Event? = null,
    val ownUserId: String? = null,
    // Only ACCEPTED friendships - who can be invited to an event one by one.
    val friendsById: Map<String, User> = emptyMap(),
    /** Left out when a whole group is invited. */
    val blockedUserIds: Set<String> = emptySet(),
    // Everyone the events name, the friends, the logged-in user and, while the edit popup is open,
    // the group members, for looking up an avatar or a name to display. The own
    // user has to be in here or their own picture and name fall back to the generic placeholder
    // wherever they show up as a creator or a participant.
    val usersById: Map<String, UserIdentity> = emptyMap(),
    /** The ACTIVE GROUP chats, offered in the invite list. */
    val groups: List<Chat> = emptyList(),
    /** Ids of the groups connected to an event, marked in the invite list. */
    val eventGroupIds: Set<String> = emptySet(),
    val isSavingEvent: Boolean = false,
    val mapStyle: MapStyleSetting = MapStyleSetting.LIBERTY,
    /** Catalog categories an event can have, for the create / edit popup. */
    val eventCategories: List<Tag> = emptyList(),
    val viewMode: EventsViewMode = EventsViewMode.UPCOMING,
    val calendarAnchorDate: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
    val selectedCalendarDay: LocalDate? = null,
    val birthdaysByMonthDay: Map<Int, List<CalendarBirthday>> = emptyMap(),
    /** Upcoming events the user has not opened yet, for the badge on the list tab. */
    val unseenEventCount: Int = 0,

    // Event tags (user, 2026-12-03)
    /** The whole tag catalog, for the edit popup's tag picker. */
    val tagCatalog: List<Tag> = emptyList(),
    /** The own tags' ids: the edit popup suggests them. */
    val ownTagIds: Set<String> = emptySet(),
    /** Tags and the fitting own tag per event id (only events with tags). */
    val eventTags: Map<String, EventTagInfo> = emptyMap(),
    /** The active tag filters (ids), applied to every view. */
    val tagFilterIds: List<String> = emptyList(),
    /** The active tag filters as entries, one list per group; empty when there are none. */
    val tagFilterGroups: List<List<Tag>> = emptyList(),
    /** Set while the filter picker is open: language, search and tab. */
    val tagPickerInput: TagPickerInput? = null,
    /** The open filter picker: only tags events have, with their groups. */
    val tagFilterPicker: TagPickerContent? = null,
    /** How many events the tag filters leave. */
    val tagFilteredEventCount: Int = 0,
)

/**
 * All events starting on the same calendar day, shown under one sticky date header.
 */
@Stable
data class EventDayGroup(
    val dayId: String,     // stable LazyColumn key, e.g. "day_2026-08-29"
    val dateMillis: Long,  // representative millis of that day (first event's startDate)
    val events: List<Event>
)

sealed interface EventsAction {
    data class OnEventClick(val eventId: String) : EventsAction

    data object OnCreateNewEventButtonClick: EventsAction

    data object OnEventPopupDismiss: EventsAction

    data class OnSaveEvent(val event: Event, val typeIcon: ImageBitmap?, val createGroup: Boolean, val membersCanAdd: Boolean): EventsAction

    data class OnPickLocationClick(val currentEventState: Event): EventsAction

    data class OnDeleteEvent(val event: Event, val deleteGroup: Boolean, val deleteEvent: Boolean): EventsAction

    data class OnViewModeChange(val mode: EventsViewMode): EventsAction

    /** Moves the week/month view forward ([forward] = true) or back one period. */
    data class OnCalendarNavigate(val forward: Boolean): EventsAction

    data object OnCalendarJumpToToday: EventsAction

    data class OnCalendarDayClick(val date: LocalDate): EventsAction

    data object OnCalendarDayDetailDismiss: EventsAction

    data class OnBirthdayClick(val userId: String): EventsAction

    // Tag filter, like the chat list's
    data class OnTagFilterClick(val language: LanguageSetting): EventsAction
    data class OnTagFilterQueryChange(val query: String): EventsAction
    data class OnTagFilterGroupSelect(val groupId: String?): EventsAction
    data class OnTagFilterToggle(val tagId: String): EventsAction
    data object OnTagFilterClear: EventsAction
    data object OnTagFilterDismiss: EventsAction
}
