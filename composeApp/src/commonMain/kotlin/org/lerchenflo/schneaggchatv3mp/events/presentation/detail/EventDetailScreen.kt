package org.lerchenflo.schneaggchatv3mp.events.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Euro
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.events.domain.Event
import org.lerchenflo.schneaggchatv3mp.events.domain.EventCategories
import org.lerchenflo.schneaggchatv3mp.events.domain.EventParticipationStatus
import org.lerchenflo.schneaggchatv3mp.events.domain.canAnswerMaybe
import org.lerchenflo.schneaggchatv3mp.events.domain.goingUserIds
import org.lerchenflo.schneaggchatv3mp.events.domain.hasEnded
import org.lerchenflo.schneaggchatv3mp.events.domain.icon
import org.lerchenflo.schneaggchatv3mp.events.domain.isFree
import org.lerchenflo.schneaggchatv3mp.events.domain.isFullFor
import org.lerchenflo.schneaggchatv3mp.events.domain.isSignupClosed
import org.lerchenflo.schneaggchatv3mp.events.domain.labelRes
import org.lerchenflo.schneaggchatv3mp.events.domain.newEvent
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.EventCategoryTile
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.EventMatchBadge
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.EventParticipationOverview
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.EventUserAvatar
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.EventUserAvatarRow
import org.lerchenflo.schneaggchatv3mp.events.presentation.uielements.entryFeeText
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.EventMarkerLayer
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.StaticMapPreview
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.toPosition
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.timeUntilText
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToStringWithWeekday
import org.lerchenflo.schneaggchatv3mp.utilities.format.rememberNowMillis
import org.lerchenflo.schneaggchatv3mp.utilities.geo.formatDistance
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.edit
import schneaggchatv3mp.composeapp.generated.resources.event_accept
import schneaggchatv3mp.composeapp.generated.resources.event_add_to_calendar
import schneaggchatv3mp.composeapp.generated.resources.event_closes_with_date
import schneaggchatv3mp.composeapp.generated.resources.event_created_by
import schneaggchatv3mp.composeapp.generated.resources.event_entry_fee_value
import schneaggchatv3mp.composeapp.generated.resources.event_full
import schneaggchatv3mp.composeapp.generated.resources.event_going_count
import schneaggchatv3mp.composeapp.generated.resources.event_going_count_of_max
import schneaggchatv3mp.composeapp.generated.resources.event_join
import schneaggchatv3mp.composeapp.generated.resources.event_no_group
import schneaggchatv3mp.composeapp.generated.resources.event_not_available
import schneaggchatv3mp.composeapp.generated.resources.event_not_interested
import schneaggchatv3mp.composeapp.generated.resources.event_participation_maybe
import schneaggchatv3mp.composeapp.generated.resources.event_show_on_map
import schneaggchatv3mp.composeapp.generated.resources.event_signup_closed
import schneaggchatv3mp.composeapp.generated.resources.event_signup_until
import schneaggchatv3mp.composeapp.generated.resources.event_you_are_going
import schneaggchatv3mp.composeapp.generated.resources.open_chat
import schneaggchatv3mp.composeapp.generated.resources.open_location_in_maps
import kotlin.time.Clock

