package org.lerchenflo.schneaggchatv3mp.events.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lerchenflo.taptarget.tapTarget
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.app.theme.LocalFloatingButtonContentColor
import org.lerchenflo.schneaggchatv3mp.events.domain.Event
import org.lerchenflo.schneaggchatv3mp.events.domain.goingUserIds
import org.lerchenflo.schneaggchatv3mp.events.domain.isUnseenBy
import org.lerchenflo.schneaggchatv3mp.events.domain.statusOf
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.EventEditPopup
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.EventItem
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.calendar.EventsCalendarDayDetailSheet
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.calendar.EventsDayView
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.calendar.EventsMonthView
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.calendar.EventsUpcomingView
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.calendar.EventsViewModeSwitch
import org.lerchenflo.schneaggchatv3mp.settings.domain.EventsViewMode
import org.lerchenflo.schneaggchatv3mp.sharedUi.DateChip
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.TagFilterPicker
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.TagFilterSummary
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.utilities.format.rememberToday
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.chat_tag_filter_title
import schneaggchatv3mp.composeapp.generated.resources.events_empty
import schneaggchatv3mp.composeapp.generated.resources.events_screen_title
import schneaggchatv3mp.composeapp.generated.resources.events_tag_filter_empty
import schneaggchatv3mp.composeapp.generated.resources.events_tag_filter_none
import schneaggchatv3mp.composeapp.generated.resources.events_tag_filter_popular
import schneaggchatv3mp.composeapp.generated.resources.events_tag_filter_show
import schneaggchatv3mp.composeapp.generated.resources.tag_filter_done

/** Space below the last event, so it can be scrolled above the create button (56 dp plus 16 dp on both sides). */
private val EventListBottomSpace = 88.dp

