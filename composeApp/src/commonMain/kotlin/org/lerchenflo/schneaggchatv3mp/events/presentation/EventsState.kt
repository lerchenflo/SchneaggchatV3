package org.lerchenflo.schneaggchatv3mp.events.presentation

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.lerchenflo.schneaggchatv3mp.chat.domain.Group
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.events.domain.Event
import org.lerchenflo.schneaggchatv3mp.settings.domain.EventsViewMode
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import kotlin.time.Clock
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby

@Stable
data class EventsState(
    val events: List<Event> = emptyList(),
    val eventDayGroups: List<EventDayGroup> = emptyList(),
    val eventsByDate: Map<LocalDate, List<Event>> = emptyMap(),
    val selectedEvent: Event? = null,
    val ownUserId: String? = null,
    // Only ACCEPTED friendships - this is who may be invited to an event.
    val friendsById: Map<String, User> = emptyMap(),
    // The friends plus the logged-in user, for looking up an avatar or a name to display. The own
    // user has to be in here or their own picture and name fall back to the generic placeholder
    // wherever they show up as a creator or a participant.
    val usersById: Map<String, UserIdentity> = emptyMap(),
    val groups: List<Group> = emptyList(),
    /** Ids of the groups connected to an event, marked in the invite list. */
    val eventGroupIds: Set<String> = emptySet(),
    val isSavingEvent: Boolean = false,
    val mapStyleUrl: String = MapStyleSetting.LIBERTY.tileUrl,
    /** Catalog categories an event can have, for the create / edit popup. */
    val eventCategories: List<Hobby> = emptyList(),
    val viewMode: EventsViewMode = EventsViewMode.UPCOMING,
    val calendarAnchorDate: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
    val selectedCalendarDay: LocalDate? = null,
    val birthdaysByMonthDay: Map<Int, List<CalendarBirthday>> = emptyMap(),
    /** Upcoming events the user has not opened yet, for the badge on the list tab. */
    val unseenEventCount: Int = 0,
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
}