@Composable
fun EventDetailScreenRoot(route: Route.EventDetail) {
    val viewModel = koinViewModel<EventDetailViewModel> { parametersOf(route.eventId) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    EventDetailScreen(
        state = state,
        distanceMeters = route.distanceMeters,
        onAction = viewModel::onAction,
    )
}

/**
 * One event as a bottom sheet over the current screen ([Route.EventDetail]), for guests and its
 * creator. It opens at half height with the [EventSummary]; pulled up it shows the [EventDetails]
 * too, and the [EventAnswerBar] at its bottom.
 */
@Composable
fun EventDetailScreen(
    state: EventDetailState,
    distanceMeters: Double?,
    onAction: (EventDetailAction) -> Unit,
) {
    val event = state.event
    if (event == null) {
        if (state.isLoading) {
            // Empty, the event is stored and there right away. Tall, because the sheet picks its
            // height from the first layout: a low one would open fully instead of at half height
            Spacer(modifier = Modifier.fillMaxSize())
        } else {
            Text(
                text = stringResource(Res.string.event_not_available),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            EventSummary(state = state, event = event, distanceMeters = distanceMeters, onAction = onAction)
            EventDetails(state = state, event = event, onAction = onAction)
        }
        EventAnswerBar(state = state, event = event, onAction = onAction)
    }
}

/** What is visible at half height: what, when, how far, who, and the main button. */
@Composable
private fun EventSummary(
    state: EventDetailState,
    event: Event,
    distanceMeters: Double?,
    onAction: (EventDetailAction) -> Unit,
) {
    EventHeader(state = state, event = event, onEditClick = { onAction(EventDetailAction.OnEditClick) })
    EventFacts(event = event, distanceMeters = distanceMeters)
    EventUserAvatarRow(label = null, userIds = event.goingUserIds(), usersById = state.usersById, avatarSize = 36.dp)

    EventStatusText(state = state, event = event)
    EventMainButton(state = state, event = event, onAction = onAction)
}

@Composable
private fun EventHeader(state: EventDetailState, event: Event, onEditClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        EventCategoryTile(categoryId = event.categoryId, size = 56.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EventUserAvatar(userId = event.creatorId, usersById = state.usersById, size = 20.dp)
                Text(
                    text = stringResource(Res.string.event_created_by, state.usersById[event.creatorId]?.name.text()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (state.isCreator) {
            IconButton(onClick = onEditClick) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = stringResource(Res.string.edit))
            }
        }
    }
}

/** When (with how soon that is), how far away and how many are going. */
@Composable
private fun EventFacts(event: Event, distanceMeters: Double?) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val nowMillis = rememberNowMillis()
        val start = millisToStringWithWeekday(event.startDate)
        EventInfoRow(
            icon = Icons.Default.Schedule,
            text = if (event.hasEnded(nowMillis)) start else "$start · ${timeUntilText(event.startDate, nowMillis)}",
        )
        distanceMeters?.let { EventInfoRow(icon = Icons.Default.Place, text = formatDistance(it)) }

        val goingCount = event.goingUserIds().size
        val maxUsers = event.maxUsers
        EventInfoRow(
            icon = Icons.Default.Group,
            text = if (maxUsers != null) stringResource(Res.string.event_going_count_of_max, goingCount, maxUsers)
            else stringResource(Res.string.event_going_count, goingCount),
        )
    }
}