@Composable
fun EventsRoot(
    initialEntryId: String?,
    initialEntry: Event?
) {
    val viewModel: EventsViewModel = koinViewModel<EventsViewModel> { parametersOf(initialEntryId, initialEntry) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    EventsScreen(
        state = state,
        onAction = viewModel::onAction,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(
    state: EventsState,
    onAction: (EventsAction) -> Unit
) {
    Scaffold(
        // The root Scaffold in App.kt already applies the system bar insets
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ActivityTitle(
                title = stringResource(Res.string.events_screen_title),
                showBackButton = false
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                modifier = Modifier.tapTarget("events_create_button"),
                contentColor = LocalFloatingButtonContentColor.current,
                onClick = {
                    onAction(EventsAction.OnCreateNewEventButtonClick)
                },
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null
                )
            }
        }
    ) { innerPadding ->
        val ownId = state.ownUserId
        val today = rememberToday()
        // The bottom space scrolls with the events: as fixed padding it would cut them off above the navigation bar
        val listModifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, top = 16.dp, end = 16.dp)
        val listContentPadding = PaddingValues(bottom = EventListBottomSpace)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            EventsViewModeSwitch(
                selected = state.viewMode,
                onSelect = { onAction(EventsAction.OnViewModeChange(it)) },
                unseenEventCount = state.unseenEventCount,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            EventsTagFilterRow(state = state, onAction = onAction)

            when (state.viewMode) {
                EventsViewMode.LIST -> {
                    if (state.eventDayGroups.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(if (state.tagFilterIds.isEmpty()) Res.string.events_empty else Res.string.events_tag_filter_none),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = listModifier,
                            contentPadding = listContentPadding,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.eventDayGroups.forEach { group ->
                                stickyHeader(key = group.dayId) { _ ->
                                    // Full-width opaque band so list content doesn't shine through
                                    // while the header is pinned.
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.background)
                                            .padding(vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        DateChip(group.dateMillis)
                                    }
                                }
                                items(
                                    items = group.events,
                                    key = { "event_${group.dayId}_${it.id}" }
                                ) { event ->
                                    val creatorUser = state.usersById[event.creatorId]
                                    EventItem(
                                        event = event,
                                        creatorProfilePictureUrl = creatorUser?.profilePictureUrl,
                                        isOwnEvent = event.creatorId == ownId,
                                        onClick = { onAction(EventsAction.OnEventClick(event.id)) },
                                        ownStatus = ownId?.let { event.statusOf(it) },
                                        isUnseen = ownId != null && event.isUnseenBy(ownId),
                                        goingCount = event.goingUserIds().size,
                                        tagInfo = state.eventTags[event.id]
                                    )
                                }
                            }
                        }
                    }
                }

                EventsViewMode.DAY -> {
                    EventsDayView(
                        anchorDate = state.calendarAnchorDate,
                        today = today,
                        eventsByDate = state.eventsByDate,
                        birthdaysByMonthDay = state.birthdaysByMonthDay,
                        usersById = state.usersById,
                        ownId = ownId,
                        eventTags = state.eventTags,
                        onNavigate = { forward -> onAction(EventsAction.OnCalendarNavigate(forward)) },
                        onJumpToToday = { onAction(EventsAction.OnCalendarJumpToToday) },
                        onEventClick = { onAction(EventsAction.OnEventClick(it)) },
                        onBirthdayClick = { onAction(EventsAction.OnBirthdayClick(it)) },
                        contentPadding = listContentPadding,
                        modifier = listModifier
                    )
                }

                EventsViewMode.UPCOMING -> {
                    EventsUpcomingView(
                        today = today,
                        eventsByDate = state.eventsByDate,
                        birthdaysByMonthDay = state.birthdaysByMonthDay,
                        usersById = state.usersById,
                        ownId = ownId,
                        eventTags = state.eventTags,
                        onEventClick = { onAction(EventsAction.OnEventClick(it)) },
                        onBirthdayClick = { onAction(EventsAction.OnBirthdayClick(it)) },
                        contentPadding = listContentPadding,
                        modifier = listModifier
                    )
                }

                EventsViewMode.MONTH -> {
                    EventsMonthView(
                        anchorDate = state.calendarAnchorDate,
                        eventsByDate = state.eventsByDate,
                        birthdaysByMonthDay = state.birthdaysByMonthDay,
                        today = today,
                        onNavigate = { forward -> onAction(EventsAction.OnCalendarNavigate(forward)) },
                        onJumpToToday = { onAction(EventsAction.OnCalendarJumpToToday) },
                        onDayClick = { onAction(EventsAction.OnCalendarDayClick(it)) },
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = EventListBottomSpace)
                    )
                }
            }
        }

        state.selectedCalendarDay?.let { selectedDay ->
            EventsCalendarDayDetailSheet(
                date = selectedDay,
                events = state.eventsByDate[selectedDay].orEmpty(),
                birthdays = birthdaysOn(state.birthdaysByMonthDay, selectedDay),
                usersById = state.usersById,
                ownId = ownId,
                        eventTags = state.eventTags,
                onDismiss = { onAction(EventsAction.OnCalendarDayDetailDismiss) },
                onEventClick = {
                    onAction(EventsAction.OnCalendarDayDetailDismiss)
                    onAction(EventsAction.OnEventClick(it))
                },
                onBirthdayClick = { onAction(EventsAction.OnBirthdayClick(it)) }
            )
        }

        state.tagFilterPicker?.let { picker ->
            TagFilterPicker(
                content = picker,
                filterGroups = state.tagFilterGroups,
                quickPicksTitle = stringResource(Res.string.events_tag_filter_popular),
                applyText = if (state.tagFilterIds.isEmpty()) stringResource(Res.string.tag_filter_done)
                else pluralStringResource(Res.plurals.events_tag_filter_show, state.tagFilteredEventCount, state.tagFilteredEventCount),
                onQueryChange = { onAction(EventsAction.OnTagFilterQueryChange(it)) },
                onGroupSelect = { onAction(EventsAction.OnTagFilterGroupSelect(it)) },
                onToggle = { onAction(EventsAction.OnTagFilterToggle(it)) },
                onClearAll = { onAction(EventsAction.OnTagFilterClear) },
                onDismiss = { onAction(EventsAction.OnTagFilterDismiss) },
                emptyText = stringResource(Res.string.events_tag_filter_empty),
            )
        }

        // Only the creator's edit popup lives here; everyone else opens Route.EventDetail. ownId is
        // null until autologin finishes, so wait for it instead of comparing against null.
        state.selectedEvent?.takeIf { ownId != null }?.let { selectedEvent ->
            if (selectedEvent.creatorId == ownId) {
                EventEditPopup(
                    event = selectedEvent,
                    onSave = { event, typeIcon, createGroup, membersCanAdd ->
                        onAction(EventsAction.OnSaveEvent(event, typeIcon, createGroup, membersCanAdd))
                    },
                    onDismiss = { onAction(EventsAction.OnEventPopupDismiss) },
                    friendsById = state.friendsById,
                    blockedUserIds = state.blockedUserIds,
                    usersById = state.usersById,
                    groups = state.groups,
                    eventGroupIds = state.eventGroupIds,
                    onPickLocation = { onAction(EventsAction.OnPickLocationClick(it)) },
                    onDelete = { deleteGroup, deleteEvent -> onAction(EventsAction.OnDeleteEvent(event = selectedEvent, deleteGroup = deleteGroup, deleteEvent = deleteEvent)) },
                    isSaving = state.isSavingEvent,
                    mapStyle = state.mapStyle,
                    eventCategories = state.eventCategories,
                    tagCatalog = state.tagCatalog,
                    ownTagIds = state.ownTagIds,
                )
            }
        }
    }
}

/**
 * The optional tag filter (user, 2026-11-29: like the chat list's): one chip that opens the
 * picker, shown once any event has tags, and the active filters, each removable.
 */
@Composable
private fun EventsTagFilterRow(state: EventsState, onAction: (EventsAction) -> Unit) {
    if (state.eventTags.isEmpty() && state.tagFilterIds.isEmpty()) return
    val language = currentAppLanguage()
    TagFilterSummary(
        groups = state.tagFilterGroups,
        onRemove = { onAction(EventsAction.OnTagFilterToggle(it)) },
        modifier = Modifier.padding(horizontal = 16.dp),
        leading = {
            FilterChip(
                selected = state.tagFilterIds.isNotEmpty(),
                onClick = { onAction(EventsAction.OnTagFilterClick(language)) },
                label = { Text(text = stringResource(Res.string.chat_tag_filter_title)) },
                leadingIcon = { Icon(imageVector = Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
            )
        },
    )
}

