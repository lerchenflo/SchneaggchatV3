package org.lerchenflo.schneaggchatv3mp.events.domain

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import org.lerchenflo.schneaggchatv3mp.MAX_GROUPNAME_LENGTH
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

@Serializable
data class Event(
    val id: String,
    val creatorId: String,

    /** A catalog category with forEvents (see [EventCategories]). */
    val categoryId: String,

    /**
     * Event tags (user, 2026-11-29 / 2026-12-03): up to [EVENT_TAGS_MAX] tags or whole groups of
     * profile groups with forEvents, set by the creator; badges, match and the tag push use them.
     */
    val tagIds: List<String> = emptyList(),

    /** Levels the tag push of a public event is for; all of them by default. */
    val targetLevels: List<TagLevel> = TagLevel.entries,

    val title: String,
    val description: String,

    val chatId: String?, //GROUP chat connected to this event, null = event without a chat
    val location: LatLong?, //Optional Location
    val startDate: Long,
    val closeDate: Long?,
    /** Sign-up ends here: from then on only people who are going and the creator see the event. Null = open until the end. */
    val signupDeadline: Long? = null,

    val invitedUsers: List<String>,
    /** Reminder lead times in minutes before [startDate], longest first. Empty = no reminders. */
    val reminderMinutes: List<Int> = emptyList(),

    /** One entry per user at most - see [EventParticipation]. */
    val participations: List<EventParticipation> = emptyList(),

    /** The own join waits for the connection (offline queue), so the group isn't here yet. Never stored or sent. */
    @Transient
    val ownJoinWaiting: Boolean = false,

    val visibility: EventVisibility,

    val maxUsers: Int? = null, //Optional cap on how many people can join, null = unlimited

    /** Entry fee in euro cents ([EVENT_ENTRY_FEE_CURRENCY]), 0 = free. */
    val entryFeeCents: Long = 0L,

    val groupDeleteDelay: GroupDeleteDelay = GroupDeleteDelay.ONE_DAY,

    val createdAt: Long,
    val updatedAt: Long,
    val updatedBy: String = "",
) {
    /*
    fun getDuration(): Long {
        return closeDate - startDate
    }

     */
}

/** How long an event without an end date lasts. The server has the same rule: until then the event stays in the sync (user, 2026-12-20). */
private val DURATION_WITHOUT_CLOSE_DATE: Duration = 8.hours

/**
 * True once the event is over, see [endMillis].
 * Only past events are dropped from the nav bar badge; they stay in the local database forever, so
 * without this a single never-opened old event would keep the badge lit for good.
 */
fun Event.hasEnded(nowMillis: Long): Boolean = endMillis() <= nowMillis

/** When the event is over: its close date, or some hours after its start when it has none. */
fun Event.endMillis(): Long = closeDate ?: (startDate + DURATION_WITHOUT_CLOSE_DATE.inWholeMilliseconds)

/**
 * For event rules that change with time and not with a new value (an event ends, sign-up closes, a
 * Maybe ends): maps every value through [evaluate] with the current time, and again at the moment
 * [nextChange] names (the next one after now, null = never). Waits exactly that long, no ticking.
 *
 * delay() runs on a monotonic clock that can stand still while the device sleeps. Collect with the
 * lifecycle, so the flow restarts with a fresh "now" when the app comes back to the foreground.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T, R> Flow<T>.evaluateOverTime(
    nextChange: (value: T, nowMillis: Long) -> Long?,
    evaluate: (value: T, nowMillis: Long) -> R,
): Flow<R> = transformLatest { value ->
    while (true) {
        val nowMillis = Clock.System.now().toEpochMilliseconds()
        emit(evaluate(value, nowMillis))
        val nextMillis = nextChange(value, nowMillis)?.takeIf { it > nowMillis } ?: break
        delay((nextMillis - nowMillis).milliseconds)
    }
}.distinctUntilChanged()

/** Most tags one event may carry (server limit). */
const val EVENT_TAGS_MAX: Int = 10

/** Entry fees are always in euro. */
const val EVENT_ENTRY_FEE_CURRENCY: String = "EUR"

/**
 * Highest entry fee: 10 000 €. Keep in sync with the server-side limit (schneaggchatv3server).
 */
const val EVENT_ENTRY_FEE_MAX_CENTS: Long = 1_000_000L

fun Event.isFree(): Boolean = entryFeeCents <= 0L

/** Whether [cents] can be saved as a paid entry fee: more than 0 and at most [EVENT_ENTRY_FEE_MAX_CENTS]. */
fun isValidEntryFee(cents: Long?): Boolean = cents != null && cents in 1..EVENT_ENTRY_FEE_MAX_CENTS

/** Ids of the chats connected to one of these events. */
fun List<Event>.chatIds(): Set<String> = mapNotNullTo(mutableSetOf()) { it.chatId }

/**
 * Longest event title: the same as a group name, because an event's group is named after its title.
 * Keep in sync with the server-side limit in ValidationUtils.validateEventTitle (schneaggchatv3server).
 */
val EVENT_TITLE_MAX_LENGTH: Int = MAX_GROUPNAME_LENGTH

enum class EventTitleError {
    EMPTY,
    TOO_LONG,
}

/** Null when [title] can be saved. Counts the untrimmed length, as the server does. */
fun validateEventTitle(title: String): EventTitleError? = when {
    title.isBlank() -> EventTitleError.EMPTY
    title.length > EVENT_TITLE_MAX_LENGTH -> EventTitleError.TOO_LONG
    else -> null
}

/** Builds a blank [Event] with the app's default field values, ready to hand to the event edit popup. */
fun newEvent(creatorId: String, location: LatLong? = null): Event {
    val now = Clock.System.now().toEpochMilliseconds()
    val defaultStartDate = (Clock.System.now() + 1.days).toEpochMilliseconds()

    return Event(
        id = "",
        creatorId = creatorId,
        categoryId = EventCategories.DEFAULT_ID,
        title = "",
        description = "",
        chatId = null,
        location = location,
        startDate = defaultStartDate,
        closeDate = null,
        invitedUsers = emptyList(),
        visibility = EventVisibility.INVITED_FRIENDS_ONLY,
        groupDeleteDelay = GroupDeleteDelay.ONE_DAY,
        reminderMinutes = EventReminders.DEFAULT,
        createdAt = now,
        updatedAt = now,
    )
}