/** Where the own user stands, highlighted while going. Nothing when [EventMainButton] says it already. */
@Composable
private fun EventStatusText(state: EventDetailState, event: Event) {
    val isGoing = event.ownJoinWaiting || state.ownStatus == EventParticipationStatus.ACCEPTED
    if (event.chatId != null && !event.ownJoinWaiting) return
    Text(
        text = stringResource(if (isGoing) Res.string.event_you_are_going else Res.string.event_no_group),
        color = if (isGoing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        style = if (isGoing) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

/** Open chat, Join or Accept, whatever the own user can do right now. Nothing when nothing is left to do. */
@Composable
private fun EventMainButton(state: EventDetailState, event: Event, onAction: (EventDetailAction) -> Unit) {
    // The server refuses a join in both cases, so the button says so instead
    val blockedTextRes = when {
        // Also for someone still going who left the group after the start (user, 2026-12-20)
        event.isSignupClosed(Clock.System.now().toEpochMilliseconds()) -> Res.string.event_signup_closed
        event.isFullFor(state.ownUserId) -> Res.string.event_full
        else -> null
    }
    when {
        // The join waits for the connection: the group isn't here yet to open
        event.ownJoinWaiting -> Unit
        event.chatId != null && state.isJoined -> NormalButton(
            text = stringResource(Res.string.open_chat),
            onClick = { onAction(EventDetailAction.OnOpenChatClick) },
            modifier = Modifier.fillMaxWidth(),
        )
        event.chatId != null -> NormalButton(
            text = stringResource(blockedTextRes ?: Res.string.event_join),
            onClick = { onAction(EventDetailAction.OnJoinClick) },
            disabled = blockedTextRes != null || state.isResponding,
            isLoading = state.isJoining,
            modifier = Modifier.fillMaxWidth(),
        )
        // No group to join, so accepting is the only way to say you are coming
        state.ownStatus != EventParticipationStatus.ACCEPTED -> NormalButton(
            text = stringResource(blockedTextRes ?: Res.string.event_accept),
            onClick = { onAction(EventDetailAction.OnAcceptClick) },
            disabled = blockedTextRes != null,
            isLoading = state.isResponding,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * "Not interested" and Maybe, fixed at the bottom of the sheet: out of sight at half height, always
 * there once it is pulled up. Hidden when neither applies.
 */
@Composable
private fun EventAnswerBar(
    state: EventDetailState,
    event: Event,
    onAction: (EventDetailAction) -> Unit,
) {
    // A member of the event group is going by definition - the way out is leaving that group.
    // The creator can't leave their own event either.
    val canDecline = !state.isCreator && !state.isJoined
    val showNotInterested = canDecline && state.ownStatus != EventParticipationStatus.DISMISSED
    // Not on a full event (no maybe for a spot that isn't there, user 2026-12-12), and not in the
    // last days before the sign-up deadline or start, when the answer wall asks for the final answer
    val showMaybe = canDecline && state.ownStatus != EventParticipationStatus.MAYBE &&
        !event.isFullFor(state.ownUserId) && event.canAnswerMaybe(Clock.System.now().toEpochMilliseconds())
    if (!showNotInterested && !showMaybe) return

    HorizontalDivider()
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        val isBusy = state.isJoining || state.isResponding
        if (showNotInterested) {
            NormalButton(
                text = stringResource(Res.string.event_not_interested),
                onClick = { onAction(EventDetailAction.OnNotInterestedClick) },
                disabled = isBusy,
                primary = false,
                modifier = Modifier.weight(1f),
            )
        }
        if (showMaybe) {
            NormalButton(
                text = stringResource(Res.string.event_participation_maybe),
                onClick = { onAction(EventDetailAction.OnMaybeClick) },
                disabled = isBusy,
                primary = false,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Everything about the event that the [EventSummary] leaves out. */
@Composable
private fun EventDetails(
    state: EventDetailState,
    event: Event,
    onAction: (EventDetailAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (event.description.isNotBlank()) {
            Text(
                text = event.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        EventAttributes(state = state, event = event)
        EventActionButtons(event = event, onAction = onAction)
        EventMapPreview(state = state, event = event, onClick = { onAction(EventDetailAction.OnShowOnMapClick) })
        HorizontalDivider()
        EventParticipationOverview(event = event, usersById = state.usersById)
    }
}

/** End, sign-up deadline, category, tags, who can see it and the entry fee, one line each. */
@Composable
private fun EventAttributes(state: EventDetailState, event: Event) {
    val language = currentAppLanguage()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        event.closeDate?.let { closeDate ->
            EventInfoRow(
                icon = Icons.Default.EventBusy,
                text = stringResource(Res.string.event_closes_with_date, millisToStringWithWeekday(closeDate)),
            )
        }
        event.signupDeadline?.let { deadline ->
            EventInfoRow(
                icon = Icons.Default.HowToReg,
                text = stringResource(Res.string.event_signup_until, millisToStringWithWeekday(deadline)),
            )
        }
        EventInfoRow(
            icon = EventCategories.icon(event.categoryId),
            text = state.category?.names?.nameFor(language) ?: event.categoryId,
        )
        state.tagInfo?.let { info ->
            if (info.tags.isNotEmpty()) {
                EventInfoRow(icon = Icons.Default.Interests, text = info.tags.joinToString(", ") { it.names.nameFor(language) })
            }
            info.match?.let { match -> EventMatchBadge(match = match) }
        }
        EventInfoRow(icon = event.visibility.icon(), text = stringResource(event.visibility.labelRes()))
        if (!event.isFree()) {
            EventInfoRow(icon = Icons.Default.Euro, text = stringResource(Res.string.event_entry_fee_value, event.entryFeeText()))
        }
    }
}

/** "Add to calendar", and "Open in Maps" for an event with a location. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventActionButtons(event: Event, onAction: (EventDetailAction) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EventActionButton(
            icon = Icons.Default.CalendarMonth,
            text = stringResource(Res.string.event_add_to_calendar),
            onClick = { onAction(EventDetailAction.OnAddToCalendarClick) },
        )
        if (event.location != null) {
            EventActionButton(
                icon = Icons.Default.Map,
                text = stringResource(Res.string.open_location_in_maps),
                onClick = { onAction(EventDetailAction.OnOpenInMapsClick) },
            )
        }
    }
}

@Composable
private fun EventActionButton(icon: ImageVector, text: String, onClick: () -> Unit) {
    NormalButton(
        text = text,
        onClick = onClick,
        primary = false,
        leadingIcon = {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        },
    )
}

/** Small map with the event's pin; nothing for an event without a location. */
@Composable
private fun EventMapPreview(state: EventDetailState, event: Event, onClick: () -> Unit) {
    val location = event.location ?: return
    val mapStyle = state.mapStyle ?: return
    StaticMapPreview(
        focus = listOf(location),
        mapStyle = mapStyle,
        onClick = onClick,
        contentDescription = stringResource(Res.string.event_show_on_map),
        height = 180.dp,
    ) {
        // Same pin as on the Schneaggmap
        EventMarkerLayer(
            eventId = event.id,
            position = location.toPosition(),
            categoryId = event.categoryId,
            ownStatus = state.ownStatus,
        )
    }
}

/** One fact about the event: an icon and a text. */
@Composable
private fun EventInfoRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Preview(showBackground = true)
@Composable
private fun EventDetailScreenPreview() {
    SchneaggchatTheme {
        EventDetailScreen(
            state = EventDetailState(
                event = newEvent(creatorId = "creator", location = LatLong(lat = 47.41, long = 9.74)).copy(
                    id = "event",
                    categoryId = "food",
                    title = "Fondue night",
                    description = "Cheese fondue at my place, bring bread and a good mood.",
                    chatId = "chat",
                ),
                isLoading = false,
                ownUserId = "me",
            ),
            distanceMeters = 2100.0,
            onAction = {},
        )
    }
}
